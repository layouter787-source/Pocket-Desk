package com.pocketdesk.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketdesk.app.ExecProbe
import com.pocketdesk.app.ImportException
import com.pocketdesk.app.RuntimeManager
import kotlin.concurrent.thread

/** Marco B0: importar o runtime do Wine (.zip do GitHub Actions) e executar `wine --version`. */
@Composable
fun RuntimeCard() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val manager = remember { RuntimeManager(context.applicationContext) }
    var installed by remember { mutableStateOf(manager.isInstalled()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<ExecProbe.Result>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            status = "Extraindo o runtime… (pode demorar alguns minutos)"
            results = null
            thread {
                status = try {
                    val count = manager.importZip(uri)
                    "Runtime importado: $count arquivos. Nada foi executado ainda."
                } catch (e: ImportException) {
                    e.message ?: "Falha ao importar o runtime."
                } catch (e: Exception) {
                    "Falha ao importar o runtime: ${e.message}"
                }
                installed = manager.isInstalled()
                busy = false
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = glassCardColors(),
        border = glassBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Runtime do Wine (marco B0, experimental)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Importe o arquivo .zip gerado pelo workflow “Build Wine para Android” " +
                    "(artefato wine-android-arm64) e teste se o Wine inicia neste aparelho. " +
                    "Ainda não abre programas do Windows.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (installed) "Estado: runtime instalado" else "Estado: nenhum runtime instalado",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            if (busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            status?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Importar runtime do Wine (.zip)")
            }

            Button(
                onClick = {
                    busy = true
                    status = "Executando wine --version…"
                    thread {
                        results = manager.runWineVersion()
                        status = null
                        busy = false
                    }
                },
                enabled = installed && !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Executar wine --version")
            }

            OutlinedButton(
                onClick = {
                    busy = true
                    thread {
                        val ok = manager.remove()
                        installed = manager.isInstalled()
                        results = null
                        status = if (ok) "Runtime removido." else "Não foi possível remover tudo."
                        busy = false
                    }
                },
                enabled = installed && !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Remover runtime")
            }

            val shown = results
            if (shown != null) {
                shown.forEach { r ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = (if (r.ok) "✓ " else "✗ ") + r.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        if (r.detail.isNotBlank()) {
                            Text(
                                text = r.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(ExecProbe.asText(shown))) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Copiar resultado do Wine")
                }
            }
        }
    }
}
