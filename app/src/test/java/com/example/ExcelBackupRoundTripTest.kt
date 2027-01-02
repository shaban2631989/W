package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupManager
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.CustomerType
import com.example.data.ExcelExportManager
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceLineItem
import com.example.data.InvoiceStatus
import com.example.data.LocalCashierStore
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.PdfExportManager
import com.example.data.PoultryCategory
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.Date
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExcelBackupRoundTripTest {

    @Test
    fun `excel export without embedded json restores store products customers invoices payments expenses`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exporter = ExcelExportManager(context)
        val backupManager = BackupManager(context)
        val now = Timestamp(Date())

        val store = StoreSettings(storeName = "محل الدواجن السعيد", phone = "01012345678", currency = "ج.م")
        val products = listOf(
            PoultryProduct(
                id = "p1",
                name = "فراخ بيضاء ممتازة",
                category = PoultryCategory.WHITE.name,
                retailPricePerKg = 92.5,
                wholesalePricePerKg = 86.0,
                costPerKg = 80.0,
                stockBirds = 150,
                stockKg = 315.5,
                lowStockBirds = 20,
                notes = "دفعة صباحية"
            )
        )
        val customers = listOf(
            Customer(
                id = "c1",
                name = "أحمد أبو طارق",
                phone = "01198765432",
                customerType = CustomerType.WHOLESALE.name,
                debtBalance = 1250.0,
                totalPurchases = 9400.0,
                notes = "تاجر جملة"
            )
        )
        val invoices = listOf(
            Invoice(
                id = "inv1",
                invoiceNumber = "INV-1001",
                invoiceKind = InvoiceKind.SALE.name,
                saleType = SaleType.WHOLESALE.name,
                customerId = "c1",
                customerName = "أحمد أبو طارق",
                paymentMethod = PaymentMethod.CREDIT.name,
                status = InvoiceStatus.COMPLETED.name,
                items = listOf(
                    InvoiceLineItem(
                        productId = "p1",
                        productName = "فراخ بيضاء ممتازة",
                        birdCount = 20,
                        crateCount = 2,
                        tarePerCrateKg = 5.5,
                        grossWeightKg = 55.0,
                        tareWeightKg = 11.0,
                        netWeightKg = 44.0,
                        pricePerKg = 86.0,
                        costPerKg = 80.0,
                        lineTotal = 3784.0
                    )
                ),
                totalBirds = 20,
                totalGrossKg = 55.0,
                totalTareKg = 11.0,
                totalNetKg = 44.0,
                subtotal = 3784.0,
                discount = 0.0,
                totalAmount = 3784.0,
                paidAmount = 2534.0,
                remainingAmount = 1250.0,
                estimatedCost = 3520.0,
                createdAt = now
            )
        )
        val expenses = listOf(
            Expense(
                id = "exp1",
                title = "علف تسمين",
                category = ExpenseCategory.FEED.name,
                amount = 650.0,
                mortalityBirds = 0,
                mortalityKg = 0.0,
                createdAt = now
            )
        )
        val payments = listOf(
            CustomerPayment(
                id = "pay1",
                customerId = "c1",
                customerName = "أحمد أبو طارق",
                amount = 500.0,
                paymentMethod = PaymentMethod.CASH.name,
                paymentKind = PaymentKind.COLLECTION.name,
                createdAt = now
            )
        )

        // Legacy/worksheet-only xlsx (no embeddedBackupJson)
        val legacyXlsx = exporter.generateFullBackupExcel(
            store = store,
            products = products,
            customers = customers,
            invoices = invoices,
            expenses = expenses,
            payments = payments,
            triggerEvent = "تصدير يدوي",
            fileName = "test_legacy_backup.xlsx",
            embeddedBackupJson = null
        )

        val parsedResult = backupManager.parseBackupBytes(legacyXlsx.readBytes())
        assertTrue("Expected xlsx parse success: ${parsedResult.exceptionOrNull()}", parsedResult.isSuccess)
        val parsedJson = parsedResult.getOrThrow()
        val root = JSONObject(parsedJson)
        assertEquals("محل الدواجن السعيد", root.getJSONObject("store").getString("storeName"))
        assertEquals(1, root.getJSONArray("products").length())
        assertEquals("WHITE", root.getJSONArray("products").getJSONObject(0).getString("category"))
        assertEquals(1, root.getJSONArray("customers").length())
        assertEquals(1250.0, root.getJSONArray("customers").getJSONObject(0).getDouble("debtBalance"), 0.01)
        assertEquals(1, root.getJSONArray("invoices").length())
        assertEquals(1, root.getJSONArray("expenses").length())
        assertEquals(1, root.getJSONArray("payments").length())

        val localStore = LocalCashierStore(context)
        val restoreRes = localStore.restoreFromBackupJson(parsedJson)
        assertTrue("Expected LocalCashierStore restore success", restoreRes.isSuccess)
        assertEquals("محل الدواجن السعيد", localStore.settings.value.storeName)
        assertEquals(1, localStore.products.value.size)
        assertEquals(1, localStore.customers.value.size)
        assertEquals(1, localStore.invoices.value.size)
        assertEquals(1, localStore.expenses.value.size)
        assertEquals(1, localStore.payments.value.size)
    }

    @Test
    fun `excel export with embedded json restores losslessly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exporter = ExcelExportManager(context)
        val backupManager = BackupManager(context)

        val store = StoreSettings(storeName = "أبو طارق للدواجن", currency = "ج.م")
        val products = listOf(
            PoultryProduct(id = "prod_abc", name = "ساسو", category = PoultryCategory.SASSO.name, retailPricePerKg = 110.0)
        )
        val embedded = backupManager.buildBackupJson(
            store = store,
            products = products,
            customers = emptyList(),
            invoices = emptyList(),
            expenses = emptyList(),
            payments = emptyList(),
            triggerEvent = "اختبار"
        )

        val xlsx = exporter.generateFullBackupExcel(
            store = store,
            products = products,
            customers = emptyList(),
            invoices = emptyList(),
            expenses = emptyList(),
            payments = emptyList(),
            triggerEvent = "اختبار",
            fileName = "test_embedded_backup.xlsx",
            embeddedBackupJson = embedded
        )

        val parsedJson = backupManager.parseBackupBytes(xlsx.readBytes()).getOrThrow()
        val root = JSONObject(parsedJson)
        assertEquals("prod_abc", root.getJSONArray("products").getJSONObject(0).getString("id"))
        assertEquals("أبو طارق للدواجن", root.getJSONObject("store").getString("storeName"))
    }

    @Test
    fun `pdf export with embedded json restores losslessly and legacy pdf gives clear error`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupManager = BackupManager(context)

        val store = StoreSettings(storeName = "دواجن النيل", phone = "01099887766", currency = "ج.م")
        val products = listOf(
            PoultryProduct(id = "pdf_p1", name = "فراخ بلدي", category = PoultryCategory.BALADI.name, retailPricePerKg = 125.0)
        )
        val embedded = backupManager.buildBackupJson(
            store = store,
            products = products,
            customers = emptyList(),
            invoices = emptyList(),
            expenses = emptyList(),
            payments = emptyList(),
            triggerEvent = "اختبار PDF"
        )

        val minimalValidPdf = (
            "%PDF-1.4\n" +
                "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n" +
                "2 0 obj\n<< /Type /Pages /Kids [] /Count 0 >>\nendobj\n" +
                "xref\n0 3\n" +
                "0000000000 65535 f \n" +
                "0000000009 00000 n \n" +
                "0000000058 00000 n \n" +
                "trailer\n<< /Size 3 /Root 1 0 R >>\n" +
                "startxref\n109\n%%EOF\n"
            ).toByteArray(Charsets.ISO_8859_1)

        val restorablePdfBytes = PdfExportManager.appendIncrementalBackupObject(minimalValidPdf, embedded)
        val parsedPdfRes = backupManager.parseBackupBytes(restorablePdfBytes, "cashier_backup.pdf")
        assertTrue("Expected PDF restore success: ${parsedPdfRes.exceptionOrNull()}", parsedPdfRes.isSuccess)
        val pdfRoot = JSONObject(parsedPdfRes.getOrThrow())
        assertEquals("pdf_p1", pdfRoot.getJSONArray("products").getJSONObject(0).getString("id"))
        assertEquals("دواجن النيل", pdfRoot.getJSONObject("store").getString("storeName"))

        val legacyRes = backupManager.parseBackupBytes(minimalValidPdf, "legacy_print_only.pdf")
        assertTrue("Expected failure on print-only PDF", legacyRes.isFailure)
    }

    @Test
    fun `csv windows1256 zip archive and spreadsheetml xml all restore correctly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupManager = BackupManager(context)

        // 1) Semicolon-delimited Windows-1256 CSV (Arabic Excel CSV export)
        val productsCsv = "\uFEFFالصنف;التصنيف;سعر القطاعي;سعر الجملة;التكلفة;عدد الطيور;الوزن (كجم);حد التنبيه;ملاحظات\n" +
            "فراخ ساسو;ساسو;112.5;105;95;80;170;10;دفعة جديدة"
        val win1256Bytes = productsCsv.removePrefix("\uFEFF").toByteArray(Charset.forName("windows-1256"))
        val csvJson = JSONObject(backupManager.parseBackupBytes(win1256Bytes, "products.csv").getOrThrow())
        assertEquals(1, csvJson.getJSONArray("products").length())
        assertEquals("فراخ ساسو", csvJson.getJSONArray("products").getJSONObject(0).getString("name"))
        assertEquals(112.5, csvJson.getJSONArray("products").getJSONObject(0).getDouble("retailPricePerKg"), 0.01)

        // 2) ZIP archive containing multiple CSV sheets
        val customersCsv = "الاسم,الهاتف,التصنيف,الرصيد المستحق,إجمالي المشتريات,ملاحظات\n" +
            "شركة البركة,0120001122,تاجر جملة,2500,18000,عميل مميز"
        val zipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zos ->
                zos.putNextEntry(ZipEntry("products.csv"))
                zos.write(productsCsv.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("customers.csv"))
                zos.write(customersCsv.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            bos.toByteArray()
        }
        val zipJson = JSONObject(backupManager.parseBackupBytes(zipBytes, "all_tables.zip").getOrThrow())
        assertEquals(1, zipJson.getJSONArray("products").length())
        assertEquals(1, zipJson.getJSONArray("customers").length())
        assertEquals(2500.0, zipJson.getJSONArray("customers").getJSONObject(0).getDouble("debtBalance"), 0.01)

        // 3) SpreadsheetML XML
        val spreadsheetXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <Workbook xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
              <Worksheet ss:Name="الأصناف والمخزون">
                <Table>
                  <Row>
                    <Cell><Data ss:Type="String">الصنف</Data></Cell>
                    <Cell><Data ss:Type="String">سعر القطاعي</Data></Cell>
                    <Cell><Data ss:Type="String">سعر الجملة</Data></Cell>
                    <Cell><Data ss:Type="String">التكلفة</Data></Cell>
                    <Cell><Data ss:Type="String">عدد الطيور</Data></Cell>
                    <Cell><Data ss:Type="String">الوزن (كجم)</Data></Cell>
                  </Row>
                  <Row>
                    <Cell><Data ss:Type="String">بط مسكوفي</Data></Cell>
                    <Cell><Data ss:Type="Number">140</Data></Cell>
                    <Cell><Data ss:Type="Number">130</Data></Cell>
                    <Cell><Data ss:Type="Number">115</Data></Cell>
                    <Cell><Data ss:Type="Number">30</Data></Cell>
                    <Cell><Data ss:Type="Number">95.5</Data></Cell>
                  </Row>
                </Table>
              </Worksheet>
            </Workbook>
        """.trimIndent()
        val xmlJson = JSONObject(
            backupManager.parseBackupBytes(spreadsheetXml.toByteArray(Charsets.UTF_8), "backup.xml").getOrThrow()
        )
        assertEquals(1, xmlJson.getJSONArray("products").length())
        assertEquals("بط مسكوفي", xmlJson.getJSONArray("products").getJSONObject(0).getString("name"))
    }

    @Test
    fun `generateCompatibleBackupFileForUser`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupManager = BackupManager(context)
        val now = com.google.firebase.Timestamp(java.util.Date())

        val store = StoreSettings(storeName = "كاشير بلس للدواجن", phone = "01000000000", currency = "ج.م", defaultCrateWeightKg = 5.0)
        val products = listOf(
            PoultryProduct(
                id = "prod_1",
                name = "فراخ بيضاء متميزة",
                category = PoultryCategory.WHITE.name,
                retailPricePerKg = 95.0,
                wholesalePricePerKg = 88.0,
                costPerKg = 80.0,
                stockBirds = 120,
                stockKg = 260.0,
                lowStockBirds = 15,
                notes = "مستورد ومعدل ليطابق كاشير بلس"
            ),
            PoultryProduct(
                id = "prod_2",
                name = "فراخ ساسو حمراء",
                category = PoultryCategory.SASSO.name,
                retailPricePerKg = 115.0,
                wholesalePricePerKg = 108.0,
                costPerKg = 98.0,
                stockBirds = 80,
                stockKg = 185.0,
                lowStockBirds = 10,
                notes = "مستورد ومعدل ليطابق كاشير بلس"
            )
        )
        val customers = listOf(
            Customer(
                id = "cust_1",
                name = "شركة التوحيد لتجارة الدواجن",
                phone = "01112223344",
                customerType = CustomerType.WHOLESALE.name,
                debtBalance = 500.0,
                totalPurchases = 4500.0,
                notes = "عميل جملة منتظم"
            )
        )
        val invoices = listOf(
            Invoice(
                id = "inv_1",
                invoiceNumber = "INV-2027-001",
                invoiceKind = InvoiceKind.SALE.name,
                saleType = SaleType.RETAIL.name,
                customerId = "cust_1",
                customerName = "شركة التوحيد لتجارة الدواجن",
                paymentMethod = PaymentMethod.CASH.name,
                status = InvoiceStatus.COMPLETED.name,
                items = listOf(
                    InvoiceLineItem(
                        productId = "prod_1",
                        productName = "فراخ بيضاء متميزة",
                        birdCount = 10,
                        crateCount = 1,
                        tarePerCrateKg = 5.0,
                        grossWeightKg = 27.0,
                        tareWeightKg = 5.0,
                        netWeightKg = 22.0,
                        pricePerKg = 95.0,
                        costPerKg = 80.0,
                        lineTotal = 2090.0
                    )
                ),
                totalBirds = 10,
                totalGrossKg = 27.0,
                totalTareKg = 5.0,
                totalNetKg = 22.0,
                subtotal = 2090.0,
                discount = 0.0,
                totalAmount = 2090.0,
                paidAmount = 2090.0,
                remainingAmount = 0.0,
                estimatedCost = 1760.0,
                createdAt = now
            )
        )
        val expenses = listOf(
            Expense(
                id = "exp_1",
                title = "مصروفات نقل وعلف",
                category = ExpenseCategory.FEED.name,
                amount = 300.0,
                mortalityBirds = 0,
                mortalityKg = 0.0,
                createdAt = now
            )
        )
        val payments = listOf(
            CustomerPayment(
                id = "pay_1",
                customerId = "cust_1",
                customerName = "شركة التوحيد لتجارة الدواجن",
                amount = 500.0,
                paymentMethod = PaymentMethod.CASH.name,
                paymentKind = PaymentKind.COLLECTION.name,
                createdAt = now
            )
        )

        val jsonString = backupManager.buildBackupJson(
            store = store,
            products = products,
            customers = customers,
            invoices = invoices,
            expenses = expenses,
            payments = payments,
            triggerEvent = "تصدير نسخة متوافقة معدلة"
        )

        val file = java.io.File(context.cacheDir, "cashier_plus_poultry_compatible_backup.json")
        file.writeText(jsonString, Charsets.UTF_8)
        assertTrue(file.exists() && file.length() > 0)
    }
}
