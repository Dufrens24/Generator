package com.example.export

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.example.data.model.Waybill
import java.io.File
import java.io.FileOutputStream

object DocumentExporter {

    fun generateHtmlContent(waybill: Waybill, customTemplate: String? = null): String {
        val segments = waybill.getSegments()
        val segmentsRowsHtml = StringBuilder()
        
        segments.forEachIndexed { index, seg ->
            segmentsRowsHtml.append("""
                <tr>
                    <td style="border: 1px solid #000000; text-align: center; padding: 5px;">${index + 1}</td>
                    <td style="border: 1px solid #000000; padding: 5px;">${seg.from}</td>
                    <td style="border: 1px solid #000000; padding: 5px;">${seg.to}</td>
                    <td style="border: 1px solid #000000; text-align: center; padding: 5px;">${seg.timeStart}</td>
                    <td style="border: 1px solid #000000; text-align: center; padding: 5px;">${seg.timeEnd}</td>
                    <td style="border: 1px solid #000000; text-align: center; font-weight: bold; padding: 5px;">${seg.distance}</td>
                    <td style="border: 1px solid #000000; text-align: center; padding: 5px; font-style: italic; color: #777;">підпис</td>
                </tr>
            """.trimIndent())
        }

        return if (customTemplate != null && customTemplate.isNotBlank()) {
            customTemplate
                .replace("{NUMBER}", waybill.id.toString())
                .replace("{WAYBILL_NUMBER}", waybill.id.toString())
                .replace("{DATE}", waybill.date)
                .replace("{VEHICLE}", waybill.vehicleName)
                .replace("{VEHICLE_NAME}", waybill.vehicleName)
                .replace("{PLATE}", waybill.plateNumber)
                .replace("{PLATE_NUMBER}", waybill.plateNumber)
                .replace("{DRIVER}", waybill.driverName)
                .replace("{DRIVER_NAME}", waybill.driverName)
                .replace("{FUEL_TYPE}", waybill.fuelType)
                .replace("{FUEL_LITERS}", waybill.fuelLitersEntered.toString())
                .replace("{FUEL_START}", "0")
                .replace("{FUEL_GIVEN}", "0")
                .replace("{FUEL_ACTUAL}", waybill.fuelLitersEntered.toString())
                .replace("{FUEL_NORMAL}", "10")
                .replace("{ODO_START}", waybill.odometerStart.toString())
                .replace("{ODO_END}", waybill.odometerEnd.toString())
                .replace("{TOTAL_DISTANCE}", waybill.calculatedDistance.toString())
                .replace("{ROUTE_ROWS}", segmentsRowsHtml.toString())
        } else {
            """
            <html xmlns:o="urn:schemas-microsoft-com:office:office" 
                  xmlns:w="urn:schemas-microsoft-com:office:word" 
                  xmlns="http://www.w3.org/TR/REC-html40">
            <head>
                <meta charset="utf-8">
                <title>Подорожній лист</title>
                <style>
                    body {
                        font-family: 'Arial', sans-serif;
                        font-size: 11pt;
                        line-height: 1.3;
                        color: #000000;
                        margin: 20px;
                    }
                    .header-table {
                        width: 100%;
                        border: none;
                        margin-bottom: 20px;
                    }
                    .header-table td {
                        border: none;
                        padding: 2px;
                    }
                    .title {
                        text-align: center;
                        font-size: 14pt;
                        font-weight: bold;
                        text-transform: uppercase;
                        margin-top: 10px;
                        margin-bottom: 5px;
                    }
                    .subtitle {
                        text-align: center;
                        font-size: 11pt;
                        font-style: italic;
                        margin-bottom: 20px;
                    }
                    .info-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-bottom: 20px;
                    }
                    .info-table td {
                        border: 1px solid #000000;
                        padding: 6px 10px;
                        font-size: 10.5pt;
                    }
                    .info-header {
                        background-color: #f2f2f2;
                        font-weight: bold;
                    }
                    .fuel-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-bottom: 20px;
                    }
                    .fuel-table th {
                        border: 1px solid #000000;
                        background-color: #f2f2f2;
                        padding: 6px;
                        font-size: 10pt;
                        font-weight: bold;
                    }
                    .fuel-table td {
                        border: 1px solid #000000;
                        padding: 6px;
                        font-size: 10.5pt;
                        text-align: center;
                    }
                    .route-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-bottom: 25px;
                    }
                    .route-table th {
                        border: 1px solid #000000;
                        background-color: #e6e6e6;
                        padding: 8px 4px;
                        font-size: 10pt;
                        font-weight: bold;
                    }
                    .route-table td {
                        border: 1px solid #000000;
                        padding: 6px;
                        font-size: 10pt;
                    }
                    .text-center {
                        text-align: center;
                    }
                    .text-right {
                        text-align: right;
                    }
                    .bold {
                        font-weight: bold;
                    }
                    .underline {
                        border-bottom: 1px solid #000000;
                    }
                    .footer-section {
                        width: 100%;
                        margin-top: 30px;
                        border: none;
                    }
                    .footer-section td {
                        border: none;
                        padding: 8px 4px;
                        font-size: 10.5pt;
                    }
                </style>
            </head>
            <body>
                <table class="header-table">
                    <tr>
                        <td style="width: 50%;"><strong>Організація:</strong> Службовий автотранспорт</td>
                        <td style="width: 50%; text-align: right;"><strong>Типова форма № 3</strong></td>
                    </tr>
                </table>

                <div class="title">ПОДОРОЖНІЙ ЛИСТ № ${waybill.id}</div>
                <div class="subtitle">службового легкового автомобіля від ${waybill.date} р.</div>

                <table class="info-table">
                    <tr>
                        <td class="info-header" style="width: 25%;">Автомобіль (марка, модель)</td>
                        <td style="width: 25%;" class="bold">${waybill.vehicleName}</td>
                        <td class="info-header" style="width: 25%;">Державний номерний знак</td>
                        <td style="width: 25%;" class="bold">${waybill.plateNumber}</td>
                    </tr>
                    <tr>
                        <td class="info-header">Водій (ПІБ)</td>
                        <td class="bold">${waybill.driverName}</td>
                        <td class="info-header">Режим роботи</td>
                        <td>Службове відрядження</td>
                    </tr>
                    <tr>
                        <td class="info-header">Вид палива</td>
                        <td class="bold">${waybill.fuelType}</td>
                        <td class="info-header">Показники одометра (виїзд)</td>
                        <td class="bold">${waybill.odometerStart} км</td>
                    </tr>
                    <tr>
                        <td class="info-header">Загальний пробіг за лист</td>
                        <td class="bold" style="color: #006600;">${waybill.calculatedDistance} км</td>
                        <td class="info-header">Показники одометра (повернення)</td>
                        <td class="bold">${waybill.odometerEnd} км</td>
                    </tr>
                </table>

                <h3 style="font-size: 11pt; margin-top: 15px; margin-bottom: 8px; text-transform: uppercase; border-bottom: 2px solid #000; padding-bottom: 3px;">РУХ ПАЛЬНОГО (літри)</h3>
                
                <table class="fuel-table">
                    <thead>
                        <tr>
                            <th>Залишок у баку</th>
                            <th>Видано (гараж)</th>
                            <th>Заправка на АЗС</th>
                            <th>Витрата факт</th>
                            <th>Витрата норма (на 100 км)</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td class="bold">0 л</td>
                            <td>0 л</td>
                            <td class="bold" style="background-color: #f9f9f9;">${waybill.fuelLitersEntered} л</td>
                            <td class="bold">${waybill.fuelLitersEntered} л</td>
                            <td style="color: #555;">10 л</td>
                        </tr>
                    </tbody>
                </table>

                <h3 style="font-size: 11pt; margin-top: 20px; margin-bottom: 8px; text-transform: uppercase; border-bottom: 2px solid #000; padding-bottom: 3px;">МАРШРУТ РУХУ АВТОМОБІЛЯ (Одеська область)</h3>

                <table class="route-table">
                    <thead>
                        <tr>
                            <th style="width: 5%;">№ з/п</th>
                            <th style="width: 30%;">Пункт відправлення (Звідки)</th>
                            <th style="width: 30%;">Пункт призначення (Куди)</th>
                            <th style="width: 10%;">Час виїзду</th>
                            <th style="width: 10%;">Час приїзду</th>
                            <th style="width: 10%;">Пробіг, км</th>
                            <th style="width: 15%;">Підпис водія</th>
                        </tr>
                    </thead>
                    <tbody>
                        $segmentsRowsHtml
                        <tr>
                            <td colspan="5" class="text-right bold">ВСЬОГО ПРОБІГУ (км):</td>
                            <td class="text-center bold" style="background-color: #f2f2f2; font-size: 11pt; color: #006600;">${waybill.calculatedDistance}</td>
                            <td></td>
                        </tr>
                    </tbody>
                </table>

                <table class="footer-section">
                    <tr>
                        <td style="width: 50%;">Водій автомобіль прийняв: ___________ (підпис)</td>
                        <td style="width: 50%;">Автомобіль здав водій: ___________ (підпис)</td>
                    </tr>
                    <tr>
                        <td>Виїзд дозволив (механік): ___________ (підпис)</td>
                        <td>Автомобіль прийняв (механік): ___________ (підпис)</td>
                    </tr>
                </table>

                <div style="margin-top: 35px; font-size: 8.5pt; text-align: center; color: #555555;">
                    Документ створено автоматично за допомогою додатка "Подорожній Лист". Копія відповідає встановленим вимогам.
                </div>
            </body>
            </html>
            """.trimIndent()
        }
    }

    fun exportToWord(context: Context, waybill: Waybill, customTemplate: String? = null): File? {
        val fileName = "Waybill_${waybill.id}_${waybill.date}_${waybill.plateNumber.replace(" ", "_")}.doc"
        val file = File(context.cacheDir, fileName)
        val htmlContent = generateHtmlContent(waybill, customTemplate)

        return try {
            FileOutputStream(file).use { out ->
                out.write(htmlContent.toByteArray(Charsets.UTF_8))
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportToPdf(context: Context, waybill: Waybill, customTemplate: String? = null) {
        val htmlContent = generateHtmlContent(waybill, customTemplate)
        val jobName = "Waybill_${waybill.id}_${waybill.date}"
        
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    printAdapter,
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
    }

    fun shareWordDocument(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/msword"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Подорожній лист")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Поділитись подорожнім листом (Word)"))
    }
}
