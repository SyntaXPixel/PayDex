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

/**
 * Lightweight Google Drive appDataFolder REST v3 helper using Play Services AuthorizationClient
 * and the app's existing OkHttpClient (zero Drive Java SDK / Guava dependencies).
 */
object GoogleDriveBackupHelper {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val BACKUP_FILE_NAME = "paydex_backup.json"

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

    private fun buildAuthRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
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

    suspend fun uploadBackup(accessToken: String, json: String): DriveUploadResult =
        withContext(Dispatchers.IO) {
            try {
                val payloadBytes = json.toByteArray(Charsets.UTF_8)
                val existingFileId = when (val findResult = findBackupFileId(accessToken)) {
                    is FindResult.Found -> findResult.fileId
                    is FindResult.NotFound -> null
                    is FindResult.Error -> return@withContext DriveUploadResult.Error(findResult.message)
                }

                val request = if (existingFileId != null) {
                    val url = "https://www.googleapis.com/upload/drive/v3/files/$existingFileId"
                        .toHttpUrl()
                        .newBuilder()
                        .addQueryParameter("uploadType", "media")
                        .build()
                    Request.Builder()
                        .url(url)
                        .header("Authorization", "Bearer $accessToken")
                        .patch(payloadBytes.toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                } else {
                    val boundary = "paydex_boundary_${System.currentTimeMillis()}"
                    val metadata = JSONObject().apply {
                        put("name", BACKUP_FILE_NAME)
                        put("parents", JSONArray().put("appDataFolder"))
                    }.toString()
                    val multipartBody = buildString {
                        append("--$boundary\r\n")
                        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                        append(metadata)
                        append("\r\n--$boundary\r\n")
                        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                        append(json)
                        append("\r\n--$boundary--\r\n")
                    }
                    val url = "https://www.googleapis.com/upload/drive/v3/files"
                        .toHttpUrl()
                        .newBuilder()
                        .addQueryParameter("uploadType", "multipart")
                        .build()
                    Request.Builder()
                        .url(url)
                        .header("Authorization", "Bearer $accessToken")
                        .post(
                            multipartBody.toByteArray(Charsets.UTF_8)
                                .toRequestBody("multipart/related; boundary=$boundary".toMediaType())
                        )
                        .build()
                }

                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext DriveUploadResult.Error(parseHttpError(response.code, raw))
                    }
                    val fileId = try {
                        JSONObject(raw).optString("id").ifBlank { existingFileId.orEmpty() }
                    } catch (_: Exception) {
                        existingFileId.orEmpty()
                    }
                    DriveUploadResult.Success(
                        fileId = fileId,
                        bytes = payloadBytes.size.toLong(),
                        syncedAt = System.currentTimeMillis()
                    )
                }
            } catch (exc: IOException) {
                DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "No internet connection")
            } catch (exc: Exception) {
                DriveUploadResult.Error(exc.message?.takeIf { it.isNotBlank() } ?: "Google Drive upload failed")
            }
        }

    suspend fun downloadBackup(accessToken: String): DriveDownloadResult =
        withContext(Dispatchers.IO) {
            try {
                val fileId = when (val findResult = findBackupFileId(accessToken)) {
                    is FindResult.Found -> findResult.fileId
                    is FindResult.NotFound -> return@withContext DriveDownloadResult.NotFound
                    is FindResult.Error -> return@withContext DriveDownloadResult.Error(findResult.message)
                }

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

    private sealed class FindResult {
        data class Found(val fileId: String) : FindResult()
        data object NotFound : FindResult()
        data class Error(val message: String) : FindResult()
    }

    private fun findBackupFileId(accessToken: String): FindResult {
        val url = "https://www.googleapis.com/drive/v3/files"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name='$BACKUP_FILE_NAME'")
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
