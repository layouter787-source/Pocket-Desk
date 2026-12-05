package com.pocketdesk.app

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Teste de execução da Fase 0: tenta rodar, como processo separado e sem root,
 * o programa nativo empacotado no APK (libpdprobe.so, compilado a partir de app/native/probe.c).
 */
object ExecProbe {

    data class Result(val title: String, val ok: Boolean, val detail: String)

    fun run(context: Context): List<Result> {
        val results = mutableListOf<Result>()
        val probe = File(context.applicationInfo.nativeLibraryDir, "libpdprobe.so")

        results += Result(
            title = "Programa de teste existe em disco",
            ok = probe.exists(),
            detail = probe.absolutePath
        )
        if (!probe.exists()) {
            results += Result(
                title = "Teste não executado",
                ok = false,
                detail = "O programa de teste não foi incluído neste APK (NDK indisponível no build?)."
            )
            return results
        }

        results += Result(
            title = "Marcado como executável",
            ok = probe.canExecute(),
            detail = ""
        )

        val title = "Execução como processo separado"
        try {
            val process = ProcessBuilder(probe.absolutePath)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val finished = process.waitFor(10, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                results += Result(title, false, "Tempo esgotado (10 s).")
            } else {
                val code = process.exitValue()
                results += Result(title, code == 0, "$output\ncódigo de saída: $code")
            }
        } catch (e: Exception) {
            results += Result(title, false, e.toString())
        }
        return results
    }

    fun asText(results: List<Result>): String =
        results.joinToString("\n\n") { r ->
            val mark = if (r.ok) "OK" else "FALHOU"
            if (r.detail.isBlank()) "[$mark] ${r.title}" else "[$mark] ${r.title}\n${r.detail}"
        }
}
