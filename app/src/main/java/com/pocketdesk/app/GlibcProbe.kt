package com.pocketdesk.app

import android.content.Context
import java.io.File

/**
 * Teste do caminho glibc (necessário ao Box64 e ao Wine):
 * 1. o carregador glibc, empacotado no APK, executa?
 * 2. esse carregador consegue executar uma libc.so.6 copiada para a pasta de dados do app?
 *    Isso testa, na prática, se um programa glibc baixado depois da instalação pode rodar.
 * 3. o mesmo teste com o registro "rseq" da glibc desativado. Hipótese (a verificar): o filtro de
 *    chamadas de sistema do Android bloqueia essa chamada, e a glibc moderna a usa na inicialização.
 */
object GlibcProbe {

    fun run(context: Context): List<ExecProbe.Result> {
        val results = mutableListOf<ExecProbe.Result>()
        val loader = File(context.applicationInfo.nativeLibraryDir, "libglibcld.so")

        results += ExecProbe.Result(
            title = "Carregador glibc existe no APK",
            ok = loader.exists(),
            detail = loader.absolutePath
        )
        if (!loader.exists()) {
            results += ExecProbe.Result(
                title = "Teste glibc não executado",
                ok = false,
                detail = "O carregador glibc não foi incluído neste APK (apt/dpkg indisponível no build?)."
            )
            return results
        }

        val version = try {
            context.assets.open("glibc/glibc_version.txt").bufferedReader().use { it.readText().trim() }
        } catch (e: Exception) {
            "desconhecida"
        }
        results += ExecProbe.Result("Pacote glibc embutido", true, version)

        results += ExecProbe.runProcess(
            "Carregador glibc executa a partir do APK (--version)",
            listOf(loader.absolutePath, "--version")
        )

        val dir = File(context.filesDir, "glibc_test")
        try {
            dir.mkdirs()
            val libc = File(dir, "libc.so.6")
            context.assets.open("glibc/libc.so.6").use { input ->
                libc.outputStream().use { output -> input.copyTo(output) }
            }
            val command = listOf(loader.absolutePath, "--library-path", dir.absolutePath, libc.absolutePath)

            results += ExecProbe.runProcess(
                "Carregador glibc executa a libc.so.6 copiada para a pasta de dados",
                command
            )
            results += ExecProbe.runProcess(
                "O mesmo com rseq desativado (GLIBC_TUNABLES=glibc.pthread.rseq=0)",
                command,
                mapOf("GLIBC_TUNABLES" to "glibc.pthread.rseq=0")
            )
        } catch (e: Exception) {
            results += ExecProbe.Result("Preparar libc.so.6 na pasta de dados", false, e.toString())
        } finally {
            dir.deleteRecursively()
        }

        return results
    }
}
