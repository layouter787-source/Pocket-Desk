package com.pocketdesk.app

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.StatFs
import java.util.Locale

/** Relatório de diagnóstico do aparelho (Fase 0). Apenas leitura; não envia nada para fora. */
object DeviceReport {

    fun collect(context: Context): List<Pair<String, String>> {
        val items = mutableListOf<Pair<String, String>>()

        items += "Modelo" to "${Build.MANUFACTURER} ${Build.MODEL}"
        items += "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        items += "ABIs suportadas" to Build.SUPPORTED_ABIS.joinToString(", ")
        items += "Processo de 64 bits" to Process.is64Bit().toString()
        items += "os.arch" to (System.getProperty("os.arch") ?: "desconhecido")
        items += "Hardware / placa" to "${Build.HARDWARE} / ${Build.BOARD}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            items += "SoC" to "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}"
        }
        items += "Núcleos de CPU" to Runtime.getRuntime().availableProcessors().toString()

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        items += "RAM total" to formatBytes(mem.totalMem)
        items += "RAM disponível agora" to formatBytes(mem.availMem)
        items += "Memória baixa" to mem.lowMemory.toString()
        items += "Dispositivo Android Go" to am.isLowRamDevice.toString()

        val stat = StatFs(context.filesDir.path)
        items += "Armazenamento livre (dados do app)" to formatBytes(stat.availableBytes)

        val pm = context.packageManager
        val vulkanVersion = pm.systemAvailableFeatures
            .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
            ?.version
        items += "Vulkan (versão codificada)" to (vulkanVersion?.toString() ?: "não declarado")
        val vulkanLevel = pm.systemAvailableFeatures
            .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL }
            ?.version
        items += "Vulkan (nível)" to (vulkanLevel?.toString() ?: "não declarado")
        items += "OpenGL ES (versão codificada)" to am.deviceConfigurationInfo.reqGlEsVersion.toString()

        items += "Diretório de libs nativas" to context.applicationInfo.nativeLibraryDir

        return items
    }

    fun asText(items: List<Pair<String, String>>): String =
        items.joinToString("\n") { (k, v) -> "$k: $v" }

    private fun formatBytes(bytes: Long): String {
        val gib = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gib >= 1.0) {
            String.format(Locale.US, "%.2f GiB", gib)
        } else {
            String.format(Locale.US, "%.0f MiB", bytes / (1024.0 * 1024.0))
        }
    }
}
