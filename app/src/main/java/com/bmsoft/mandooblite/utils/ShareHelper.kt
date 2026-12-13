package com.bmsoft.mandooblite.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ShareHelper {
    fun sharePdf(context: Context, file: File, title: String = "مشاركة التقرير") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (ex: Exception) {
            Toast.makeText(context, "تعذر العثور على تطبيق لمشاركة الملف", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareJsonBackup(context: Context, file: File, title: String = "مشاركة نسخة احتياطية JSON") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (ex: Exception) {
            Toast.makeText(context, "تعذر العثور على تطبيق لمشاركة النسخة الاحتياطية", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePdfToWhatsApp(context: Context, file: File, message: String = "") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.whatsapp")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            sharePdf(context, file, message.ifBlank { "مشاركة التقرير" })
        }
    }

    fun printPdf(context: Context, file: File, jobName: String = "MandoobLite_Report") {
        try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                Toast.makeText(context, "خدمة الطباعة غير متوفرة", Toast.LENGTH_SHORT).show()
                return
            }
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(file.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        FileInputStream(file).use { input ->
                            FileOutputStream(destination?.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر تشغيل الطابعة", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareExcelFile(context: Context, file: File, title: String = "مشاركة ملف Excel") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (ex: Exception) {
            Toast.makeText(context, "تعذر العثور على تطبيق لمشاركة ملف Excel", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendBackupEmail(
        context: Context,
        file: File,
        recipientEmail: String = "bm.2026.soft@gmail.com",
        subject: String = "نسخة احتياطية - مندوب لايت",
        body: String = "مرفق ملف النسخة الاحتياطية لبيانات تطبيق مندوب لايت بصيغة JSON."
    ) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                if (recipientEmail.isNotBlank()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
                }
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "إرسال النسخة الاحتياطية عبر البريد"))
        } catch (ex: Exception) {
            Toast.makeText(context, "تعذر العثور على تطبيق بريد إلكتروني", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendWhatsAppMessage(context: Context, phone: String, message: String) {
        try {
            val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
            val url = if (cleanPhone.isNotEmpty()) {
                "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
            } else {
                "https://wa.me/?text=${Uri.encode(message)}"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "تطبيق واتساب غير متاح على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }
}
