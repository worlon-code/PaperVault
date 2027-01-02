package com.worloncode.papervault.feature.backup

import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.worloncode.papervault.core.backup.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URLEncoder
import java.util.UUID
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}

internal class DriveClient(context: Context) : DriveTransport {
    private val auth = Identity.getAuthorizationClient(context.applicationContext)
    private var token: String? = null

    suspend fun connect(): IntentSenderRequest? {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.appdata")))
            .build()
        val result = auth.authorize(request).awaitResult()
        if (result.hasResolution()) {
            val intent = requireNotNull(result.pendingIntent)
            return IntentSenderRequest.Builder(intent.intentSender).build()
        }
        token = requireNotNull(result.accessToken)
        return null
    }

    fun accept(intent: Intent) {
        token = requireNotNull(auth.getAuthorizationResultFromIntent(intent).accessToken)
    }

    suspend fun disconnect() {
        val held = token ?: return
        token = null
        auth.clearToken(ClearTokenRequest.builder().setToken(held).build()).awaitResult()
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        type: String? = null,
        write: (java.io.OutputStream.() -> Unit)? = null,
    ): ByteArray = withContext(Dispatchers.IO) {
        val connection = java.net.URI("https://www.googleapis.com/$path").toURL().openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.requestMethod = method
            connection.setRequestProperty("Authorization", "Bearer ${checkNotNull(token)}")
            if (write != null) {
                connection.setRequestProperty("Content-Type", type)
                connection.doOutput = true
                connection.setChunkedStreamingMode(65536)
                connection.outputStream.use { it.write() }
            }
            if (connection.responseCode == 401) disconnect()
            check(connection.responseCode in 200..299)
            if (connection.responseCode == 204) byteArrayOf() else connection.inputStream.use { it.readBackup() }
        } finally {
            connection.disconnect()
        }
    }

    private fun ByteArray.json() = Json.parseToJsonElement(decodeToString()).jsonObject
    private fun String.encoded() = URLEncoder.encode(this, "UTF-8")

    suspend fun account(): String = request("drive/v3/about?fields=user(emailAddress)")
        .json().getValue("user").jsonObject.getValue("emailAddress").jsonPrimitive.content

    override suspend fun list(): List<DriveFile> {
        val files = mutableListOf<DriveFile>()
        var page: String? = null
        do {
            val query = "drive/v3/files?spaces=appDataFolder&fields=nextPageToken,files(id,name,size)&pageSize=1000" +
                (page?.let { "&pageToken=${it.encoded()}" } ?: "")
            val response = request(query).json()
            for (item in response.getValue("files").jsonArray) {
                val file = item.jsonObject
                files.add(DriveFile(file.getValue("id").jsonPrimitive.content, file.getValue("name").jsonPrimitive.content,
                    file["size"]?.jsonPrimitive?.longOrNull ?: 0))
            }
            page = response["nextPageToken"]?.jsonPrimitive?.contentOrNull
        } while (page != null)
        return files
    }

    override suspend fun upload(name: String, bytes: ByteArray): DriveFile {
        val boundary = UUID.randomUUID().toString()
        val metadata = buildJsonObject {
            put("name", name)
            putJsonArray("parents") { add("appDataFolder") }
        }
        val response = request("upload/drive/v3/files?uploadType=multipart&fields=id", "POST",
            "multipart/related; boundary=$boundary") {
            write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n".encodeToByteArray())
            write("--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".encodeToByteArray())
            write(bytes)
            write("\r\n--$boundary--\r\n".encodeToByteArray())
        }
        return DriveFile(response.json().getValue("id").jsonPrimitive.content, name, bytes.size.toLong())
    }

    override suspend fun download(file: DriveFile) = request("drive/v3/files/${file.id.encoded()}?alt=media")
    override suspend fun delete(file: DriveFile) {
        request("drive/v3/files/${file.id.encoded()}", "DELETE")
    }
}

internal fun InputStream.readBackup(): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(65536)
    while (true) {
        val size = read(buffer)
        if (size < 0) break
        require(result.size() + size <= MAX_BACKUP_BYTES)
        result.write(buffer, 0, size)
    }
    return result.toByteArray()
}
