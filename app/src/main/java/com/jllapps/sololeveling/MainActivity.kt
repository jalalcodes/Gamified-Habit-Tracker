package com.jllapps.sololeveling

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class NavTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    QUESTS("Quests", Icons.Default.Assignment),
    SKILLS("Skills", Icons.Default.AutoAwesome),
    STATS("Stats", Icons.Default.BarChart),
    PROFILE("Profile", Icons.Default.Person)
}

class MainActivity : ComponentActivity() {
    private val viewModel: SystemViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SystemSoundPlayer.init(this)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            var selectedTab by remember { mutableStateOf(NavTab.DASHBOARD) }
            var usePurpleAccent by remember { mutableStateOf(true) }
            val activeAccent = if (usePurpleAccent) AccentPurple else AccentManaBlue

            val darkScheme = darkColorScheme(
                primary = activeAccent,
                secondary = AccentManaBlue,
                background = BgVoid,
                surface = SurfaceNavy,
                onPrimary = Color.White,
                onBackground = TextPrimary,
                onSurface = TextPrimary
            )

            MaterialTheme(colorScheme = darkScheme) {
                Scaffold(
                    containerColor = BgVoid,
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "THE SYSTEM",
                                    color = activeAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    letterSpacing = 2.sp
                                )
                                Text(
                                    "LV.${state.playerLevelInfo.level} • ${state.personalRankInfo.title.uppercase()}",
                                    color = AccentManaBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            AnimatedVisibility(visible = state.systemAlert != null) {
                                state.systemAlert?.let { alertMsg ->
                                    Surface(
                                        color = SurfaceElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, AccentManaBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                alertMsg,
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    SystemSoundPlayer.playTap()
                                                    viewModel.dismissAlert()
                                                },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar(containerColor = SurfaceNavy) {
                            NavTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab,
                                    onClick = {
                                        if (selectedTab != tab) {
                                            SystemSoundPlayer.playTap()
                                            selectedTab = tab
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, fontSize = 10.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = activeAccent,
                                        selectedTextColor = activeAccent,
                                        indicatorColor = activeAccent.copy(alpha = 0.2f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            NavTab.DASHBOARD -> DashboardScreen(
                                state = state,
                                accent = activeAccent,
                                onToggleMissionTimer = viewModel::toggleMissionTimer,
                                onCompleteMission = viewModel::completeMission,
                                onNavigateToQuests = { selectedTab = NavTab.QUESTS }
                            )
                            NavTab.QUESTS -> QuestsScreen(
                                state = state,
                                accent = activeAccent,
                                onAddQuest = viewModel::addQuest,
                                onUpdateQuest = viewModel::updateQuest,
                                onDeleteQuest = viewModel::deleteQuest,
                                onToggleQuestTimer = viewModel::toggleQuestTimer,
                                onAddMission = viewModel::addMission,
                                onToggleMissionTimer = viewModel::toggleMissionTimer,
                                onCompleteMission = viewModel::completeMission,
                                onDeleteMission = viewModel::deleteMission,
                                onQuickCreateSkill = viewModel::addSkill
                            )
                            NavTab.SKILLS -> SkillsScreen(
                                state = state,
                                accent = activeAccent,
                                onAddSkill = viewModel::addSkill,
                                onUpdateSkill = viewModel::updateSkill,
                                onDeleteSkill = viewModel::deleteSkill
                            )
                            NavTab.STATS -> StatsScreen(
                                state = state,
                                accent = activeAccent
                            )
                            NavTab.PROFILE -> ProfileScreen(
                                state = state,
                                usePurpleAccent = usePurpleAccent,
                                onToggleAccent = { usePurpleAccent = it },
                                onUpdateJob = viewModel::updateJobTitle,
                                onUpdateName = viewModel::updatePlayerName
                            )
                        }
                    }
                }
            }
        }
    }
}