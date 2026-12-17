package com.jllapps.sololeveling

import androidx.room.*

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Long = 0L,
    val jobTitle: String = "None",
    val playerName: String = "Player"
)

@Entity(tableName = "player_stats")
data class PlayerStatEntity(
    @PrimaryKey val statType: StatType,
    val value: Int = 0,
    val accumulatedXp: Long = 0L
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val totalPracticeMs: Long = 0L
) {
    val practiceHours: Double
        get() = totalPracticeMs / 3_600_000.0
}

enum class QuestStatus { ACTIVE, PAUSED, COMPLETED }

@Entity(tableName = "quests")
data class QuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val reward: String = "",
    val deadlineEpochMs: Long? = null,
    val status: QuestStatus = QuestStatus.ACTIVE,
    val accumulatedElapsedMs: Long = 0L,
    val runningSinceEpochMs: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val completedAtEpochMs: Long? = null
) {
    fun currentElapsedMs(nowMs: Long = System.currentTimeMillis()): Long {
        val activeSpan = if (status == QuestStatus.ACTIVE && runningSinceEpochMs != null) {
            (nowMs - runningSinceEpochMs).coerceAtLeast(0L)
        } else 0L
        return accumulatedElapsedMs + activeSpan
    }

    fun isOverdue(nowMs: Long = System.currentTimeMillis()): Boolean {
        return status != QuestStatus.COMPLETED && deadlineEpochMs != null && nowMs > deadlineEpochMs
    }
}

@Entity(
    tableName = "missions",
    foreignKeys = [
        ForeignKey(
            entity = QuestEntity::class,
            parentColumns = ["id"],
            childColumns = ["questId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SkillEntity::class,
            parentColumns = ["id"],
            childColumns = ["skillId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("questId"), Index("skillId")]
)
data class MissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questId: Long,
    val skillId: Long,
    val affectedStat: StatType,
    val name: String,
    val description: String = "",
    val difficulty: Difficulty,
    val xpReward: Int,
    val accumulatedActiveMs: Long = 0L,
    val runningSinceEpochMs: Long? = null,
    val isCompleted: Boolean = false,
    val completedAtEpochMs: Long? = null
) {
    val isRunning: Boolean
        get() = !isCompleted && runningSinceEpochMs != null

    fun currentActiveMs(nowMs: Long = System.currentTimeMillis()): Long {
        val activeSpan = if (isRunning && runningSinceEpochMs != null) {
            (nowMs - runningSinceEpochMs).coerceAtLeast(0L)
        } else 0L
        return accumulatedActiveMs + activeSpan
    }
}

data class QuestWithMissions(
    @Embedded val quest: QuestEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "questId"
    )
    val missions: List<MissionEntity>
) {
    val earnedXp: Long
        get() = missions.filter { it.isCompleted }.sumOf { it.xpReward.toLong() }

    val totalPossibleXp: Long
        get() = missions.sumOf { it.xpReward.toLong() }
}