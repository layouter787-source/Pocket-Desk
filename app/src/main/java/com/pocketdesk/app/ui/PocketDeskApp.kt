package com.pocketdesk.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pocketdesk.app.DeviceReport
import com.pocketdesk.app.R

// Medidas (grade de 4/8 dp)
private val CardShape = RoundedCornerShape(16.dp)
private val ControlShape = RoundedCornerShape(12.dp)
private val TileShape = RoundedCornerShape(20.dp)
private val BadgeShape = RoundedCornerShape(8.dp)

private enum class MainTab(val label: String, @DrawableRes val iconRes: Int) {
    Library("Biblioteca", R.drawable.ic_grid_view),
    Environments("Ambientes", R.drawable.ic_layers),
    Diagnostic("Diagnóstico", R.drawable.ic_memory),
    Settings("Ajustes", R.drawable.ic_settings)
}

@Composable
fun PocketDeskApp(report: List<Pair<String, String>>) {
    var current by remember { mutableStateOf(MainTab.Library) }

    GlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = glassColor(),
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == current,
                            onClick = { current = tab },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (current) {
                    MainTab.Library -> LibraryScreen()
                    MainTab.Environments -> EnvironmentsScreen()
                    MainTab.Diagnostic -> DiagnosticScreen(report)
                    MainTab.Settings -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun ScreenColumn(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}

@Composable
private fun ExperimentalBadge(text: String = "Experimental") {
    Surface(
        shape = BadgeShape,
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

@Composable
private fun EmptyStateCard(
    @DrawableRes iconRes: Int,
    title: String,
    message: String,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = glassCardColors(),
        border = glassBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, TileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            content()
        }
    }
}

@Composable
private fun LibraryScreen() {
    var query by remember { mutableStateOf("") }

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

        EmptyStateCard(
            iconRes = R.drawable.ic_computer,
            title = "Nenhuma aplicação ainda",
            message = "A importação de EXE/MSI só será liberada depois que o motor de " +
                "compatibilidade for validado no seu aparelho (Fase 0)."
        ) {
            ExperimentalBadge("Em desenvolvimento")
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = ControlShape
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importar (em breve)")
            }
        }
    }
}

@Composable
private fun EnvironmentsScreen() {
    ScreenColumn(title = "Ambientes", subtitle = "Espaços isolados por aplicação") {
        EmptyStateCard(
            iconRes = R.drawable.ic_layers,
            title = "Nenhum ambiente",
            message = "Os ambientes isolados serão criados quando o primeiro backend " +
                "de compatibilidade estiver funcionando."
        ) {
            ExperimentalBadge("Em desenvolvimento")
        }
    }
}

@Composable
private fun DiagnosticScreen(report: List<Pair<String, String>>) {
    val clipboard = LocalClipboardManager.current

    ScreenColumn(
        title = "Diagnóstico",
        subtitle = "Dados reais lidos do seu aparelho"
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            colors = glassCardColors(),
            border = glassBorder()
        ) {
            Column {
                report.forEachIndexed { index, (label, value) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (index < report.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }

        Button(
            onClick = { clipboard.setText(AnnotatedString(DeviceReport.asText(report))) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = ControlShape
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_content_copy),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Copiar relatório")
        }

        ExecProbeCard()
    }
}

@Composable
private fun SettingsScreen() {
    ScreenColumn(title = "Ajustes", subtitle = "Sobre este app") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            colors = glassCardColors(),
            border = glassBorder()
        ) {
            Column {
                SettingsRow(
                    iconRes = R.drawable.ic_info,
                    title = "Versão",
                    subtitle = "0.0.2-fase0 (diagnóstico)"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                SettingsRow(
                    iconRes = R.drawable.ic_shield,
                    title = "Privacidade",
                    subtitle = "O diagnóstico só lê dados locais e não envia nada para fora."
                )
            }
        }
    }
}

@Composable
private fun SettingsRow(@DrawableRes iconRes: Int, title: String, subtitle: String) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
