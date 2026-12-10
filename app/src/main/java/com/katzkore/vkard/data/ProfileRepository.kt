package com.katzkore.vkard.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.katzkore.vkard.domain.model.CardThemeConfig
import com.katzkore.vkard.domain.model.VCardProfile
import com.katzkore.vkard.domain.vcard.VCardParser
import com.katzkore.vkard.domain.vcard.VCardSerializer
import com.katzkore.vkard.domain.vcard.VCardTarget
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.vkardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vkard_preferences"
)

/**
 * Local offline persistence for the user's vCard profile, visual theme, and media assets.
 */
class ProfileRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val profileKey = stringPreferencesKey("vcard_profile_json")
    private val themeKey = stringPreferencesKey("card_theme_json")

    /**
     * Emits the persisted [VCardProfile], falling back to a default sample profile on first launch.
     */
    val profileFlow: Flow<VCardProfile> = context.vkardDataStore.data.map { prefs ->
        val raw = prefs[profileKey]
        if (raw.isNullOrBlank()) {
            VCardProfile()
        } else {
            runCatching { json.decodeFromString<VCardProfile>(raw) }
                .getOrElse { VCardProfile() }
        }
    }

    /**
     * Emits the persisted [CardThemeConfig].
     */
    val themeFlow: Flow<CardThemeConfig> = context.vkardDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        if (raw.isNullOrBlank()) {
            CardThemeConfig()
        } else {
            runCatching { json.decodeFromString<CardThemeConfig>(raw) }
                .getOrElse { CardThemeConfig() }
        }
    }

    /**
     * Persists [profile] locally in private DataStore.
     */
    suspend fun saveProfile(profile: VCardProfile) {
        val encoded = json.encodeToString(profile)
        context.vkardDataStore.edit { prefs ->
            prefs[profileKey] = encoded
        }
    }

    /**
     * Persists [theme] locally in private DataStore.
     */
    suspend fun saveTheme(theme: CardThemeConfig) {
        val encoded = json.encodeToString(theme)
        context.vkardDataStore.edit { prefs ->
            prefs[themeKey] = encoded
        }
    }

    /**
     * Imports a user-selected image URI as a square-cropped avatar file plus a compact NFC thumbnail.
     * Returns `(localFilePath, nfcJpegBase64)` or `null` if decoding failed.
     */
    suspend fun saveAvatarFromUri(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        val bitmap = decodeScaledBitmap(uri, maxDimension = 512) ?: return@withContext null
        val square = cropCenterSquare(bitmap)

        val imagesDir = File(context.filesDir, "images").apply { mkdirs() }
        val outFile = File(imagesDir, "avatar_${System.currentTimeMillis()}.jpg")
        deletePreviousImages(imagesDir, prefix = "avatar_")

        FileOutputStream(outFile).use { stream ->
            square.compress(Bitmap.CompressFormat.JPEG, 88, stream)
        }

        // Compact thumbnail (<= 8 KB) for fast NFC HCE tap transfer.
        val nfcThumb = Bitmap.createScaledBitmap(square, 96, 96, true)
        val nfcBytes = compressUnderBytes(nfcThumb, maxBytes = 7500)
        val nfcBase64 = Base64.encodeToString(nfcBytes, Base64.NO_WRAP)

        if (nfcThumb !== square) {
            nfcThumb.recycle()
        }
        if (square !== bitmap) {
            square.recycle()
        }
        bitmap.recycle()

        outFile.absolutePath to nfcBase64
    }

    /**
     * Imports a user-selected image URI as a local company logo PNG.
     */
    suspend fun saveCompanyLogoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = decodeScaledBitmap(uri, maxDimension = 256) ?: return@withContext null
        val imagesDir = File(context.filesDir, "images").apply { mkdirs() }
        val outFile = File(imagesDir, "logo_${System.currentTimeMillis()}.png")
        deletePreviousImages(imagesDir, prefix = "logo_")

        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()
        outFile.absolutePath
    }

    /**
     * Deletes local avatar or logo files when cleared by the user.
     */
    suspend fun clearImageFile(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
    }

    /**
     * Exports [profile] into a temporary `.vcf` file exposed via [FileProvider] for Android share sheet.
     */
    suspend fun createShareableVcfUri(profile: VCardProfile): Uri = withContext(Dispatchers.IO) {
        val vcardsDir = File(context.cacheDir, "vcards").apply { mkdirs() }
        val safeName = profile.displayFullName()
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .trim('_')
            .ifBlank { "vkard_contact" }
        val vcfFile = File(vcardsDir, "$safeName.vcf")
        val content = VCardSerializer.serialize(profile, VCardTarget.VCF_EXPORT)
        vcfFile.writeText(content, StandardCharsets.UTF_8)

        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            vcfFile
        )
    }

    /**
     * Writes [profile] as `.vcf` directly to a user-chosen document [uri].
     */
    suspend fun exportVcfToUri(profile: VCardProfile, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val content = VCardSerializer.serialize(profile, VCardTarget.VCF_EXPORT)
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(StandardCharsets.UTF_8))
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    /**
     * Reads and parses a `.vcf` document from [uri], preserving existing image paths on [baseProfile].
     */
    suspend fun importVcfFromUri(uri: Uri, baseProfile: VCardProfile): VCardProfile? =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(StandardCharsets.UTF_8).readText()
                } ?: return@runCatching null

                if (!text.contains("BEGIN:VCARD", ignoreCase = true)) {
                    return@runCatching null
                }
                VCardParser.parse(text, baseProfile = baseProfile)
            }.getOrNull()
        }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            return null
        }

        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > maxDimension * 2 ||
            (boundsOpts.outHeight / sampleSize) > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= maxDimension) {
            return decoded
        }
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = maxOf(1, (decoded.width * scale).toInt())
        val targetH = maxOf(1, (decoded.height * scale).toInt())
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }

    private fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        if (bitmap.width == bitmap.height) {
            return bitmap
        }
        val x = (bitmap.width - size) / 2
        val y = (bitmap.height - size) / 2
        return Bitmap.createBitmap(bitmap, x, y, size, size)
    }

    private fun compressUnderBytes(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var quality = 78
        var output: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            output = stream.toByteArray()
            quality -= 12
        } while (output.size > maxBytes && quality >= 20)
        return output
    }

    private fun deletePreviousImages(dir: File, prefix: String) {
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix)) {
                file.delete()
            }
        }
    }
}
