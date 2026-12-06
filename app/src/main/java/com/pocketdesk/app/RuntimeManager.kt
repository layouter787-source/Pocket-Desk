package com.pocketdesk.app

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Runtime do Wine (marco B0): importa o .zip gerado pelo workflow "Build Wine para Android",
 * extrai com proteção contra caminhos perigosos e executa `wine --version` para teste.
 *
 * Nada aqui executa programas do usuário.
 */
class RuntimeManager(private val context: Context) {

    private val baseDir = File(context.filesDir, "runtime")
    private val wineDir = File(baseDir, "wine")

    fun isInstalled(): Boolean = File(wineDir, "bin/wine").exists()

    fun buildInfo(): String? =
        File(wineDir, "BUILD-INFO.txt").takeIf { it.exists() }?.readText()?.trim()

    /** Extrai o zip para uma pasta temporária e só então troca o runtime antigo pelo novo. */
    @Synchronized
    fun importZip(uri: Uri): Int {
        baseDir.mkdirs()
        val temp = File(baseDir, "wine_tmp")
        temp.deleteRecursively()
        temp.mkdirs()
        val tempPrefix = temp.canonicalPath + File.separator
        var files = 0
        var total = 0L

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw ImportException("Não foi possível abrir o arquivo escolhido.")
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val target = File(temp, entry.name)
                    if (!target.canonicalPath.startsWith(tempPrefix)) {
                        throw ImportException("Entrada insegura no zip: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        target.mkdirs()
                        continue
                    }
                    files++
                    if (files > MAX_FILES) {
                        throw ImportException("Arquivos demais no zip (limite de $MAX_FILES).")
                    }
                    target.parentFile?.mkdirs()
                    target.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = zip.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_BYTES) {
                                throw ImportException("Zip grande demais depois de extraído (limite de 3 GiB).")
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                }
            }

            // Aceita o runtime na raiz do zip ou dentro de uma única pasta.
            val root = when {
                File(temp, "bin/wine").exists() -> temp
                else -> temp.listFiles()
                    ?.singleOrNull { it.isDirectory && File(it, "bin/wine").exists() }
            } ?: throw ImportException(
                "O zip não parece ser um runtime do Wine do PocketDesk (não achei bin/wine)."
            )

            wineDir.deleteRecursively()
            if (!root.renameTo(wineDir)) {
                throw ImportException("Não foi possível instalar o runtime.")
            }
            temp.deleteRecursively()
            return files
        } catch (e: Exception) {
            temp.deleteRecursively()
            throw if (e is ImportException) e else ImportException("Falha ao importar o runtime: ${e.message}")
        }
    }

    fun remove(): Boolean {
        val prefix = File(context.filesDir, "wineprefix")
        val a = !baseDir.exists() || baseDir.deleteRecursively()
        val b = !prefix.exists() || prefix.deleteRecursively()
        return a && b
    }

    /** Marco B0: `wine --version`, executado pelo linker64 (execução direta da pasta de dados é bloqueada). */
    fun runWineVersion(): List<ExecProbe.Result> {
        val results = mutableListOf<ExecProbe.Result>()
        val wine = File(wineDir, "bin/wine")
        results += ExecProbe.Result("Runtime do Wine instalado", wine.exists(), wine.absolutePath)
        if (!wine.exists()) return results

        buildInfo()?.let { results += ExecProbe.Result("Informações do build", true, it) }

        val prefix = File(context.filesDir, "wineprefix")
        prefix.mkdirs()
        val env = mapOf(
            "WINEPREFIX" to prefix.absolutePath,
            "WINELOADER" to wine.absolutePath,
            "LD_LIBRARY_PATH" to File(wineDir, "lib").absolutePath,
            "HOME" to context.filesDir.absolutePath,
            "TMPDIR" to context.cacheDir.absolutePath
        )
        results += ExecProbe.runProcess(
            "wine --version (via linker64)",
            listOf("/system/bin/linker64", wine.absolutePath, "--version"),
            env,
            30
        )
        return results
    }

    private companion object {
        const val MAX_FILES = 50_000
        const val MAX_BYTES = 3L * 1024 * 1024 * 1024
    }
}
