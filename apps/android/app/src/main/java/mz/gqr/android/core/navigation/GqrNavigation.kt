package mz.gqr.android.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import mz.gqr.android.R
import mz.gqr.android.core.designsystem.*
import mz.gqr.android.feature.home.HomeScreen
import mz.gqr.android.feature.editor.EditorScreen
import mz.gqr.android.feature.editor.EditorViewModel
import mz.gqr.android.feature.editor.TemplatesScreen
import mz.gqr.android.domain.model.QrType
import mz.gqr.android.core.preferences.*

private enum class Destination(val route: String, val label: String, val icon: Int) {
    HOME("home", "Início", R.drawable.ic_home),
    TEMPLATES("templates", "Modelos", R.drawable.ic_grid),
    CREATE("create", "Criar", R.drawable.ic_add),
    HISTORY("history", "Histórico", R.drawable.ic_history),
    PROFILE("profile", "Perfil", R.drawable.ic_person),
}

@Composable
fun GqrNavigation(dark: Boolean, onToggleTheme: () -> Unit, onSystemTheme: () -> Unit,
    prefs: AppPreferences, store: LocalPreferences) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val editor: EditorViewModel = viewModel()
    LaunchedEffect(prefs.automaticPreview, prefs.size) { editor.preferences(prefs.automaticPreview, prefs.size) }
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
                HomeScreen(dark, onToggleTheme, onCreate = { selected ->
                    editor.selectType(when (selected) { "Wi-Fi" -> QrType.WIFI; "Texto" -> QrType.TEXT; "Localização" -> QrType.LOCATION; else -> QrType.LINK })
                    open(Destination.CREATE)
                }, onModels = { open(Destination.TEMPLATES) }, onHistory = { open(Destination.HISTORY) },
                    recentCount = prefs.history.size)
            }
            composable(Destination.TEMPLATES.route) {
                TemplatesScreen { style ->
                    editor.updateStyle(style.copy(size = prefs.size))
                    open(Destination.CREATE)
                }
            }
            composable(Destination.CREATE.route) {
                EditorScreen(editor, onBack = { open(Destination.HOME) }, preferredFormat = prefs.format,
                    historyEnabled = prefs.historyEnabled, onAddHistory = { input, id, file, thumb -> store.add(input, id, file, thumb) })
            }
            composable(Destination.HISTORY.route) {
                HistoryScreen(prefs, store, onReuse = { entry ->
                    val start = android.os.SystemClock.elapsedRealtime()
                    editor.restore(entry.type, entry.content, entry.style, entry.id)
                    open(Destination.CREATE)
                    if (mz.gqr.android.BuildConfig.DEBUG) android.util.Log.d("GqrPerf",
                        "reuse_dispatch_ms=${android.os.SystemClock.elapsedRealtime() - start}")
                })
            }
            composable(Destination.PROFILE.route) {
                ProfileScreen(prefs, store)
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
                val animation = tween<Float>(220, easing = FastOutSlowInEasing)
                val scale by animateFloatAsState(if (selected) 1.10f else 1f, animation, label = "icon-scale")
                val tint by animateColorAsState(
                    if (selected || main) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(220, easing = FastOutSlowInEasing), label = "icon-tint"
                )
                val circle by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    tween(220, easing = FastOutSlowInEasing), label = "selection-circle"
                )
                val ring by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    tween(220, easing = FastOutSlowInEasing), label = "create-ring"
                )
                Column(
                    Modifier.weight(1f).heightIn(min = 84.dp)
                        .testTag("nav-${destination.route}")
                        .selectable(selected, onClick = { onSelect(destination) }, role = Role.Tab)
                        .padding(horizontal = 1.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        if (main) {
                            Box(Modifier.size(54.dp).scale(scale).border(1.5.dp, ring, CircleShape)
                                .padding(3.dp).background(BrandPurple, CircleShape), contentAlignment = Alignment.Center) {
                                GqrIcon(destination.icon, Modifier.size(30.dp), tint = BrandOnPurple)
                            }
                        } else {
                            Box(Modifier.size(50.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
                                GqrIcon(destination.icon, Modifier.size(25.dp).scale(scale), tint = tint)
                            }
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
