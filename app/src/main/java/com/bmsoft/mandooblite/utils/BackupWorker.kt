package com.bmsoft.mandooblite.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bmsoft.mandooblite.data.AppDatabase
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.FileContent
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

class BackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val accessToken = inputData.getString(KEY_ACCESS_TOKEN)
            val drive = buildDriveService(applicationContext, accessToken)
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR_MESSAGE to "يرجى ربط حساب Google Drive أولاً من الإعدادات")
                )

            val format = inputData.getString(KEY_FORMAT) ?: FORMAT_JSON
            val deleteOlder = inputData.getBoolean(KEY_DELETE_OLDER, true)

            val folder = getOrCreateBackupFolder(drive)

            // قائمة الملفات الموجودة قبل الرفع حتى لا نحذف إلا النسخ الأقدم بعد نجاح الرفع الجديد
            val existingFiles = drive.files().list()
                .setQ("'${folder.id}' in parents and trashed=false")
                .setFields("files(id, name, modifiedTime)")
                .execute()
                .files
                .orEmpty()

            val uploadedFile = if (format == FORMAT_DB) {
                val db = AppDatabase.getDatabase(applicationContext)
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
                val dbFile = File(applicationContext.getDatabasePath("mandoob_lite_database").absolutePath)
                if (!dbFile.exists()) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR_MESSAGE to "ملف قاعدة البيانات غير موجود")
                    )
                }
                val meta = com.google.api.services.drive.model.File().apply {
                    name = "backup_${System.currentTimeMillis()}.db"
                    parents = listOf(folder.id)
                }
                drive.files().create(meta, FileContent("application/octet-stream", dbFile))
                    .setFields("id, name")
                    .execute()
            } else {
                val jsonFile = JsonBackupManager.exportJsonToCacheFile(applicationContext)
                val meta = com.google.api.services.drive.model.File().apply {
                    name = jsonFile.name
                    parents = listOf(folder.id)
                }
                val result = drive.files().create(meta, FileContent("application/json", jsonFile))
                    .setFields("id, name")
                    .execute()
                runCatching { jsonFile.delete() }
                result
            }

            var deletedCount = 0
            if (deleteOlder) {
                existingFiles.filter { it.id != uploadedFile.id }.forEach { old ->
                    runCatching {
                        drive.files().delete(old.id).execute()
                        deletedCount++
                    }
                }
            }

            Result.success(
                workDataOf(
                    KEY_FORMAT to format,
                    KEY_UPLOADED_NAME to (uploadedFile.name ?: ""),
                    KEY_DELETED_COUNT to deletedCount
                )
            )
        } catch (e: UserRecoverableAuthIOException) {
            Result.failure(
                workDataOf(KEY_ERROR_MESSAGE to "تنتظر موافقة صلاحيات Google Drive، أعد ربط الحساب وحاول مجدداً")
            )
        } catch (e: GoogleJsonResponseException) {
            val detail = e.details?.message ?: e.statusMessage ?: "خطأ في خادم Drive (${e.statusCode})"
            Result.failure(workDataOf(KEY_ERROR_MESSAGE to "رفض Google Drive الطلب: $detail"))
        } catch (e: IOException) {
            if (runAttemptCount < 2) Result.retry()
            else Result.failure(workDataOf(KEY_ERROR_MESSAGE to "تعذر الاتصال بـ Google Drive، تحقق من الإنترنت"))
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(workDataOf(KEY_ERROR_MESSAGE to (e.localizedMessage ?: "حدث خطأ غير متوقع أثناء الرفع")))
        }
    }

    companion object {
        const val KEY_FORMAT = "backup_format"
        const val KEY_DELETE_OLDER = "delete_older"
        const val KEY_ACCESS_TOKEN = "drive_access_token"
        const val KEY_UPLOADED_NAME = "uploaded_name"
        const val KEY_DELETED_COUNT = "deleted_count"
        const val KEY_ERROR_MESSAGE = "error_message"
        const val FORMAT_JSON = "json"
        const val FORMAT_DB = "db"
        private const val FOLDER_NAME = "MandoobLiteBackup"

        fun buildDriveService(context: Context, accessToken: String? = null): Drive? {
            if (!accessToken.isNullOrBlank()) {
                val bearerInitializer = HttpRequestInitializer { request ->
                    request.headers.authorization = "Bearer $accessToken"
                    request.connectTimeout = 30_000
                    request.readTimeout = 30_000
                }
                return Drive.Builder(
                    NetHttpTransport(),
                    GsonFactory.getDefaultInstance(),
                    bearerInitializer
                ).setApplicationName("MandoobLite").build()
            }

            val account = GoogleSignIn.getLastSignedInAccount(context)?.account ?: return null
            val credential = GoogleAccountCredential.usingOAuth2(
                context,
                listOf(DriveScopes.DRIVE_FILE)
            ).apply {
                selectedAccount = account
            }
            return Drive.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential
            ).setApplicationName("MandoobLite").build()
        }

        private fun getOrCreateBackupFolder(drive: Drive): com.google.api.services.drive.model.File {
            val folderQuery = drive.files().list()
                .setQ("mimeType='application/vnd.google-apps.folder' and name='$FOLDER_NAME' and trashed=false")
                .setFields("files(id, name)")
                .execute()

            return folderQuery.files.firstOrNull() ?: drive.files().create(
                com.google.api.services.drive.model.File().apply {
                    name = FOLDER_NAME
                    mimeType = "application/vnd.google-apps.folder"
                }
            ).setFields("id, name").execute()
        }

        suspend fun downloadLatestJsonFromDrive(
            context: Context,
            accessToken: String? = null
        ): kotlin.Result<BackupPreviewInfo> =
            withContext(Dispatchers.IO) {
                runCatching {
                    val drive = buildDriveService(context, accessToken)
                        ?: throw IllegalStateException("يرجى ربط حساب Google Drive أولاً")
                    val folderQuery = drive.files().list()
                        .setQ("mimeType='application/vnd.google-apps.folder' and name='$FOLDER_NAME' and trashed=false")
                        .setFields("files(id, name)")
                        .execute()
                    val folder = folderQuery.files.firstOrNull()
                        ?: throw IllegalStateException("لا يوجد مجلد نسخ احتياطي في Google Drive بعد")

                    val files = drive.files().list()
                        .setQ("'${folder.id}' in parents and trashed=false")
                        .setOrderBy("modifiedTime desc")
                        .setFields("files(id, name, mimeType, modifiedTime)")
                        .execute()
                        .files
                        .orEmpty()

                    val latestJson = files.firstOrNull {
                        (it.name ?: "").endsWith(".json", ignoreCase = true) ||
                            it.mimeType == "application/json"
                    } ?: throw IllegalStateException("لم يتم العثور على نسخة JSON في Google Drive")

                    val out = ByteArrayOutputStream()
                    drive.files().get(latestJson.id).executeMediaAndDownloadTo(out)
                    val raw = out.toString(Charsets.UTF_8.name())
                    JsonBackupManager.parseAndValidatePreview(raw)
                }
            }
    }
}
