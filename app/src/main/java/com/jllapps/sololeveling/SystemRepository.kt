package com.jllapps.sololeveling

import kotlinx.coroutines.flow.Flow

class SystemRepository(private val dao: SystemDao) {

    val profileFlow: Flow<PlayerProfileEntity?> = dao.observePlayerProfile()
    val statsFlow: Flow<List<PlayerStatEntity>> = dao.observeStats()
    val skillsFlow: Flow<List<SkillEntity>> = dao.observeSkills()
    val questsFlow: Flow<List<QuestWithMissions>> = dao.observeQuestsWithMissions()
    val missionsFlow: Flow<List<MissionEntity>> = dao.observeAllMissions()

    suspend fun ensureInitialized() {
        if (dao.getPlayerProfile() == null) {
            dao.upsertPlayerProfile(PlayerProfileEntity(id = 1, totalXp = 0L, playerName = "Player"))
        }
        StatType.entries.forEach { type ->
            if (dao.getStat(type) == null) {
                dao.upsertStat(PlayerStatEntity(statType = type, value = 0, accumulatedXp = 0L))
            }
        }
    }

    suspend fun updateJobTitle(newJob: String) {
        val current = dao.getPlayerProfile() ?: PlayerProfileEntity(id = 1, totalXp = 0L, jobTitle = "None", playerName = "Player")
        val cleaned = newJob.trim().ifEmpty { "None" }
        dao.upsertPlayerProfile(current.copy(jobTitle = cleaned))
    }

    suspend fun updatePlayerName(newName: String) {
        val current = dao.getPlayerProfile() ?: PlayerProfileEntity(id = 1, totalXp = 0L, jobTitle = "None", playerName = "Player")
        val cleaned = newName.trim().ifEmpty { "Player" }
        dao.upsertPlayerProfile(current.copy(playerName = cleaned))
    }

    // --- Skills ---
    suspend fun createSkill(name: String, description: String): Long {
        return dao.insertSkill(SkillEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun updateSkill(skill: SkillEntity) {
        dao.updateSkill(skill)
    }

    suspend fun deleteSkillIfUnused(skill: SkillEntity): Boolean {
        val count = dao.countMissionsForSkill(skill.id)
        if (count > 0) return false
        dao.deleteSkill(skill)
        return true
    }

    // --- Quests ---
    suspend fun createQuest(
        name: String,
        description: String,
        reward: String,
        deadlineEpochMs: Long?
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertQuest(
            QuestEntity(
                name = name.trim(),
                description = description.trim(),
                reward = reward.trim(),
                deadlineEpochMs = deadlineEpochMs,
                status = QuestStatus.ACTIVE,
                accumulatedElapsedMs = 0L,
                runningSinceEpochMs = now,
                createdAtEpochMs = now
            )
        )
    }

    suspend fun updateQuestDetails(quest: QuestEntity) {
        dao.updateQuest(quest)
    }

    suspend fun deleteQuest(quest: QuestEntity) {
        dao.deleteQuest(quest)
    }

    suspend fun toggleQuestPauseResume(quest: QuestEntity) {
        if (quest.status == QuestStatus.COMPLETED) return
        val now = System.currentTimeMillis()
        if (quest.status == QuestStatus.ACTIVE) {
            dao.updateQuest(
                quest.copy(
                    status = QuestStatus.PAUSED,
                    accumulatedElapsedMs = quest.currentElapsedMs(now),
                    runningSinceEpochMs = null
                )
            )
        } else {
            dao.updateQuest(
                quest.copy(
                    status = QuestStatus.ACTIVE,
                    runningSinceEpochMs = now
                )
            )
        }
    }

    // --- Missions & Stopwatches ---
    suspend fun createMission(
        questId: Long,
        skillId: Long,
        affectedStat: StatType,
        name: String,
        description: String,
        difficulty: Difficulty,
        xpReward: Int
    ): Long {
        val quest = dao.getQuestById(questId)
        if (quest != null && quest.status == QuestStatus.COMPLETED) {
            dao.updateQuest(
                quest.copy(
                    status = QuestStatus.ACTIVE,
                    runningSinceEpochMs = System.currentTimeMillis(),
                    completedAtEpochMs = null
                )
            )
        }
        return dao.insertMission(
            MissionEntity(
                questId = questId,
                skillId = skillId,
                affectedStat = affectedStat,
                name = name.trim(),
                description = description.trim(),
                difficulty = difficulty,
                xpReward = xpReward.coerceAtLeast(1)
            )
        )
    }

    suspend fun updateMissionDetails(mission: MissionEntity) {
        if (!mission.isCompleted) {
            dao.updateMission(mission)
        }
    }

    suspend fun deleteMission(mission: MissionEntity) {
        dao.deleteMissionAndCheckQuest(mission)
    }

    suspend fun toggleMissionStopwatch(mission: MissionEntity) {
        if (mission.isCompleted) return
        val now = System.currentTimeMillis()
        if (mission.isRunning) {
            dao.updateMission(
                mission.copy(
                    accumulatedActiveMs = mission.currentActiveMs(now),
                    runningSinceEpochMs = null
                )
            )
        } else {
            dao.updateMission(
                mission.copy(
                    runningSinceEpochMs = now
                )
            )
        }
    }

    suspend fun completeMission(missionId: Long) {
        dao.completeMissionAtomic(missionId, System.currentTimeMillis())
    }
}