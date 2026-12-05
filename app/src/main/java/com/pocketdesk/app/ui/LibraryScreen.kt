package com.pocketdesk.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketdesk.app.AppLibrary
import com.pocketdesk.app.ImportException
import com.pocketdesk.app.ImportedApp
import com.pocketdesk.app.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

@Composable
fun LibraryScreen() {
    val context = LocalContext.current
    val library = remember { AppLibrary(context.applicationContext) }
    var apps by remember { mutableStateOf(library.list()) }
    var query by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var toRemove by remember { mutableStateOf<ImportedApp?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !importing) {
            importing = true
            notice = null
            thread {
                val message = try {
                    val app = library.import(uri)
                    "“${app.displayName}” foi importado. Nada foi executado."
                } catch (e: ImportException) {
                    e.message ?: "Falha ao importar."
                } catch (e: Exception) {
                    "Falha ao importar: ${e.message}"
                }
                apps = library.list()
                notice = message
                importing = false
            }
        }
    }

    val shown = apps.filter { query.isBlank() || it.displayName.contains(query, ignoreCase = true) }

    ScreenColumn(title = "Biblioteca", subtitle = "Suas aplicações de desktop") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Pesquisar aplicações") },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Limpar pesquisa"
                        )
                    }
                }
            },
            singleLine = true,
            shape = ControlShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = glassColor(),
                unfocusedContainerColor = glassColor(),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !importing,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = ControlShape
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (importing) "Importando…" else "Importar EXE ou MSI")
        }

        if (importing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        notice?.let { text ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                colors = glassCardColors(),
                border = glassBorder()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = text,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    IconButton(onClick = { notice = null }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Dispensar aviso"
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            colors = glassCardColors(),
            border = glassBorder()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shield),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Programas do Windows podem conter vírus. Importe só arquivos de fontes " +
                        "em que você confia. O arquivo é copiado para o espaço privado do app e " +
                        "nada é executado automaticamente. O isolamento reduz riscos, mas não " +
                        "garante segurança absoluta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (apps.isEmpty()) {
            EmptyStateCard(
                iconRes = R.drawable.ic_computer,
                title = "Nenhuma aplicação ainda",
                message = "Toque em Importar e escolha um .exe ou .msi que você baixou. " +
                    "A execução ainda está em desenvolvimento: o motor de compatibilidade " +
                    "precisa ser validado no seu aparelho antes."
            ) {
                ExperimentalBadge("Execução em desenvolvimento")
            }
        } else if (shown.isEmpty()) {
            Text(
                text = "Nenhum resultado para a pesquisa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            shown.forEach { app ->
                AppCard(app = app, onUninstall = { toRemove = app })
            }
        }
    }

    toRemove?.let { app ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Desinstalar “${app.displayName}”?") },
            text = {
                Text(
                    "O arquivo importado e todos os dados dele no app serão apagados. " +
                        "Essa ação não pode ser desfeita. O arquivo original que você baixou " +
                        "não é apagado."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        toRemove = null
                        thread {
                            val ok = library.remove(app.id)
                            apps = library.list()
                            notice = if (ok) {
                                "“${app.displayName}” foi desinstalado."
                            } else {
                                "Não foi possível apagar todos os arquivos de “${app.displayName}”."
                            }
                        }
                    }
                ) {
                    Text("Desinstalar")
                }
            },
            dismissButton = {
                TextButton(onClick = { toRemove = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun AppCard(app: ImportedApp, onUninstall: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = glassCardColors(),
        border = glassBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, TileShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_computer),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = app.kind,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${formatSize(app.sizeBytes)} · importado em ${formatDate(app.importedAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Origem: ${formatSource(app.source)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "SHA-256: ${app.sha256}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Botões empilhados: lado a lado o texto não cabia em telas estreitas.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = ControlShape
                ) {
                    Text("Executar (em breve)")
                }
                OutlinedButton(
                    onClick = onUninstall,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = ControlShape
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Desinstalar")
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    val gib = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gib >= 1.0) {
        String.format(Locale.US, "%.2f GiB", gib)
    } else {
        String.format(Locale.US, "%.1f MiB", bytes / (1024.0 * 1024.0))
    }
}

private fun formatDate(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))

/** Traduz os nomes técnicos mais comuns do seletor de arquivos; o resto aparece como veio. */
private fun formatSource(authority: String): String = when (authority) {
    "com.android.providers.downloads.documents" -> "Downloads"
    "com.android.externalstorage.documents" -> "Armazenamento do aparelho"
    else -> authority
}
