package com.rasto.app.main

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rasto.app.games.GamesScreen
import com.rasto.app.legal.LegalDoc
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.UpcomingNotice
import com.rasto.profile.EditProfileScreen
import com.rasto.profile.MyProfileScreen
import com.rasto.profile.PlayerProfileScreen
import com.rasto.profile.PrivacyScreen
import com.rasto.profile.ProfileRepository
import com.rasto.core.model.GameCatalog
import com.rasto.engine.Difficulty
import com.rasto.engine.Outcome
import com.rasto.engine.Side
import com.rasto.games.GamePlayScreen
import com.rasto.games.GameSetup
import com.rasto.games.PlayMode
import com.rasto.games.PlayerSlot
import kotlinx.coroutines.launch

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Ana Sayfa", Icons.Filled.Home),
    GAMES("games", "Oyunlar", Icons.Filled.SportsEsports),
    FRIENDS("friends", "Arkadaşlar", Icons.Filled.People),
    MESSAGES("messages", "Mesajlar", Icons.AutoMirrored.Filled.Chat),
    PROFILE("profile", "Profil", Icons.Filled.Person),
}

@Composable
fun MainScaffold(
    profiles: ProfileRepository,
    onlineAvailable: Boolean,
    onSignOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    onOpenLegal: (LegalDoc) -> Unit,
) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val me by profiles.me.collectAsState()
    val play: (String, PlayMode, Difficulty) -> Unit = { id, mode, diff -> nav.navigate("play/$id/${mode.name}/${diff.name}") }
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination
    val showBar = Tab.entries.any { tab -> current?.hierarchy?.any { it.route == tab.route } == true }

    fun goTab(tab: Tab) = nav.navigate(tab.route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = RastoColors.Background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = RastoColors.Surface, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        val selected = current?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { goTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RastoColors.TextPrimary,
                                selectedTextColor = RastoColors.TextPrimary,
                                indicatorColor = RastoColors.Primary.copy(alpha = 0.35f),
                                unselectedIconColor = RastoColors.TextSecondary,
                                unselectedTextColor = RastoColors.TextSecondary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            NavHost(
                navController = nav,
                startDestination = Tab.HOME.route,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
            ) {
                composable(Tab.HOME.route) {
                    HomeScreen(
                        repo = profiles,
                        onlineAvailable = onlineAvailable,
                        onOpenGames = { goTab(Tab.GAMES) },
                        onOpenProfile = { goTab(Tab.PROFILE) },
                        onPlay = play,
                    )
                }
                composable(Tab.GAMES.route) { GamesScreen(onlineAvailable = onlineAvailable, onPlay = play) }
                composable(
                    "play/{game}/{mode}/{diff}",
                    arguments = listOf(
                        navArgument("game") { type = NavType.StringType },
                        navArgument("mode") { type = NavType.StringType },
                        navArgument("diff") { type = NavType.StringType },
                    ),
                ) { e ->
                    val gameId = e.arguments?.getString("game").orEmpty()
                    val setup = GameSetup(
                        gameId = gameId,
                        mode = PlayMode.valueOf(e.arguments?.getString("mode") ?: "CPU"),
                        difficulty = Difficulty.valueOf(e.arguments?.getString("diff") ?: "MEDIUM"),
                        me = PlayerSlot(me?.username.orEmpty(), me?.avatarModel, color = RastoColors.Accent),
                    )
                    GamePlayScreen(
                        setup = setup,
                        onFinished = { r ->
                            if (r.mode == PlayMode.CPU) {
                                val result = when (val o = r.outcome) {
                                    is Outcome.Win -> if (o.side == Side.P1) "win" else "loss"
                                    else -> "draw"
                                }
                                val name = GameCatalog.byId(r.gameId)?.name ?: r.gameId
                                scope.launch { runCatching { profiles.recordOfflineResult(name, result) } }
                            }
                        },
                        onExit = { nav.popBackStack() },
                    )
                }
                composable(Tab.FRIENDS.route) {
                    CenteredNotice {
                        UpcomingNotice(
                            icon = Icons.Filled.People,
                            title = "Arkadaşlar",
                            body = "Arkadaşlık isteği, çevrimiçi arkadaş listesi ve oyuna davet; " +
                                "gerçek oyuncu eşleştirmesi çalıştıktan sonra eklenecek.",
                            stage = "Aşama 5",
                        )
                    }
                }
                composable(Tab.MESSAGES.route) {
                    CenteredNotice {
                        UpcomingNotice(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = "Mesajlar",
                            body = "Oyun içi sohbet Aşama 4'te, arkadaşlarla özel mesajlaşma Aşama 5'te gelecek.",
                            stage = "Aşama 4–5",
                        )
                    }
                }
                composable(Tab.PROFILE.route) {
                    MyProfileScreen(
                        repo = profiles,
                        onEdit = { nav.navigate("profile/edit") },
                        onPrivacy = { nav.navigate("profile/privacy") },
                        onSignOut = onSignOut,
                        onAccountDeleted = onAccountDeleted,
                        onOpenTerms = { onOpenLegal(LegalDoc.TERMS) },
                        onOpenPrivacyPolicy = { onOpenLegal(LegalDoc.PRIVACY) },
                    )
                }
                composable("profile/edit") { EditProfileScreen(profiles, onBack = { nav.popBackStack() }) }
                composable("profile/privacy") { PrivacyScreen(profiles, onBack = { nav.popBackStack() }) }
                composable(
                    "player/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { e ->
                    PlayerProfileScreen(
                        profiles,
                        userId = e.arguments?.getString("id").orEmpty(),
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredNotice(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { content() }
}
