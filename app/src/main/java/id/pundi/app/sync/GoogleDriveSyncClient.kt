package id.pundi.app.sync

import id.pundi.app.data.ImageStorage
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class DriveFileMeta(
    val id: String,
    val name: String,
    val sha256: String?,
)

class GoogleDriveSyncClient {
    fun fetchSyncFileMeta(accessToken: String): Result<DriveFileMeta?> = runCatching {
        val url = "$DRIVE_FILES_URL?spaces=appDataFolder" +
            "&q=name%3D'$SYNC_FILE_NAME'%20and%20trashed%3Dfalse" +
            "&fields=files(id,name,appProperties)"
        val body = requestJson(url = url, method = "GET", accessToken = accessToken)
        val files = body.optJSONArray("files")
        if (files == null || files.length() == 0) {
            null
        } else {
            val obj = files.getJSONObject(0)
            val props = obj.optJSONObject("appProperties")
            DriveFileMeta(
                id = obj.getString("id"),
                name = obj.optString("name", SYNC_FILE_NAME),
                sha256 = props?.optString("sha256")?.takeIf { it.isNotBlank() },
            )
        }
    }

    fun listImageFiles(accessToken: String): Result<Map<String, DriveFileMeta>> = runCatching {
        val result = LinkedHashMap<String, DriveFileMeta>()
        var pageToken: String? = null
        do {
            val tokenParam = if (pageToken != null) "&pageToken=$pageToken" else ""
            val url = "$DRIVE_FILES_URL?spaces=appDataFolder" +
                "&q=name%20contains%20'img_'%20and%20trashed%3Dfalse" +
                "&pageSize=100&fields=nextPageToken,files(id,name,appProperties)$tokenParam"
            val body = requestJson(url = url, method = "GET", accessToken = accessToken)
            val files = body.optJSONArray("files")
            if (files != null) {
                for (i in 0 until files.length()) {
                    val obj = files.getJSONObject(i)
                    val name = obj.optString("name", "")
                    if (name.startsWith("img_") && name.endsWith(".jpg")) {
                        val hash = name.removePrefix("img_").removeSuffix(".jpg")
                        if (hash.length == 64) {
                            result[hash] = DriveFileMeta(
                                id = obj.getString("id"),
                                name = name,
                                sha256 = hash,
                            )
                        }
                    }
                }
            }
            pageToken = body.optString("nextPageToken").takeIf { it.isNotBlank() }
        } while (pageToken != null)
        result
    }

    fun downloadBytes(accessToken: String, fileId: String): Result<ByteArray> = runCatching {
        val conn = (URL("$DRIVE_FILES_URL/$fileId?alt=media").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = readAll(conn.errorStream ?: conn.inputStream).toString(Charsets.UTF_8)
                error("Gagal mengunduh file Drive (HTTP $code): $err")
            }
            readAll(conn.inputStream)
        } finally {
            conn.disconnect()
        }
    }

    fun uploadSyncJson(
        accessToken: String,
        existingFileId: String?,
        jsonBytes: ByteArray,
        sha256: String,
    ): Result<DriveFileMeta> = runCatching {
        val meta = JSONObject().apply {
            put("name", SYNC_FILE_NAME)
            if (existingFileId == null) {
                put("parents", org.json.JSONArray().put("appDataFolder"))
            }
            put("appProperties", JSONObject().put("sha256", sha256))
        }
        val uploaded = multipartUpload(
            accessToken = accessToken,
            existingFileId = existingFileId,
            metadataJson = meta.toString(),
            contentType = "application/json; charset=UTF-8",
            payload = jsonBytes,
        )
        DriveFileMeta(
            id = uploaded.getString("id"),
            name = uploaded.optString("name", SYNC_FILE_NAME),
            sha256 = sha256,
        )
    }

    fun uploadImage(
        accessToken: String,
        hash: String,
        jpegBytes: ByteArray,
    ): Result<DriveFileMeta> = runCatching {
        val name = ImageStorage.imageFileName(hash)
        val meta = JSONObject().apply {
            put("name", name)
            put("parents", org.json.JSONArray().put("appDataFolder"))
            put("appProperties", JSONObject().put("sha256", hash))
        }
        val uploaded = multipartUpload(
            accessToken = accessToken,
            existingFileId = null,
            metadataJson = meta.toString(),
            contentType = "image/jpeg",
            payload = jpegBytes,
        )
        DriveFileMeta(
            id = uploaded.getString("id"),
            name = uploaded.optString("name", name),
            sha256 = hash,
        )
    }

    private fun requestJson(url: String, method: String, accessToken: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return try {
            val code = conn.responseCode
            val text = readAll(if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream))
                .toString(Charsets.UTF_8)
            if (code !in 200..299) {
                error("Google Drive API error (HTTP $code): $text")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun multipartUpload(
        accessToken: String,
        existingFileId: String?,
        metadataJson: String,
        contentType: String,
        payload: ByteArray,
    ): JSONObject {
        val boundary = "pundi_${UUID.randomUUID()}"
        val endpoint = if (existingFileId != null) {
            "$DRIVE_UPLOAD_URL/$existingFileId?uploadType=multipart&fields=id,name,appProperties"
        } else {
            "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,appProperties"
        }
        val method = if (existingFileId != null) "PATCH" else "POST"

        val bodyOut = ByteArrayOutputStream()
        bodyOut.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
        bodyOut.write("Content-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(Charsets.UTF_8))
        bodyOut.write(metadataJson.toByteArray(Charsets.UTF_8))
        bodyOut.write("\r\n--$boundary\r\n".toByteArray(Charsets.UTF_8))
        bodyOut.write("Content-Type: $contentType\r\n\r\n".toByteArray(Charsets.UTF_8))
        bodyOut.write(payload)
        bodyOut.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        val bodyBytes = bodyOut.toByteArray()

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            setFixedLengthStreamingMode(bodyBytes.size)
        }
        return try {
            conn.outputStream.use { it.write(bodyBytes) }
            val code = conn.responseCode
            val text = readAll(if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream))
                .toString(Charsets.UTF_8)
            if (code !in 200..299) {
                error("Gagal upload ke Google Drive (HTTP $code): $text")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun readAll(stream: InputStream?): ByteArray {
        if (stream == null) return ByteArray(0)
        return stream.use { it.readBytes() }
    }

    companion object {
        const val SYNC_FILE_NAME = "pundi-sync.json"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val TIMEOUT_MS = 20_000
    }
}
