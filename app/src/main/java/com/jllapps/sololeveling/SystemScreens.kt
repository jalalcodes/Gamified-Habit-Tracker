package com.jllapps.sololeveling

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// --- Crimson Monarch System Palette ---
val BgVoid = Color(0xFF060608)
val SurfaceNavy = Color(0xFF110D10)
val SurfaceElevated = Color(0xFF1A1318)
val AccentCrimson = Color(0xFFEF4444)
val AccentCrimsonDark = Color(0xFF991B1B)
val AccentViolet = Color(0xFFA855F7)
val AccentPurple = Color(0xFFA855F7)
val AccentManaBlue = Color(0xFFDC2626)
val AccentHpRed = Color(0xFFEF4444)
val AccentMpCoreStart = Color(0xFF991B1B)
val AccentMpCoreEnd = Color(0xFFEF4444)
val AccentEmerald = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFFA1A1AA)

fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatHours(hours: Double): String {
    return String.format(Locale.US, "%.2f hrs", hours)
}

fun formatRemainingDeadline(deadlineMs: Long, nowMs: Long): String {
    val diff = deadlineMs - nowMs
    if (diff <= 0L) return "OVERDUE"
    val days = diff / 86_400_000L
    val hours = (diff % 86_400_000L) / 3_600_000L
    val mins = (diff % 3_600_000L) / 60_000L
    return if (days > 0) "${days}d ${hours}h left" else "${hours}h ${mins}m left"
}

@Composable
fun SystemCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AccentCrimson.copy(alpha = 0.45f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceNavy,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun SystemProgressBar(
    progress: Float,
    startColor: Color = AccentCrimsonDark,
    endColor: Color = AccentCrimson,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(shape)
            .background(Color(0xFF1C161A))
            .then(
                if (borderColor != null) Modifier.border(1.5.dp, borderColor, shape)
                else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(listOf(startColor, endColor))
                )
        )
    }
}

// ==========================================
// 1. DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(
    state: SystemUiState,
    accent: Color,
    onToggleMissionTimer: (MissionEntity) -> Unit,
    onCompleteMission: (MissionEntity) -> Unit,
    onNavigateToQuests: () -> Unit
) {
    val levelInfo = state.playerLevelInfo
    val rankInfo = state.personalRankInfo
    val skillMap = remember(state.skills) { state.skills.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Player Status Window Header
        item {
            SystemCard(borderColor = accent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "PLAYER STATUS",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            "LEVEL ${levelInfo.level}",
                            color = TextPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "RANK: ${rankInfo.title.uppercase()}",
                            color = AccentCrimson,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("TOTAL XP", color = TextMuted, fontSize = 11.sp)
                        Text(
                            "${state.totalXp}",
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("PRACTICE TIME", color = TextMuted, fontSize = 11.sp)
                        Text(
                            formatHours(state.totalPracticeHours),
                            color = AccentEmerald,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Level Progression", color = TextMuted, fontSize = 12.sp)
                    Text(
                        "${state.totalXp} / ${levelInfo.nextLevelRequiredXp} XP",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(4.dp))
                SystemProgressBar(progress = levelInfo.progressFraction, startColor = AccentCrimsonDark, endColor = accent)

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val rankLabel = if (rankInfo.nextRankTitle != null) {
                        "Rank Progression → ${rankInfo.nextRankTitle}"
                    } else {
                        "Rank Progression (MAX RANK)"
                    }
                    val rankProgressText = if (rankInfo.nextRankLevel != null) {
                        "Lv.${levelInfo.level} / Lv.${rankInfo.nextRankLevel}"
                    } else {
                        "Lv.${levelInfo.level}"
                    }
                    Text(rankLabel, color = TextMuted, fontSize = 12.sp)
                    Text(
                        rankProgressText,
                        color = accent,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(4.dp))
                SystemProgressBar(
                    progress = rankInfo.progressFraction,
                    startColor = AccentCrimsonDark,
                    endColor = accent,
                    borderColor = AccentViolet.copy(alpha = 0.6f)
                )
            }
        }

        // Five Core Stats Overview
        item {
            SystemCard {
                Text(
                    "ATTRIBUTES",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(8.dp))
                val orderedStats = StatType.entries.map { type ->
                    state.stats.find { it.statType == type } ?: PlayerStatEntity(type, 0, 0L)
                }
                orderedStats.forEach { stat ->
                    val cost = ProgressionRules.getNextStatPointCost(stat.value)
                    val pct = (stat.accumulatedXp.toFloat() / cost.toFloat()).coerceIn(0f, 1f)
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${stat.statType.shortCode} • ${stat.statType.displayName}",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${stat.value}  (${stat.accumulatedXp}/$cost XP)",
                                color = AccentCrimson,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        SystemProgressBar(progress = pct, startColor = AccentCrimsonDark, endColor = accent)
                    }
                }
            }
        }

        // Quest Summary Counts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SystemCard(modifier = Modifier.weight(1f)) {
                    Text("ACTIVE QUESTS", color = TextMuted, fontSize = 11.sp)
                    Text(
                        "${state.activeQuests.size}",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                SystemCard(modifier = Modifier.weight(1f), borderColor = AccentEmerald.copy(alpha = 0.5f)) {
                    Text("COMPLETED QUESTS", color = TextMuted, fontSize = 11.sp)
                    Text(
                        "${state.completedQuests.size}",
                        color = AccentEmerald,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Active Missions Quick Control
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "ACTIVE MISSIONS (${state.activeMissions.size})",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                TextButton(onClick = {
                    SystemSoundPlayer.playTap()
                    onNavigateToQuests()
                }) {
                    Text("Manage Quests →", color = AccentCrimson, fontSize = 12.sp)
                }
            }
        }

        if (state.activeMissions.isEmpty()) {
            item {
                SystemCard {
                    Text(
                        "No active missions. Go to the Quests tab to create a Quest and add Missions.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(state.activeMissions, key = { it.id }) { mission ->
                val skillName = skillMap[mission.skillId]?.name ?: "Unknown Skill"
                MissionRowCard(
                    mission = mission,
                    skillName = skillName,
                    nowMs = state.nowMs,
                    accent = accent,
                    onToggleTimer = { onToggleMissionTimer(mission) },
                    onComplete = { onCompleteMission(mission) },
                    onDelete = null
                )
            }
        }

        // Skills Snapshot
        item {
            Text(
                "SKILLS OVERVIEW (${state.skills.size})",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
        }
        if (state.skills.isEmpty()) {
            item {
                SystemCard {
                    Text("No skills registered yet. Create Skills in the Skills tab.", color = TextMuted, fontSize = 13.sp)
                }
            }
        } else {
            items(state.skills, key = { "dash_skill_${it.id}" }) { skill ->
                val tier = ProgressionRules.getSkillTier(skill.practiceHours)
                val progress = ProgressionRules.getSkillTierProgress(skill.practiceHours)
                SystemCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(skill.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "Lv.${tier.level} ${tier.title} • ${formatHours(skill.practiceHours)}",
                            color = AccentCrimson,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    SystemProgressBar(progress = progress, startColor = AccentCrimsonDark, endColor = accent)
                }
            }
        }
    }
}

// ==========================================
// 2. QUESTS & MISSIONS SCREEN
// ==========================================
@Composable
fun QuestsScreen(
    state: SystemUiState,
    accent: Color,
    onAddQuest: (String, String, String, Int?) -> Unit,
    onUpdateQuest: (QuestEntity) -> Unit,
    onDeleteQuest: (QuestEntity) -> Unit,
    onToggleQuestTimer: (QuestEntity) -> Unit,
    onAddMission: (Long, Long, StatType, String, String, Difficulty, Int) -> Unit,
    onToggleMissionTimer: (MissionEntity) -> Unit,
    onCompleteMission: (MissionEntity) -> Unit,
    onDeleteMission: (MissionEntity) -> Unit,
    onQuickCreateSkill: (String, String) -> Unit
) {
    var showCreateQuestDialog by remember { mutableStateOf(false) }
    var editingQuest by remember { mutableStateOf<QuestEntity?>(null) }
    var addMissionTargetQuestId by remember { mutableStateOf<Long?>(null) }
    var filterTab by remember { mutableIntStateOf(0) }

    val skillMap = remember(state.skills) { state.skills.associateBy { it.id } }
    val displayedQuests = if (filterTab == 0) state.activeQuests else state.completedQuests

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    SystemSoundPlayer.playTap()
                    showCreateQuestDialog = true
                },
                containerColor = accent,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Quest")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterTab == 0,
                        onClick = {
                            SystemSoundPlayer.playTap()
                            filterTab = 0
                        },
                        label = { Text("Active (${state.activeQuests.size})") }
                    )
                    FilterChip(
                        selected = filterTab == 1,
                        onClick = {
                            SystemSoundPlayer.playTap()
                            filterTab = 1
                        },
                        label = { Text("Completed (${state.completedQuests.size})") }
                    )
                }
            }

            if (displayedQuests.isEmpty()) {
                item {
                    SystemCard {
                        Text(
                            if (filterTab == 0) "No active Quests. Tap + to create your own Quest."
                            else "No completed Quests yet.",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            items(displayedQuests, key = { it.quest.id }) { qwm ->
                val quest = qwm.quest
                val isOverdue = quest.isOverdue(state.nowMs)
                val borderCol = when {
                    quest.status == QuestStatus.COMPLETED -> AccentEmerald.copy(alpha = 0.6f)
                    isOverdue -> AccentAmber
                    else -> accent.copy(alpha = 0.6f)
                }

                SystemCard(borderColor = borderCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    quest.name,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isOverdue) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "OVERDUE",
                                        color = AccentAmber,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .border(1.dp, AccentAmber, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (quest.description.isNotBlank()) {
                                Text(quest.description, color = TextMuted, fontSize = 13.sp)
                            }
                        }

                        Row {
                            IconButton(onClick = {
                                SystemSoundPlayer.playTap()
                                editingQuest = quest
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Quest", tint = TextMuted)
                            }
                            IconButton(onClick = {
                                SystemSoundPlayer.playTap()
                                onDeleteQuest(quest)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Quest", tint = AccentCrimson)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Earned XP: ${qwm.earnedXp} / ${qwm.totalPossibleXp}",
                            color = AccentCrimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (quest.deadlineEpochMs != null && quest.status != QuestStatus.COMPLETED) {
                            Text(
                                formatRemainingDeadline(quest.deadlineEpochMs, state.nowMs),
                                color = if (isOverdue) AccentAmber else AccentCrimson,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (quest.reward.isNotBlank()) {
                        Text("Reward: ${quest.reward}", color = AccentEmerald, fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(8.dp))

                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("QUEST ELAPSED TIMER", color = TextMuted, fontSize = 10.sp)
                                Text(
                                    formatDurationHms(quest.currentElapsedMs(state.nowMs)),
                                    color = TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            if (quest.status != QuestStatus.COMPLETED) {
                                OutlinedButton(
                                    onClick = { onToggleQuestTimer(quest) },
                                    border = BorderStroke(1.dp, accent)
                                ) {
                                    Icon(
                                        if (quest.status == QuestStatus.ACTIVE) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (quest.status == QuestStatus.ACTIVE) "Pause Quest" else "Resume Quest",
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text("COMPLETED", color = AccentEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "MISSIONS (${qwm.missions.count { it.isCompleted }}/${qwm.missions.size})",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = {
                            SystemSoundPlayer.playTap()
                            addMissionTargetQuestId = quest.id
                        }) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("Add Mission", color = accent, fontSize = 12.sp)
                        }
                    }

                    qwm.missions.forEach { mission ->
                        Spacer(Modifier.height(6.dp))
                        MissionRowCard(
                            mission = mission,
                            skillName = skillMap[mission.skillId]?.name ?: "Skill",
                            nowMs = state.nowMs,
                            accent = accent,
                            onToggleTimer = { onToggleMissionTimer(mission) },
                            onComplete = { onCompleteMission(mission) },
                            onDelete = if (!mission.isCompleted) ({ onDeleteMission(mission) }) else null
                        )
                    }
                }
            }
        }
    }

    if (showCreateQuestDialog) {
        QuestFormDialog(
            initialQuest = null,
            onDismiss = {
                SystemSoundPlayer.playTap()
                showCreateQuestDialog = false
            },
            onSave = { name, desc, reward, days ->
                onAddQuest(name, desc, reward, days)
                showCreateQuestDialog = false
            }
        )
    }

    editingQuest?.let { q ->
        QuestFormDialog(
            initialQuest = q,
            onDismiss = {
                SystemSoundPlayer.playTap()
                editingQuest = null
            },
            onSave = { name, desc, reward, days ->
                val newDeadline = days?.takeIf { it > 0 }?.let {
                    System.currentTimeMillis() + it * 86_400_000L
                } ?: q.deadlineEpochMs
                onUpdateQuest(q.copy(name = name, description = desc, reward = reward, deadlineEpochMs = newDeadline))
                editingQuest = null
            }
        )
    }

    addMissionTargetQuestId?.let { targetQid ->
        CreateMissionDialog(
            skills = state.skills,
            onDismiss = {
                SystemSoundPlayer.playTap()
                addMissionTargetQuestId = null
            },
            onCreateSkill = onQuickCreateSkill,
            onSaveMission = { skillId, stat, name, desc, diff, xp ->
                onAddMission(targetQid, skillId, stat, name, desc, diff, xp)
                addMissionTargetQuestId = null
            }
        )
    }
}

@Composable
fun MissionRowCard(
    mission: MissionEntity,
    skillName: String,
    nowMs: Long,
    accent: Color,
    onToggleTimer: () -> Unit,
    onComplete: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (mission.isCompleted) AccentEmerald.copy(alpha = 0.4f)
            else if (mission.isRunning) AccentViolet
            else Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        mission.name,
                        color = if (mission.isCompleted) TextMuted else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${mission.difficulty.label} • +${mission.xpReward} XP • ${mission.affectedStat.shortCode} • $skillName",
                        color = AccentCrimson,
                        fontSize = 11.sp
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove Mission", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Active: ${formatDurationHms(mission.currentActiveMs(nowMs))}",
                    color = if (mission.isRunning) AccentEmerald else TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                if (mission.isCompleted) {
                    Text("✓ COMPLETED", color = AccentEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onToggleTimer,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, if (mission.isRunning) AccentAmber else accent)
                        ) {
                            Text(
                                if (mission.isRunning) "Pause" else if (mission.accumulatedActiveMs > 0) "Resume" else "Start",
                                color = TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = onComplete,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Complete", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. SKILLS SCREEN
// ==========================================
@Composable
fun SkillsScreen(
    state: SystemUiState,
    accent: Color,
    onAddSkill: (String, String) -> Unit,
    onUpdateSkill: (SkillEntity) -> Unit,
    onDeleteSkill: (SkillEntity) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<SkillEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    SystemSoundPlayer.playTap()
                    showAddDialog = true
                },
                containerColor = accent,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Skill")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp)
        ) {
            item {
                Text(
                    "SKILLS & MASTERY (MAX LV.10)",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            if (state.skills.isEmpty()) {
                item {
                    SystemCard {
                        Text(
                            "No Skills created yet. Tap + to add skills like Python, SQL, FastAPI, or Physical Training.",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            items(state.skills, key = { it.id }) { skill ->
                val tier = ProgressionRules.getSkillTier(skill.practiceHours)
                val progress = ProgressionRules.getSkillTierProgress(skill.practiceHours)
                val relatedMissions = state.missions.filter { it.skillId == skill.id }

                SystemCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skill.name, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Level ${tier.level} — ${tier.title}",
                                color = AccentCrimson,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (skill.description.isNotBlank()) {
                                Text(skill.description, color = TextMuted, fontSize = 12.sp)
                            }
                        }
                        Row {
                            IconButton(onClick = {
                                SystemSoundPlayer.playTap()
                                editingSkill = skill
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Skill", tint = TextMuted)
                            }
                            IconButton(onClick = {
                                SystemSoundPlayer.playTap()
                                onDeleteSkill(skill)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Skill", tint = AccentCrimson)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Practice: ${formatHours(skill.practiceHours)}",
                            color = AccentEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val nextReq = tier.maxHours?.let { "Next Lv: ${it.toInt()} hrs" } ?: "MAX LEVEL"
                        Text(nextReq, color = TextMuted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    SystemProgressBar(progress = progress, startColor = AccentCrimsonDark, endColor = accent)

                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Related Missions: ${relatedMissions.count { it.isCompleted }} completed / ${relatedMissions.size} total",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        SkillFormDialog(
            initialSkill = null,
            onDismiss = {
                SystemSoundPlayer.playTap()
                showAddDialog = false
            },
            onSave = { name, desc ->
                onAddSkill(name, desc)
                showAddDialog = false
            }
        )
    }

    editingSkill?.let { sk ->
        SkillFormDialog(
            initialSkill = sk,
            onDismiss = {
                SystemSoundPlayer.playTap()
                editingSkill = null
            },
            onSave = { name, desc ->
                onUpdateSkill(sk.copy(name = name, description = desc))
                editingSkill = null
            }
        )
    }
}

// ==========================================
// 4. STATS SCREEN
// ==========================================
@Composable
fun StatsScreen(state: SystemUiState, accent: Color) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            SystemCard(borderColor = accent) {
                Text(
                    "PLAYER ATTRIBUTES",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    "Cost Formula: 100 + 25 × floor(Stat / 5) • No Maximum Cap",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        val orderedStats = StatType.entries.map { type ->
            state.stats.find { it.statType == type } ?: PlayerStatEntity(type, 0, 0L)
        }

        items(orderedStats, key = { it.statType.name }) { stat ->
            val nextCost = ProgressionRules.getNextStatPointCost(stat.value)
            val fraction = (stat.accumulatedXp.toFloat() / nextCost.toFloat()).coerceIn(0f, 1f)
            val pctInt = (fraction * 100).toInt()

            SystemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            stat.statType.shortCode,
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            stat.statType.displayName,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "${stat.value}",
                        color = TextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Stat XP: ${stat.accumulatedXp} / $nextCost",
                        color = AccentCrimson,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        "$pctInt%",
                        color = AccentEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                SystemProgressBar(progress = fraction, startColor = AccentCrimsonDark, endColor = accent)
            }
        }
    }
}

// ==========================================
// 5. PROFILE & STATUS WINDOW SCREEN
// ==========================================
@Composable
fun ProfileScreen(
    state: SystemUiState,
    useCrimsonAccent: Boolean,
    onToggleAccent: (Boolean) -> Unit,
    onUpdateJob: (String) -> Unit,
    onUpdateName: (String) -> Unit
) {
    val activeAccent = if (useCrimsonAccent) AccentCrimson else AccentViolet
    val strVal = state.getStatValue(StatType.STRENGTH)
    val agiVal = state.getStatValue(StatType.AGILITY)
    val perVal = state.getStatValue(StatType.PERCEPTION)
    val vitVal = state.getStatValue(StatType.VITALITY)
    val intVal = state.getStatValue(StatType.INTELLIGENCE)

    val maxHp = ProgressionRules.calculateMaxHp(vitVal)
    val maxMp = ProgressionRules.calculateMaxMp(intVal)

    var showEditJobDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(SystemSoundPlayer.soundEnabled) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Solo Leveling Status Window Card
        item {
            SystemCard(borderColor = activeAccent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, activeAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "STATUS",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Name: Player (editable)                Lv. X
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Name: ", color = TextMuted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.playerName, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                SystemSoundPlayer.playTap()
                                showEditNameDialog = true
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = activeAccent, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        "Lv. ${state.playerLevelInfo.level}",
                        color = activeAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Job: None (editable)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Job: ", color = TextMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.jobTitle, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = {
                            SystemSoundPlayer.playTap()
                            showEditJobDialog = true
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Job", tint = activeAccent, modifier = Modifier.size(16.dp))
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = activeAccent.copy(alpha = 0.35f)
                )

                // HP Bar (Crimson Red)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("HP", color = AccentHpRed, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "$maxHp / $maxHp",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(4.dp))
                SystemProgressBar(
                    progress = 1.0f,
                    startColor = AccentCrimsonDark,
                    endColor = AccentHpRed
                )

                Spacer(Modifier.height(12.dp))

                // MP Bar (Crimson Red Core + Violet Border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("MP", color = AccentViolet, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "$maxMp / $maxMp",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(4.dp))
                SystemProgressBar(
                    progress = 1.0f,
                    startColor = AccentMpCoreStart,
                    endColor = AccentMpCoreEnd,
                    borderColor = AccentViolet
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = activeAccent.copy(alpha = 0.35f)
                )

                // 2-Column Stats Grid (STR / VIT, AGI / INT, PER)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusStatRow("STR:", strVal)
                        StatusStatRow("AGI:", agiVal)
                        StatusStatRow("PER:", perVal)
                    }
                    Spacer(Modifier.width(24.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusStatRow("VIT:", vitVal)
                        StatusStatRow("INT:", intVal)
                    }
                }
            }
        }

        // System Audio & Theme Settings
        item {
            SystemCard {
                Text("SYSTEM SETTINGS", color = activeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("System Touch Sound Effects", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Holographic chimes on buttons & alerts", color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = {
                            soundEnabled = it
                            SystemSoundPlayer.soundEnabled = it
                            if (it) SystemSoundPlayer.playSystemChime()
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Crimson Red Theme", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Off = Violet Shadow Monarch Accent", color = TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = useCrimsonAccent,
                        onCheckedChange = {
                            SystemSoundPlayer.playTap()
                            onToggleAccent(it)
                        }
                    )
                }
            }
        }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(if (state.playerName == "Player") "" else state.playerName) }
        AlertDialog(
            onDismissRequest = {
                SystemSoundPlayer.playTap()
                showEditNameDialog = false
            },
            containerColor = SurfaceNavy,
            title = { Text("Set Player Name", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Player Name (leave empty for Player)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateName(nameInput)
                    showEditNameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    SystemSoundPlayer.playTap()
                    showEditNameDialog = false
                }) { Text("Cancel") }
            }
        )
    }

    if (showEditJobDialog) {
        var jobInput by remember { mutableStateOf(if (state.jobTitle == "None") "" else state.jobTitle) }
        AlertDialog(
            onDismissRequest = {
                SystemSoundPlayer.playTap()
                showEditJobDialog = false
            },
            containerColor = SurfaceNavy,
            title = { Text("Set Player Job", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = jobInput,
                    onValueChange = { jobInput = it },
                    label = { Text("Job Title (leave empty for None)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateJob(jobInput)
                    showEditJobDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    SystemSoundPlayer.playTap()
                    showEditJobDialog = false
                }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatusStatRow(label: String, value: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextMuted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            "$value",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
    }
}

// ==========================================
// DIALOGS (QUEST, MISSION, SKILL)
// ==========================================
@Composable
fun QuestFormDialog(
    initialQuest: QuestEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int?) -> Unit
) {
    var name by remember { mutableStateOf(initialQuest?.name ?: "") }
    var description by remember { mutableStateOf(initialQuest?.description ?: "") }
    var reward by remember { mutableStateOf(initialQuest?.reward ?: "") }
    var deadlineDays by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text(if (initialQuest == null) "New Quest" else "Edit Quest", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Quest Name *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") }
                )
                OutlinedTextField(
                    value = reward,
                    onValueChange = { reward = it },
                    label = { Text("Custom Reward (optional)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = deadlineDays,
                    onValueChange = { deadlineDays = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Deadline in Days (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description, reward, deadlineDays.toIntOrNull()) },
                enabled = name.isNotBlank()
            ) {
                Text("Save Quest")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SkillFormDialog(
    initialSkill: SkillEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialSkill?.name ?: "") }
    var description by remember { mutableStateOf(initialSkill?.description ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text(if (initialSkill == null) "New Skill" else "Edit Skill", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Skill Name *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description) },
                enabled = name.isNotBlank()
            ) {
                Text("Save Skill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CreateMissionDialog(
    skills: List<SkillEntity>,
    onDismiss: () -> Unit,
    onCreateSkill: (String, String) -> Unit,
    onSaveMission: (Long, StatType, String, String, Difficulty, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(Difficulty.MEDIUM) }
    var xpText by remember { mutableStateOf(Difficulty.MEDIUM.defaultXp.toString()) }
    var selectedStat by remember { mutableStateOf(StatType.INTELLIGENCE) }
    var selectedSkillId by remember(skills) { mutableStateOf(skills.firstOrNull()?.id) }
    var newSkillName by remember { mutableStateOf("") }
    var creatingInlineSkill by remember { mutableStateOf(skills.isEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text("Add Mission", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Mission Name *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true
                )

                Text("Difficulty (Rec: ${difficulty.minXp}-${difficulty.maxXp} XP)", color = TextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Difficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = {
                                SystemSoundPlayer.playTap()
                                difficulty = diff
                                xpText = diff.defaultXp.toString()
                            },
                            label = { Text(diff.label, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = xpText,
                    onValueChange = { xpText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Custom XP Reward *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Text("Affected Stat *", color = TextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatType.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStat == st,
                            onClick = {
                                SystemSoundPlayer.playTap()
                                selectedStat = st
                            },
                            label = { Text(st.shortCode, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Related Skill *", color = TextMuted, fontSize = 12.sp)
                    TextButton(onClick = {
                        SystemSoundPlayer.playTap()
                        creatingInlineSkill = !creatingInlineSkill
                    }) {
                        Text(if (creatingInlineSkill) "Select Existing" else "+ New Skill", fontSize = 11.sp)
                    }
                }

                if (creatingInlineSkill) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newSkillName,
                            onValueChange = { newSkillName = it },
                            label = { Text("New Skill Name") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                if (newSkillName.isNotBlank()) {
                                    onCreateSkill(newSkillName, "")
                                    newSkillName = ""
                                    creatingInlineSkill = false
                                }
                            }
                        ) { Text("Add") }
                    }
                } else {
                    if (skills.isEmpty()) {
                        Text("Create a Skill above first.", color = AccentAmber, fontSize = 12.sp)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            skills.forEach { sk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selectedSkillId == sk.id) AccentCrimson.copy(alpha = 0.25f) else SurfaceElevated)
                                        .clickable {
                                            SystemSoundPlayer.playTap()
                                            selectedSkillId = sk.id
                                        }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(sk.name, color = TextPrimary, fontSize = 13.sp)
                                    if (selectedSkillId == sk.id) {
                                        Text("Selected", color = AccentCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val validSkill = selectedSkillId
            val xpVal = xpText.toIntOrNull() ?: 0
            Button(
                onClick = {
                    if (validSkill != null && xpVal > 0) {
                        onSaveMission(validSkill, selectedStat, name, description, difficulty, xpVal)
                    }
                },
                enabled = name.isNotBlank() && validSkill != null && xpVal > 0
            ) {
                Text("Create Mission")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}