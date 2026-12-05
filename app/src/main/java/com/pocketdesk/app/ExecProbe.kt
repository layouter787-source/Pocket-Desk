package com.pocketdesk.app

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Teste de execução da Fase 0: tenta rodar, como processo separado e sem root,
 * o programa nativo empacotado no APK (libpdprobe.so, compilado a partir de app/native/probe.c).
 *
 * Também testa, de propósito, o caminho que o Wine e o Box64 precisariam (executar arquivos
 * da pasta de dados do app e usar o carregador glibc). No Android 10+ parte disso costuma ser
 * bloqueada; falhar aqui é uma informação, não um defeito do teste.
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

        results += runProcess(
            "Execução como processo separado",
            listOf(probe.absolutePath)
        )

        // Quais chamadas de sistema o filtro de segurança do Android permite (processos filhos).
        results += runProcess(
            "Levantamento de chamadas de sistema (filtro seccomp do Android)",
            listOf(probe.absolutePath, "syscalls"),
            timeoutSeconds = 60
        )

        // Caminho que um runtime baixado depois da instalação precisaria usar.
        val copy = File(context.filesDir, "pdprobe_copy")
        try {
            probe.copyTo(copy, overwrite = true)
            copy.setExecutable(true, true)
            results += runProcess(
                "Execução a partir da pasta de dados do app (pode falhar no Android 10+)",
                listOf(copy.absolutePath)
            )
            results += runProcess(
                "Execução da mesma cópia via linker64 (pode falhar no Android 10+)",
                listOf("/system/bin/linker64", copy.absolutePath)
            )
        } catch (e: Exception) {
            results += Result("Cópia para a pasta de dados do app", false, e.toString())
        } finally {
            copy.delete()
        }

        // Caminho glibc (Box64 e Wine)
        results += GlibcProbe.run(context)

        return results
    }

    internal fun runProcess(
        title: String,
        command: List<String>,
        env: Map<String, String> = emptyMap(),
        timeoutSeconds: Long = 10
    ): Result {
        return try {
            val builder = ProcessBuilder(command).redirectErrorStream(true)
            builder.environment().putAll(env)
            val process = builder.start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                Result(title, false, "Tempo esgotado ($timeoutSeconds s).")
            } else {
                val code = process.exitValue()
                Result(title, code == 0, "$output\n${describeExit(code)}".trim())
            }
        } catch (e: Exception) {
            Result(title, false, e.toString())
        }
    }

    /** Códigos acima de 128 costumam indicar que o processo foi encerrado por um sinal. */
    private fun describeExit(code: Int): String {
        if (code <= 128) return "código de saída: $code"
        val signal = code - 128
        val name = when (signal) {
            4 -> "SIGILL (instrução ilegal)"
            6 -> "SIGABRT (abortado)"
            9 -> "SIGKILL (encerrado à força)"
            11 -> "SIGSEGV (acesso inválido à memória)"
            31 -> "SIGSYS (chamada de sistema bloqueada, provavelmente pelo filtro seccomp do Android)"
            else -> "sinal $signal"
        }
        return "código de saída: $code (provável encerramento por $name)"
    }

    fun asText(results: List<Result>): String =
        results.joinToString("\n\n") { r ->
            val mark = if (r.ok) "OK" else "FALHOU"
            if (r.detail.isBlank()) "[$mark] ${r.title}" else "[$mark] ${r.title}\n${r.detail}"
        }
}
