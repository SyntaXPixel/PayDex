package com.example.util

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthOutcome()
    data class Error(val message: String) : DriveAuthOutcome()
}

sealed class DriveUploadResult {
    data class Success(val fileId: String, val bytes: Long, val syncedAt: Long) : DriveUploadResult()
    data class Error(val message: String) : DriveUploadResult()
}

sealed class DriveDownloadResult {
    data class Success(val json: String, val bytes: Long) : DriveDownloadResult()
    data object NotFound : DriveDownloadResult()
    data class Error(val message: String) : DriveDownloadResult()
}

data class DriveBackupFileMeta(
    val fileId: String,
    val fileName: String,
    val profileId: String,
    val displayName: String,
    val entryCount: Int,
    val modifiedAt: Long,
    val sizeBytes: Long,
    val appVersion: String
)

sealed class DriveListResult {
    data class Success(val files: List<DriveBackupFileMeta>) : DriveListResult()
    data class Error(val message: String) : DriveListResult()
}

sealed class DriveDeleteResult {
    data object Success : DriveDeleteResult()
    data class Error(val message: String) : DriveDeleteResult()
}

/**
 * Lightweight Google Drive appDataFolder REST v3 helper using Play Services AuthorizationClient
 * and the app's existing OkHttpClient (zero Drive Java SDK / Guava dependencies).
 *
 * Supports:
 * - Non-sensitive `email` scope to show the exact connected Gmail address
 * - Separate per-profile backup files: `paydex_profile_<id>.json` (+ `.prev.json` rotation)
 * - Legacy single-file `paydex_backup.json` fallback
 */
object GoogleDriveBackupHelper {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
    const val BACKUP_FILE_NAME = "paydex_backup.json"
    const val PROFILE_FILE_PREFIX = "paydex_profile_"

    private const val SETUP_HINT_ERROR =
        "Add SHA-1 & Android OAuth Client ID in Cloud Console (see GOOGLE_DRIVE_SETUP.md)"

    private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun sanitizeProfileId(rawId: String): String =
        rawId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun profileFileName(profileId: String): String =
        "$PROFILE_FILE_PREFIX${sanitizeProfileId(profileId)}.json"

    fun prevProfileFileName(profileId: String): String =
        "$PROFILE_FILE_PREFIX${sanitizeProfileId(profileId)}.prev.json"

    private fun buildAuthRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE), Scope(EMAIL_SCOPE)))
            .build()

    fun requestAuthorization(
        context: Context,
        onOutcome: (DriveAuthOutcome) -> Unit
    ) {
        try {
            Identity.getAuthorizationClient(context)
                .authorize(buildAuthRequest())
                .addOnSuccessListener { result ->
                    if (result.hasResolution()) {
                        val sender = result.pendingIntent?.intentSender
                        if (sender != null) {
                            onOutcome(DriveAuthOutcome.NeedsResolution(sender))
                        } else {
                            onOutcome(DriveAuthOutcome.Error("Missing Google Drive consent screen"))
                        }
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            onOutcome(DriveAuthOutcome.Authorized(token))
                        } else {
                            onOutcome(DriveAuthOutcome.Error("Could not obtain Google Drive access token"))
                        }
                    }
                }
                .addOnFailureListener { exc ->
                    onOutcome(DriveAuthOutcome.Error(mapAuthException(exc)))
                }
        } catch (exc: Exception) {
            onOutcome(DriveAuthOutcome.Error(mapAuthException(exc)))
        }
    }

    fun parseAuthorizationResult(context: Context, data: Intent?): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Error("Google Drive sign-in canceled")
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Error("Could not obtain Google Drive access token")
            }
        } catch (exc: Exception) {
            DriveAuthOutcome.Error(mapAuthException(exc))
        }
    }

    private fun mapAuthException(exc: Exception): String {
        if (exc is ApiException) {
            return when (exc.statusCode) {
                10, 16, 17 -> SETUP_HINT_ERROR
                12501 -> "Google Drive sign-in canceled"
                else -> exc.message?.takeIf { it.isNotBlank() }
                    ?: "Google Drive auth failed (code ${exc.statusCode})"
            }
        }
        return exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive authorization failed"
    }

    suspend fun fetchConnectedEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v2/userinfo")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val raw = response.body?.string().orEmpty()
                JSONObject(raw).optString("email").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadProfileBackup(
        accessToken: String,
        profileId: String,
        profileName: String,
        entryCount: Int,
        appVersion: String,
        json: String
    ): DriveUploadResult = withContext(Dispatchers.IO) {
        try {
            val currentName = profileFileName(profileId)
            val prevName = prevProfileFileName(profileId)
            val payloadBytes = json.toByteArray(Charsets.UTF_8)

            // Rotate previous version to .prev.json if a current file exists
            val existingCurrent = findFileByName(accessToken, currentName)
            if (existingCurrent is FindResult.Found) {
                val oldJson = downloadRawById(accessToken, existingCurrent.fileId)
                if (oldJson != null && oldJson.isNotBlank()) {
                    val prevFile = findFileByName(accessToken, prevName)
                    val prevId = (prevFile as? FindResult.Found)?.fileId
                    val prevAppProps = JSONObject().apply {
                        put("profileId", sanitizeProfileId(profileId))
                        put("isPrev", "true")
                    }
                    putFileContent(
                        accessToken = accessToken,
                        fileName = prevName,
                        existingFileId = prevId,
                        contentBytes = oldJson.toByteArray(Charsets.UTF_8),
                        appProperties = prevAppProps
                    )
                }
            }

            val existingId = (existingCurrent as? FindResult.Found)?.fileId
            val appProps = JSONObject().apply {
                put("profileId", sanitizeProfileId(profileId))
                put("displayName", profileName.take(60))
                put("entryCount", entryCount.toString())
                put("appVersion", appVersion.take(24))
            }

            val result = putFileContent(
                accessToken = accessToken,
                fileName = currentName,
                existingFileId = existingId,
                contentBytes = payloadBytes,
                appProperties = appProps
            )
            if (result is DriveUploadResult.Success) {
                // Verify upload returned a real file id and non-empty payload size
                if (result.fileId.isBlank() || result.bytes <= 0L) {
                    return@withContext DriveUploadResult.Error("Upload verification failed — please retry")
                }
            }
            result
        } catch (exc: IOException) {
            DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
        } catch (exc: Exception) {
            DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive upload failed")
        }
    }

    suspend fun uploadBackup(accessToken: String, json: String): DriveUploadResult =
        withContext(Dispatchers.IO) {
            try {
                val payloadBytes = json.toByteArray(Charsets.UTF_8)
                val existingFileId = when (val findResult = findFileByName(accessToken, BACKUP_FILE_NAME)) {
                    is FindResult.Found -> findResult.fileId
                    is FindResult.NotFound -> null
                    is FindResult.Error -> return@withContext DriveUploadResult.Error(findResult.message)
                }
                putFileContent(accessToken, BACKUP_FILE_NAME, existingFileId, payloadBytes, null)
            } catch (exc: IOException) {
                DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive upload failed")
            }
        }

    suspend fun listBackupProfiles(accessToken: String): DriveListResult =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://www.googleapis.com/drive/v3/files"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("spaces", "appDataFolder")
                    .addQueryParameter("fields", "files(id,name,modifiedTime,size,appProperties)")
                    .addQueryParameter("pageSize", "50")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext DriveListResult.Error(parseHttpError(response.code, raw))
                    }
                    val arr = try {
                        JSONObject(raw).optJSONArray("files")
                    } catch (_: Exception) {
                        null
                    } ?: JSONArray()

                    val list = mutableListOf<DriveBackupFileMeta>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val fileName = obj.optString("name")
                        // Skip .prev.json rotation copies from primary shelf list
                        if (fileName.endsWith(".prev.json")) continue
                        val isProfileFile = fileName.startsWith(PROFILE_FILE_PREFIX) && fileName.endsWith(".json")
                        val isLegacyFile = fileName == BACKUP_FILE_NAME
                        if (!isProfileFile && !isLegacyFile) continue

                        val props = obj.optJSONObject("appProperties")
                        val profileId = props?.optString("profileId")?.takeIf { it.isNotBlank() }
                            ?: if (isProfileFile) {
                                fileName.removePrefix(PROFILE_FILE_PREFIX).removeSuffix(".json")
                            } else {
                                "legacy"
                            }
                        val displayName = props?.optString("displayName")?.takeIf { it.isNotBlank() }
                            ?: if (isLegacyFile) "Personal" else profileId
                        val entryCount = props?.optString("entryCount")?.toIntOrNull() ?: 0
                        val appVersion = props?.optString("appVersion").orEmpty()
                        val modifiedTime = parseIsoTime(obj.optString("modifiedTime"))
                        val sizeBytes = obj.optString("size").toLongOrNull() ?: 0L

                        list.add(
                            DriveBackupFileMeta(
                                fileId = obj.optString("id"),
                                fileName = fileName,
                                profileId = profileId,
                                displayName = displayName,
                                entryCount = entryCount,
                                modifiedAt = modifiedTime,
                                sizeBytes = sizeBytes,
                                appVersion = appVersion
                            )
                        )
                    }
                    DriveListResult.Success(list.sortedByDescending { it.modifiedAt })
                }
            } catch (exc: IOException) {
                DriveListResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveListResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Could not read Drive backups")
            }
        }

    suspend fun downloadFileById(accessToken: String, fileId: String): DriveDownloadResult =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://www.googleapis.com/drive/v3/files/$fileId"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("alt", "media")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext DriveDownloadResult.Error(parseHttpError(response.code, raw))
                    }
                    DriveDownloadResult.Success(
                        json = raw,
                        bytes = raw.toByteArray(Charsets.UTF_8).size.toLong()
                    )
                }
            } catch (exc: IOException) {
                DriveDownloadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveDownloadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive restore failed")
            }
        }

    suspend fun downloadBackup(accessToken: String): DriveDownloadResult =
        withContext(Dispatchers.IO) {
            try {
                val fileId = when (val findResult = findFileByName(accessToken, BACKUP_FILE_NAME)) {
                    is FindResult.Found -> findResult.fileId
                    is FindResult.NotFound -> return@withContext DriveDownloadResult.NotFound
                    is FindResult.Error -> return@withContext DriveDownloadResult.Error(findResult.message)
                }
                downloadFileById(accessToken, fileId)
            } catch (exc: IOException) {
                DriveDownloadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveDownloadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive restore failed")
            }
        }

    suspend fun deleteProfileBackup(accessToken: String, profileId: String): DriveDeleteResult =
        withContext(Dispatchers.IO) {
            try {
                var firstErr: String? = null
                val names = if (profileId == "legacy") {
                    listOf(BACKUP_FILE_NAME)
                } else {
                    listOf(profileFileName(profileId), prevProfileFileName(profileId))
                }
                names.forEach { name ->
                    when (val found = findFileByName(accessToken, name)) {
                        is FindResult.Found -> {
                            val del = deleteFileById(accessToken, found.fileId)
                            if (del is DriveDeleteResult.Error && firstErr == null) {
                                firstErr = del.message
                            }
                        }
                        is FindResult.Error -> if (firstErr == null) firstErr = found.message
                        is FindResult.NotFound -> {}
                    }
                }
                if (firstErr != null) DriveDeleteResult.Error(firstErr!!) else DriveDeleteResult.Success
            } catch (exc: IOException) {
                DriveDeleteResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveDeleteResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Could not delete backup")
            }
        }

    suspend fun deleteBackupFile(
        accessToken: String,
        fileId: String,
        profileId: String
    ): DriveDeleteResult = withContext(Dispatchers.IO) {
        try {
            val primary = if (fileId.isNotBlank()) {
                deleteFileById(accessToken, fileId)
            } else {
                DriveDeleteResult.Success
            }
            if (primary is DriveDeleteResult.Error) return@withContext primary
            // Also clean up matching .prev.json copy when deleting a profile backup
            if (profileId.isNotBlank() && profileId != "legacy") {
                val prev = findFileByName(accessToken, prevProfileFileName(profileId))
                if (prev is FindResult.Found) {
                    deleteFileById(accessToken, prev.fileId)
                }
            }
            DriveDeleteResult.Success
        } catch (exc: IOException) {
            DriveDeleteResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
        } catch (exc: Exception) {
            DriveDeleteResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Could not delete backup")
        }
    }

    private fun deleteFileById(accessToken: String, fileId: String): DriveDeleteResult {
        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful && response.code != 404) {
                return DriveDeleteResult.Error(parseHttpError(response.code, response.body?.string().orEmpty()))
            }
            return DriveDeleteResult.Success
        }
    }

    private fun putFileContent(
        accessToken: String,
        fileName: String,
        existingFileId: String?,
        contentBytes: ByteArray,
        appProperties: JSONObject?
    ): DriveUploadResult {
        val request = if (existingFileId != null) {
            if (appProperties != null) {
                // Use multipart PATCH when updating metadata (entryCount/displayName) + media together
                val boundary = "paydex_boundary_${System.currentTimeMillis()}"
                val metadata = JSONObject().apply {
                    put("name", fileName)
                    put("appProperties", appProperties)
                }.toString()
                val bodyBytes = buildMultipartBytes(boundary, metadata, contentBytes)
                val url = "https://www.googleapis.com/upload/drive/v3/files/$existingFileId"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("uploadType", "multipart")
                    .build()
                Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(bodyBytes.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
                    .build()
            } else {
                val url = "https://www.googleapis.com/upload/drive/v3/files/$existingFileId"
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("uploadType", "media")
                    .build()
                Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(contentBytes.toRequestBody(JSON_MEDIA_TYPE))
                    .build()
            }
        } else {
            val boundary = "paydex_boundary_${System.currentTimeMillis()}"
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("parents", JSONArray().put("appDataFolder"))
                if (appProperties != null) put("appProperties", appProperties)
            }.toString()
            val bodyBytes = buildMultipartBytes(boundary, metadata, contentBytes)
            val url = "https://www.googleapis.com/upload/drive/v3/files"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("uploadType", "multipart")
                .build()
            Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .post(bodyBytes.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
                .build()
        }

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return DriveUploadResult.Error(parseHttpError(response.code, raw))
            }
            val fileId = try {
                JSONObject(raw).optString("id").ifBlank { existingFileId.orEmpty() }
            } catch (_: Exception) {
                existingFileId.orEmpty()
            }
            return DriveUploadResult.Success(
                fileId = fileId,
                bytes = contentBytes.size.toLong(),
                syncedAt = System.currentTimeMillis()
            )
        }
    }

    private fun buildMultipartBytes(boundary: String, metadataJson: String, payloadBytes: ByteArray): ByteArray {
        val header = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadataJson\r\n--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
            .toByteArray(Charsets.UTF_8)
        val footer = "\r\n--$boundary--".toByteArray(Charsets.UTF_8)
        return header + payloadBytes + footer
    }

    private fun downloadRawById(accessToken: String, fileId: String): String? {
        return try {
            val url = "https://www.googleapis.com/drive/v3/files/$fileId"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("alt", "media")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private sealed class FindResult {
        data class Found(val fileId: String) : FindResult()
        data object NotFound : FindResult()
        data class Error(val message: String) : FindResult()
    }

    private fun findFileByName(accessToken: String, fileName: String): FindResult {
        val url = "https://www.googleapis.com/drive/v3/files"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name='$fileName'")
            .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
            .addQueryParameter("pageSize", "5")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return FindResult.Error(parseHttpError(response.code, raw))
            }
            val files = try {
                JSONObject(raw).optJSONArray("files")
            } catch (_: Exception) {
                null
            }
            val firstId = files?.optJSONObject(0)?.optString("id").orEmpty()
            return if (firstId.isNotBlank()) FindResult.Found(firstId) else FindResult.NotFound
        }
    }

    private fun parseIsoTime(raw: String): Long {
        if (raw.isBlank()) return 0L
        return try {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.parse(raw)?.time ?: 0L
        } catch (_: Exception) {
            try {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.parse(raw)?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    private fun parseHttpError(code: Int, rawBody: String): String {
        val apiMessage = try {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        return when (code) {
            401 -> "Google Drive session expired — reconnect Drive"
            403 -> apiMessage ?: "Google Drive access denied — check test user & API setup"
            404 -> "Backup file not found on Google Drive"
            else -> apiMessage ?: "Google Drive error (HTTP $code)"
        }
    }
}
