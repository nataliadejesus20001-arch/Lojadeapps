package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

const val LOCAL_APK_PREFIX = "local://"
const val LOCAL_IMG_PREFIX = "local_img://"

data class ImportedApkInfo(
    val localRef: String,
    val fileName: String,
    val filePath: String,
    val sizeMb: Double,
    val packageName: String?,
    val versionName: String?,
    val appLabel: String?
)

sealed interface InAppDownloadResult {
    data class DownloadedFile(
        val fileName: String,
        val filePath: String,
        val sizeMb: Double,
        val savedToPublicDownloads: Boolean
    ) : InAppDownloadResult

    data class LocalApkReady(
        val fileName: String,
        val filePath: String,
        val sizeMb: Double
    ) : InAppDownloadResult

    data object NoLinkConfigured : InAppDownloadResult

    data class WebPageOnly(val url: String) : InAppDownloadResult

    data class Failed(val reason: String) : InAppDownloadResult
}

object DownloadHelper {
    private const val TAG = "DownloadHelper"
    private const val APK_FOLDER = "nexo_apks"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun getApkDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.cacheDir, "apks")
        val dir = File(base, APK_FOLDER)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isLocalApkRef(rawUrl: String): Boolean = rawUrl.trim().startsWith(LOCAL_APK_PREFIX)

    fun extractLocalFileName(rawUrl: String): String =
        rawUrl.trim().removePrefix(LOCAL_APK_PREFIX).substringAfterLast("/").trim()

    fun findLocalApkFile(context: Context, appTitle: String, rawDownloadUrl: String): File? {
        val dir = getApkDir(context)
        if (isLocalApkRef(rawDownloadUrl)) {
            val fileName = extractLocalFileName(rawDownloadUrl)
            if (fileName.isNotBlank()) {
                val f = File(dir, fileName)
                if (f.exists() && f.length() > 0L) return f
            }
        }
        val safeName = sanitizeApkFileName(appTitle)
        val fallback = File(dir, safeName)
        return if (fallback.exists() && fallback.length() > 0L) fallback else null
    }

    fun isPlaceholderOrEmptyUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return true
        if (isLocalApkRef(clean)) return false
        val uri = runCatching { Uri.parse(clean) }.getOrNull() ?: return true
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path?.lowercase().orEmpty().trimEnd('/')
        // Old default catalog entries used bare https://github.com as a placeholder
        if ((host == "github.com" || host == "www.github.com") && path.isEmpty()) {
            return true
        }
        return false
    }

    fun isGitHubPlaceholder(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank() || isLocalApkRef(clean)) return false
        val uri = runCatching { Uri.parse(clean) }.getOrNull() ?: return false
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path?.lowercase().orEmpty().trimEnd('/')
        return (host == "github.com" || host == "www.github.com") && path.isEmpty()
    }

    fun sanitizeApkFileName(rawName: String): String {
        val cleaned = rawName.trim()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "nexo_app" }
        return if (cleaned.lowercase().endsWith(".apk")) cleaned else "$cleaned.apk"
    }

    suspend fun importLocalApk(context: Context, sourceUri: Uri): Result<ImportedApkInfo> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                var displayName: String? = null
                resolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) displayName = cursor.getString(idx)
                    }
                }
                val fileName = sanitizeApkFileName(displayName ?: "app_${System.currentTimeMillis() % 100000}.apk")
                val destFile = File(getApkDir(context), fileName)

                resolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Não foi possível ler o arquivo selecionado."))

                val bytes = destFile.length()
                if (bytes <= 0L) {
                    destFile.delete()
                    return@withContext Result.failure(IllegalStateException("O arquivo selecionado está vazio."))
                }
                val sizeMb = ((bytes / (1024.0 * 1024.0)) * 10.0).toInt() / 10.0

                // Inspect APK metadata safely if the file is a valid Android package archive
                var pkgName: String? = null
                var versionName: String? = null
                var appLabel: String? = null
                try {
                    val pm = context.packageManager
                    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageArchiveInfo(destFile.absolutePath, PackageManager.PackageInfoFlags.of(0))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(destFile.absolutePath, 0)
                    }
                    if (info != null) {
                        pkgName = info.packageName
                        versionName = info.versionName
                        info.applicationInfo?.let { appInfo ->
                            appInfo.sourceDir = destFile.absolutePath
                            appInfo.publicSourceDir = destFile.absolutePath
                            appLabel = pm.getApplicationLabel(appInfo)?.toString()?.takeIf { it.isNotBlank() }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Não foi possível ler metadados do APK: ${e.message}")
                }

                Result.success(
                    ImportedApkInfo(
                        localRef = "$LOCAL_APK_PREFIX$fileName",
                        fileName = fileName,
                        filePath = destFile.absolutePath,
                        sizeMb = sizeMb.coerceAtLeast(0.1),
                        packageName = pkgName,
                        versionName = versionName,
                        appLabel = appLabel
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao importar APK local", e)
                Result.failure(IllegalStateException("Falha ao anexar o arquivo APK: ${e.message ?: "erro desconhecido"}"))
            }
        }

    suspend fun downloadFileInApp(
        context: Context,
        appTitle: String,
        rawDownloadUrl: String,
        onProgress: (fraction: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): InAppDownloadResult = withContext(Dispatchers.IO) {
        val cleanUrl = rawDownloadUrl.trim()

        if (isPlaceholderOrEmptyUrl(cleanUrl)) {
            return@withContext InAppDownloadResult.NoLinkConfigured
        }

        if (isLocalApkRef(cleanUrl)) {
            val fileName = extractLocalFileName(cleanUrl)
            val file = File(getApkDir(context), fileName)
            return@withContext if (file.exists() && file.length() > 0L) {
                val sizeMb = ((file.length() / (1024.0 * 1024.0)) * 10.0).toInt() / 10.0
                onProgress(1f, file.length(), file.length())
                InAppDownloadResult.LocalApkReady(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    sizeMb = sizeMb.coerceAtLeast(0.1)
                )
            } else {
                InAppDownloadResult.Failed("O APK local ($fileName) não está neste aparelho. Selecione novamente no Painel Admin ou use um link direto HTTPS.")
            }
        }

        val uri = runCatching { Uri.parse(cleanUrl) }.getOrNull()
            ?: return@withContext InAppDownloadResult.Failed("URL de download inválida.")
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            return@withContext InAppDownloadResult.Failed("O link deve começar com https:// ou http://.")
        }

        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "NexoStore-Android/1.0")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext InAppDownloadResult.Failed("Servidor retornou erro HTTP ${response.code}.")
                }

                val body = response.body
                    ?: return@withContext InAppDownloadResult.Failed("Resposta vazia do servidor.")

                val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                val looksLikeBinary = contentType.contains("android.package-archive") ||
                    contentType.contains("octet-stream") ||
                    contentType.contains("zip") ||
                    contentType.contains("apk") ||
                    cleanUrl.lowercase().contains(".apk") ||
                    cleanUrl.lowercase().contains(".aab")

                if (contentType.contains("text/html") && !looksLikeBinary) {
                    return@withContext InAppDownloadResult.WebPageOnly(cleanUrl)
                }

                val fileName = sanitizeApkFileName(appTitle)
                val destFile = File(getApkDir(context), fileName)
                val totalBytes = body.contentLength()
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                var lastEmit = 0L

                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (totalBytes > 0 && downloaded >= totalBytes)) {
                                lastEmit = now
                                val fraction = if (totalBytes > 0) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.99f)
                                } else {
                                    0.5f
                                }
                                onProgress(fraction, downloaded, totalBytes)
                            }
                        }
                    }
                }

                val finalBytes = destFile.length()
                val sizeMb = ((finalBytes / (1024.0 * 1024.0)) * 10.0).toInt() / 10.0
                onProgress(1f, finalBytes, finalBytes)

                // Mirror to public Downloads folder on Android 10+ via MediaStore (zero permissions)
                val savedPublic = mirrorToPublicDownloads(context, destFile, fileName)

                InAppDownloadResult.DownloadedFile(
                    fileName = fileName,
                    filePath = destFile.absolutePath,
                    sizeMb = sizeMb.coerceAtLeast(0.1),
                    savedToPublicDownloads = savedPublic
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha no download interno de $cleanUrl", e)
            InAppDownloadResult.Failed("Não foi possível baixar o arquivo: ${e.message ?: "verifique o link direto."}")
        }
    }

    private fun mirrorToPublicDownloads(context: Context, sourceFile: File, fileName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NexoStore")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(itemUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao espelhar APK em Downloads: ${e.message}")
            false
        }
    }

    fun openLocalApkWithSystem(context: Context, file: File): Result<Unit> {
        return try {
            if (!file.exists()) {
                return Result.failure(IllegalStateException("Arquivo APK não encontrado."))
            }
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Nenhum instalador respondeu ao abrir APK: ${e.message}")
            Result.failure(IllegalStateException("Arquivo salvo em Downloads/NexoStore/${file.name}. Abra pelo gerenciador de arquivos se o instalador não iniciar."))
        }
    }

    fun openExternalUrlExplicitly(context: Context, rawUrl: String): Result<Unit> {
        return try {
            val uri = Uri.parse(rawUrl.trim())
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Nenhum aplicativo encontrado para abrir o link."))
        }
    }

    fun getIconsDir(context: Context): File {
        val dir = File(context.filesDir, "nexo_icons")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun isLocalImageRef(rawUrl: String): Boolean = rawUrl.trim().startsWith(LOCAL_IMG_PREFIX)

    fun resolveLocalImageFile(context: Context, rawUrl: String): File? {
        if (!isLocalImageRef(rawUrl)) return null
        val name = rawUrl.trim().removePrefix(LOCAL_IMG_PREFIX).substringAfterLast("/").trim()
        if (name.isBlank()) return null
        val file = File(getIconsDir(context), name)
        return if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun importLocalIcon(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "icon_${System.currentTimeMillis()}.jpg"
                val destFile = File(getIconsDir(context), fileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("Não foi possível ler a imagem selecionada."))
                if (destFile.length() <= 0L) {
                    destFile.delete()
                    return@withContext Result.failure(IllegalStateException("A imagem selecionada está vazia."))
                }
                Result.success("$LOCAL_IMG_PREFIX$fileName")
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Erro ao importar imagem: ${e.message ?: "desconhecido"}"))
            }
        }
}
