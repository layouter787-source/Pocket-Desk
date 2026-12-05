package com.pocketdesk.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/** Um arquivo importado pelo usuário. O arquivo fica no espaço privado do app; nada é executado. */
data class ImportedApp(
    val id: String,
    val displayName: String,
    val fileName: String,
    val kind: String,
    val sizeBytes: Long,
    val sha256: String,
    val source: String,
    val importedAtMillis: Long
)

class ImportException(message: String) : Exception(message)

/**
 * Biblioteca de aplicações importadas (Fase 1: importação segura e persistência).
 *
 * - Copia o arquivo escolhido pelo seletor do Android para `files/library/<id>/`.
 * - Aceita apenas .exe e .msi cujo cabeçalho confere com o tipo.
 * - Calcula o SHA-256 durante a cópia.
 * - Não executa nada. A remoção apaga a pasta inteira do aplicativo.
 */
class AppLibrary(private val context: Context) {

    private val libraryDir = File(context.filesDir, "library")
    private val indexFile = File(context.filesDir, "library_index.json")

    @Synchronized
    fun list(): List<ImportedApp> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val array = JSONArray(indexFile.readText())
            (0 until array.length())
                .map { fromJson(array.getJSONObject(it)) }
                .sortedByDescending { it.importedAtMillis }
        } catch (e: Exception) {
            // Índice corrompido: guarda uma cópia para não perder informação e recomeça vazio.
            indexFile.renameTo(File(context.filesDir, "library_index.corrompido.json"))
            emptyList()
        }
    }

    @Synchronized
    fun import(uri: Uri): ImportedApp {
        val resolver = context.contentResolver

        var rawName: String? = null
        var declaredSize = -1L
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) rawName = cursor.getString(nameIndex)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) declaredSize = cursor.getLong(sizeIndex)
            }
        }

        val fileName = sanitizeName(rawName ?: "arquivo")
        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (extension != "exe" && extension != "msi") {
            throw ImportException("Só é possível importar arquivos .exe ou .msi por enquanto.")
        }
        if (declaredSize > MAX_BYTES) {
            throw ImportException("Arquivo grande demais (limite de 2 GiB).")
        }

        libraryDir.mkdirs()
        if (declaredSize > 0 && libraryDir.usableSpace < declaredSize + MIN_FREE_MARGIN) {
            throw ImportException("Espaço insuficiente no aparelho para importar este arquivo.")
        }

        val id = UUID.randomUUID().toString()
        val appDir = File(libraryDir, id)
        if (!appDir.mkdirs()) {
            throw ImportException("Não foi possível criar a pasta do aplicativo.")
        }
        val target = File(appDir, fileName)

        val app: ImportedApp = try {
            val digest = MessageDigest.getInstance("SHA-256")
            val header = ByteArray(HEADER_BYTES)
            var headerLength = 0
            var total = 0L

            val input = resolver.openInputStream(uri)
                ?: throw ImportException("Não foi possível abrir o arquivo escolhido.")
            input.use { source ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        if (headerLength < header.size) {
                            val count = minOf(read, header.size - headerLength)
                            System.arraycopy(buffer, 0, header, headerLength, count)
                            headerLength += count
                        }
                        digest.update(buffer, 0, read)
                        out.write(buffer, 0, read)
                        total += read
                        if (total > MAX_BYTES) {
                            throw ImportException("Arquivo grande demais (limite de 2 GiB).")
                        }
                    }
                }
            }

            if (total == 0L) throw ImportException("O arquivo está vazio.")
            val kind = detectKind(extension, header, headerLength)
                ?: throw ImportException(
                    "O arquivo não parece ser um ${extension.uppercase(Locale.ROOT)} válido."
                )

            ImportedApp(
                id = id,
                displayName = fileName.substringBeforeLast('.', fileName),
                fileName = fileName,
                kind = kind,
                sizeBytes = total,
                sha256 = digest.digest().joinToString("") { "%02x".format(it) },
                source = uri.authority ?: "desconhecida",
                importedAtMillis = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            appDir.deleteRecursively()
            throw if (e is ImportException) e else ImportException("Falha ao importar: ${e.message}")
        }

        try {
            saveAll(list() + app)
        } catch (e: Exception) {
            appDir.deleteRecursively()
            throw ImportException("Falha ao registrar o aplicativo na biblioteca: ${e.message}")
        }
        return app
    }

    /** Apaga a pasta do aplicativo (arquivo importado e dados associados) e o registro. */
    @Synchronized
    fun remove(id: String): Boolean {
        if (!ID_PATTERN.matches(id)) return false
        val appDir = File(libraryDir, id)
        val deleted = !appDir.exists() || appDir.deleteRecursively()
        if (deleted) {
            saveAll(list().filter { it.id != id })
        }
        return deleted
    }

    private fun saveAll(apps: List<ImportedApp>) {
        val array = JSONArray()
        apps.forEach { array.put(toJson(it)) }
        val temp = File(context.filesDir, "library_index.json.tmp")
        temp.writeText(array.toString())
        if (!temp.renameTo(indexFile)) {
            indexFile.delete()
            if (!temp.renameTo(indexFile)) {
                throw IOException("não foi possível gravar o índice da biblioteca")
            }
        }
    }

    private fun toJson(app: ImportedApp): JSONObject = JSONObject()
        .put("id", app.id)
        .put("displayName", app.displayName)
        .put("fileName", app.fileName)
        .put("kind", app.kind)
        .put("sizeBytes", app.sizeBytes)
        .put("sha256", app.sha256)
        .put("source", app.source)
        .put("importedAtMillis", app.importedAtMillis)

    private fun fromJson(o: JSONObject): ImportedApp = ImportedApp(
        id = o.getString("id"),
        displayName = o.getString("displayName"),
        fileName = o.getString("fileName"),
        kind = o.getString("kind"),
        sizeBytes = o.getLong("sizeBytes"),
        sha256 = o.getString("sha256"),
        source = o.optString("source", "desconhecida"),
        importedAtMillis = o.getLong("importedAtMillis")
    )

    /** Mantém só o último trecho do nome, troca caracteres perigosos e limita o tamanho. */
    private fun sanitizeName(raw: String): String {
        val last = raw.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = last
            .replace(Regex("[^\\p{L}\\p{N}._ \\-()]"), "_")
            .trim()
            .trimStart('.')
        val limited = if (cleaned.length > 100) {
            val extension = cleaned.substringAfterLast('.', "")
            val base = cleaned.substringBeforeLast('.', cleaned)
            base.take(90) + if (extension.isNotEmpty() && extension.length <= 8) ".$extension" else ""
        } else {
            cleaned
        }
        return if (limited.isEmpty()) "arquivo" else limited
    }

    /** Confere o cabeçalho do arquivo com o tipo declarado pela extensão. */
    private fun detectKind(extension: String, h: ByteArray, length: Int): String? {
        if (extension == "msi") {
            val signature = intArrayOf(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)
            val matches = length >= signature.size &&
                signature.indices.all { (h[it].toInt() and 0xFF) == signature[it] }
            return if (matches) "Instalador MSI" else null
        }

        if (length < 64 || h[0] != 'M'.code.toByte() || h[1] != 'Z'.code.toByte()) return null

        val peOffset = (h[0x3C].toInt() and 0xFF) or
            ((h[0x3D].toInt() and 0xFF) shl 8) or
            ((h[0x3E].toInt() and 0xFF) shl 16) or
            ((h[0x3F].toInt() and 0xFF) shl 24)
        if (peOffset < 0 || peOffset + 6 > length) {
            return "Executável Windows (arquitetura não identificada)"
        }
        val isPe = h[peOffset] == 'P'.code.toByte() &&
            h[peOffset + 1] == 'E'.code.toByte() &&
            h[peOffset + 2].toInt() == 0 &&
            h[peOffset + 3].toInt() == 0
        if (!isPe) return "Executável antigo (DOS/16 bits)"

        val machine = (h[peOffset + 4].toInt() and 0xFF) or
            ((h[peOffset + 5].toInt() and 0xFF) shl 8)
        return when (machine) {
            0x8664 -> "Executável Windows x64"
            0x014C -> "Executável Windows x86 (32 bits)"
            0xAA64 -> "Executável Windows ARM64"
            else -> "Executável Windows (máquina 0x${machine.toString(16)})"
        }
    }

    private companion object {
        const val MAX_BYTES = 2L * 1024 * 1024 * 1024
        const val MIN_FREE_MARGIN = 256L * 1024 * 1024
        const val HEADER_BYTES = 8192
        val ID_PATTERN = Regex("[0-9a-fA-F-]{36}")
    }
}
