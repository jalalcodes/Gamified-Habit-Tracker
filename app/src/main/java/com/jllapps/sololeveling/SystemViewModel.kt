package com.jllapps.sololeveling

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SystemUiState(
    val totalXp: Long = 0L,
    val jobTitle: String = "None",
    val playerName: String = "Player",
    val stats: List<PlayerStatEntity> = emptyList(),
    val skills: List<SkillEntity> = emptyList(),
    val quests: List<QuestWithMissions> = emptyList(),
    val missions: List<MissionEntity> = emptyList(),
    val nowMs: Long = System.currentTimeMillis(),
    val systemAlert: String? = null
) {
    val playerLevelInfo: PlayerLevelInfo
        get() = ProgressionRules.getPlayerLevelInfo(totalXp)

    val personalRankInfo: HunterRankInfo
        get() = ProgressionRules.getPersonalRankInfo(playerLevelInfo.level)

    val totalPracticeHours: Double
        get() = skills.sumOf { it.practiceHours }

    val activeQuests: List<QuestWithMissions>
        get() = quests.filter { it.quest.status != QuestStatus.COMPLETED }

    val completedQuests: List<QuestWithMissions>
        get() = quests.filter { it.quest.status == QuestStatus.COMPLETED }

    val activeMissions: List<MissionEntity>
        get() = missions.filter { !it.isCompleted }

    fun getStatValue(type: StatType): Int {
        return stats.find { it.statType == type }?.value ?: 0
    }
}

class SystemViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SystemRepository(SystemDatabase.getInstance(application).systemDao())

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    private val _systemAlert = MutableStateFlow<String?>(null)
    private var alertJob: Job? = null

    val uiState: StateFlow<SystemUiState> = combine(
        repo.profileFlow,
        repo.statsFlow,
        repo.skillsFlow,
        repo.questsFlow,
        repo.missionsFlow,
        _nowMs,
        _systemAlert
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profile = values[0] as PlayerProfileEntity?
        @Suppress("UNCHECKED_CAST")
        SystemUiState(
            totalXp = profile?.totalXp ?: 0L,
            jobTitle = profile?.jobTitle ?: "None",
            playerName = profile?.playerName ?: "Player",
            stats = values[1] as List<PlayerStatEntity>,
            skills = values[2] as List<SkillEntity>,
            quests = values[3] as List<QuestWithMissions>,
            missions = values[4] as List<MissionEntity>,
            nowMs = values[5] as Long,
            systemAlert = values[6] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SystemUiState())

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _nowMs.value = System.currentTimeMillis()
            }
        }
    }

    fun dismissAlert() {
        alertJob?.cancel()
        _systemAlert.value = null
    }

    private fun triggerAlert(message: String, isWarning: Boolean = false) {
        alertJob?.cancel()
        _systemAlert.value = message
        if (isWarning) SystemSoundPlayer.playWarning() else SystemSoundPlayer.playSystemChime()
        alertJob = viewModelScope.launch {
            delay(4000L)
            _systemAlert.value = null
        }
    }

    // --- Profile ---
    fun updateJobTitle(newJob: String) {
        viewModelScope.launch {
            repo.updateJobTitle(newJob)
            triggerAlert("[SYSTEM] Job title updated.")
        }
    }

    fun updatePlayerName(newName: String) {
        viewModelScope.launch {
            repo.updatePlayerName(newName)
            triggerAlert("[SYSTEM] Player name updated.")
        }
    }

    // --- Skills ---
    fun addSkill(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createSkill(name, description)
            triggerAlert("[SYSTEM] New Skill registered: ${name.trim()}")
        }
    }

    fun updateSkill(skill: SkillEntity) {
        viewModelScope.launch {
            repo.updateSkill(skill)
            triggerAlert("[SYSTEM] Skill updated: ${skill.name}")
        }
    }

    fun deleteSkill(skill: SkillEntity) {
        viewModelScope.launch {
            val deleted = repo.deleteSkillIfUnused(skill)
            if (deleted) {
                triggerAlert("[SYSTEM] Skill deleted: ${skill.name}")
            } else {
                triggerAlert("[SYSTEM WARNING] Cannot delete '${skill.name}' while linked to existing Missions.", isWarning = true)
            }
        }
    }

    // --- Quests ---
    fun addQuest(name: String, description: String, reward: String, deadlineDays: Int?) {
        if (name.isBlank()) return
        val deadlineMs = deadlineDays?.takeIf { it > 0 }?.let {
            System.currentTimeMillis() + it * 86_400_000L
        }
        viewModelScope.launch {
            repo.createQuest(name, description, reward, deadlineMs)
            triggerAlert("[SYSTEM] Quest accepted: ${name.trim()}")
        }
    }

    fun updateQuest(quest: QuestEntity) {
        viewModelScope.launch {
            repo.updateQuestDetails(quest)
            triggerAlert("[SYSTEM] Quest updated: ${quest.name}")
        }
    }

    fun deleteQuest(quest: QuestEntity) {
        viewModelScope.launch {
            repo.deleteQuest(quest)
            triggerAlert("[SYSTEM] Quest deleted. Earned XP & Stats preserved.")
        }
    }

    fun toggleQuestTimer(quest: QuestEntity) {
        SystemSoundPlayer.playTap()
        viewModelScope.launch {
            repo.toggleQuestPauseResume(quest)
        }
    }

    // --- Missions ---
    fun addMission(
        questId: Long,
        skillId: Long,
        affectedStat: StatType,
        name: String,
        description: String,
        difficulty: Difficulty,
        xpReward: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createMission(questId, skillId, affectedStat, name, description, difficulty, xpReward)
            triggerAlert("[SYSTEM] Mission added: ${name.trim()} (+$xpReward XP)")
        }
    }

    fun deleteMission(mission: MissionEntity) {
        SystemSoundPlayer.playTap()
        viewModelScope.launch {
            repo.deleteMission(mission)
        }
    }

    fun toggleMissionTimer(mission: MissionEntity) {
        SystemSoundPlayer.playTap()
        viewModelScope.launch {
            repo.toggleMissionStopwatch(mission)
        }
    }

    fun completeMission(mission: MissionEntity) {
        if (mission.isCompleted) return
        viewModelScope.launch {
            val prevLevel = uiState.value.playerLevelInfo.level
            repo.completeMission(mission.id)
            val newTotalXp = uiState.value.totalXp + mission.xpReward
            val newLevel = ProgressionRules.getPlayerLevelInfo(newTotalXp).level
            val levelMsg = if (newLevel > prevLevel) " | LEVEL UP! Lv.$newLevel!" else ""
            alertJob?.cancel()
            _systemAlert.value = "[SYSTEM] Mission Complete! +${mission.xpReward} XP & +${mission.xpReward} ${mission.affectedStat.shortCode} XP$levelMsg"
            SystemSoundPlayer.playLevelUp()
            alertJob = viewModelScope.launch {
                delay(4000L)
                _systemAlert.value = null
            }
        }
    }
}