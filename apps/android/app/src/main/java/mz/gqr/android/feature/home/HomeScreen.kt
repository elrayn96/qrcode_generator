package mz.gqr.android.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.*

@Composable
fun HomeScreen(dark: Boolean, onToggleTheme: () -> Unit, onCreate: (String) -> Unit,
    onModels: () -> Unit = {}, onHistory: () -> Unit = {}, recentCount: Int = 0) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GqrQrIllustration(Modifier.size(48.dp), brandMark = true)
            Column(Modifier.weight(1f)) {
                Text("Gen QR", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Cria. Personaliza. Partilha.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleTheme,
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                GqrIcon(if (dark) R.drawable.ic_sun else R.drawable.ic_moon, Modifier.size(24.dp),
                    description = if (dark) "Activar tema claro" else "Activar tema escuro",
                    tint = MaterialTheme.colorScheme.primary)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(20.dp)) {
                if (maxWidth >= 260.dp && LocalDensity.current.fontScale <= 1.3f) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroText(Modifier.weight(1f)) { onCreate("Link") }
                        GqrQrIllustration(Modifier.size(84.dp))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GqrQrIllustration(Modifier.size(84.dp).align(Alignment.End))
                        HeroText(Modifier.fillMaxWidth()) { onCreate("Link") }
                    }
                }
            }
        }
        Text("Começa por aqui", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard("Link", "Sites e páginas", R.drawable.ic_link, Modifier.weight(1f)) { onCreate("Link") }
            QuickCard("Wi-Fi", "Partilha a rede", R.drawable.ic_wifi, Modifier.weight(1f)) { onCreate("Wi-Fi") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard("Texto", "Notas e mensagens", R.drawable.ic_text, Modifier.weight(1f)) { onCreate("Texto") }
            QuickCard("Localização", "Um ponto no mapa", R.drawable.ic_location, Modifier.weight(1f)) { onCreate("Localização") }
        }
        Text("Explora e reutiliza", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCard("Explorar modelos", "Estilos para começar", R.drawable.ic_grid, Modifier.weight(1f), onModels)
            QuickCard("QR guardados", if (recentCount > 0) "$recentCount registos locais" else "O teu histórico",
                R.drawable.ic_history, Modifier.weight(1f), onHistory)
        }
        Text("Dica: mantém margem e contraste suficientes, e confirma a leitura antes de imprimir.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HeroText(modifier: Modifier, onClick: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cria o teu código QR", style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text("Personaliza. Gera. Partilha.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        GqrPrimaryButton("Criar código QR", onClick)
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String, icon: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GqrIcon(icon, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
