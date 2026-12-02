package mz.gqr.android.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.*
import mz.gqr.android.feature.home.HomeScreen

private enum class Destination(val route: String, val label: String, val icon: Int) {
    HOME("home", "Início", R.drawable.ic_home),
    TEMPLATES("templates", "Modelos", R.drawable.ic_grid),
    CREATE("create", "Criar", R.drawable.ic_add),
    HISTORY("history", "Histórico", R.drawable.ic_history),
    PROFILE("profile", "Perfil", R.drawable.ic_person),
}

@Composable
fun GqrNavigation(dark: Boolean, onToggleTheme: () -> Unit, onSystemTheme: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    var type by rememberSaveable { mutableStateOf("Link") }
    var link by rememberSaveable { mutableStateOf("") }
    var network by rememberSaveable { mutableStateOf("") }
    fun open(destination: Destination) {
        if (entry?.destination?.route == destination.route) return
        nav.navigate(destination.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { GqrBottomBar(entry?.destination?.route ?: Destination.HOME.route, ::open) },
    ) { padding ->
        NavHost(nav, startDestination = Destination.HOME.route,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            composable(Destination.HOME.route) {
                HomeScreen(dark, onToggleTheme) { selected ->
                    type = selected
                    open(Destination.CREATE)
                }
            }
            composable(Destination.TEMPLATES.route) {
                DestinationPage("Modelos", "Os modelos ainda não estão disponíveis nesta versão.")
            }
            composable(Destination.CREATE.route) {
                DestinationPage("Criar código QR", "Prepara o conteúdo do teu QR. A geração e a personalização ainda não estão disponíveis nesta versão.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Link", "Wi-Fi").forEach { option ->
                            FilterChip(selected = type == option, onClick = { type = option }, label = { Text(option) })
                        }
                    }
                    if (type == "Link") {
                        OutlinedTextField(value = link, onValueChange = { link = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Endereço do site") },
                            singleLine = true)
                    } else {
                        OutlinedTextField(value = network, onValueChange = { network = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Nome da rede Wi-Fi") },
                            singleLine = true)
                    }
                    Text("Rascunho local nesta sessão.", style = MaterialTheme.typography.bodySmall)
                }
            }
            composable(Destination.HISTORY.route) {
                DestinationPage("Histórico", "O histórico de códigos QR ainda não está implementado.")
            }
            composable(Destination.PROFILE.route) {
                DestinationPage("Perfil", "Preferências locais. Ainda não existem contas ou autenticação nesta aplicação.") {
                    Text("Aparência", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onToggleTheme) { Text(if (dark) "Activar tema claro" else "Activar tema escuro") }
                    OutlinedButton(onClick = onSystemTheme) { Text("Seguir tema do sistema") }
                }
            }
        }
    }
}

@Composable
private fun GqrBottomBar(selectedRoute: String, onSelect: (Destination) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 4.dp, vertical = 6.dp).selectableGroup(),
            verticalAlignment = Alignment.Top
        ) {
            Destination.entries.forEach { destination ->
                val selected = destination.route == selectedRoute
                val main = destination == Destination.CREATE
                val tint = if (selected || main) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).heightIn(min = 72.dp)
                        .selectable(selected, onClick = { onSelect(destination) }, role = Role.Tab)
                        .padding(horizontal = 1.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.height(50.dp), contentAlignment = Alignment.Center) {
                        if (main) {
                            Box(Modifier.size(50.dp).background(BrandPurple, CircleShape), contentAlignment = Alignment.Center) {
                                GqrIcon(destination.icon, Modifier.size(32.dp), tint = BrandOnPurple)
                            }
                        } else {
                            GqrIcon(if (selected && destination == Destination.HOME) R.drawable.ic_home_filled else destination.icon,
                                Modifier.size(25.dp), tint = tint)
                        }
                    }
                    Text(destination.label, color = tint, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun DestinationPage(title: String, message: String, content: @Composable ColumnScope.() -> Unit = {}) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
