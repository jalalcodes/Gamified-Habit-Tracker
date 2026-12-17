package com.jllapps.sololeveling

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

class SystemConverters {
    @TypeConverter fun fromStatType(v: StatType): String = v.name
    @TypeConverter fun toStatType(v: String): StatType = StatType.valueOf(v)

    @TypeConverter fun fromDifficulty(v: Difficulty): String = v.name
    @TypeConverter fun toDifficulty(v: String): Difficulty = Difficulty.valueOf(v)

    @TypeConverter fun fromQuestStatus(v: QuestStatus): String = v.name
    @TypeConverter fun toQuestStatus(v: String): QuestStatus = QuestStatus.valueOf(v)
}

@Dao
interface SystemDao {
    // Player Profile (Permanent Total XP)
    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    fun observePlayerProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getPlayerProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerProfile(profile: PlayerProfileEntity)

    // Stats
    @Query("SELECT * FROM player_stats")
    fun observeStats(): Flow<List<PlayerStatEntity>>

    @Query("SELECT * FROM player_stats WHERE statType = :type LIMIT 1")
    suspend fun getStat(type: StatType): PlayerStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStat(stat: PlayerStatEntity)

    // Skills
    @Query("SELECT * FROM skills ORDER BY name ASC")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE id = :id LIMIT 1")
    suspend fun getSkillById(id: Long): SkillEntity?

    @Insert
    suspend fun insertSkill(skill: SkillEntity): Long

    @Update
    suspend fun updateSkill(skill: SkillEntity)

    @Delete
    suspend fun deleteSkill(skill: SkillEntity)

    @Query("SELECT COUNT(*) FROM missions WHERE skillId = :skillId")
    suspend fun countMissionsForSkill(skillId: Long): Int

    // Quests
    @Transaction
    @Query("SELECT * FROM quests ORDER BY createdAtEpochMs DESC")
    fun observeQuestsWithMissions(): Flow<List<QuestWithMissions>>

    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1")
    suspend fun getQuestById(id: Long): QuestEntity?

    @Insert
    suspend fun insertQuest(quest: QuestEntity): Long

    @Update
    suspend fun updateQuest(quest: QuestEntity)

    @Delete
    suspend fun deleteQuest(quest: QuestEntity)

    // Missions
    @Query("SELECT * FROM missions")
    fun observeAllMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE questId = :questId")
    suspend fun getMissionsForQuest(questId: Long): List<MissionEntity>

    @Query("SELECT * FROM missions WHERE id = :id LIMIT 1")
    suspend fun getMissionById(id: Long): MissionEntity?

    @Insert
    suspend fun insertMission(mission: MissionEntity): Long

    @Update
    suspend fun updateMission(mission: MissionEntity)

    @Delete
    suspend fun deleteMission(mission: MissionEntity)

    // Atomic Mission Completion
    @Transaction
    suspend fun completeMissionAtomic(missionId: Long, nowMs: Long = System.currentTimeMillis()) {
        val mission = getMissionById(missionId) ?: return
        if (mission.isCompleted) return

        // 1. Stop Mission Stopwatch & calculate final active time
        val finalActiveMs = mission.currentActiveMs(nowMs)
        val completedMission = mission.copy(
            accumulatedActiveMs = finalActiveMs,
            runningSinceEpochMs = null,
            isCompleted = true,
            completedAtEpochMs = nowMs
        )
        updateMission(completedMission)

        // 2. Permanently bank Total Player XP (survives Quest deletion)
        val currentProfile = getPlayerProfile() ?: PlayerProfileEntity(id = 1, totalXp = 0L)
        upsertPlayerProfile(
            currentProfile.copy(totalXp = currentProfile.totalXp + mission.xpReward.toLong())
        )

        // 3. Add active practice time to the related Skill
        val skill = getSkillById(mission.skillId)
        if (skill != null) {
            updateSkill(skill.copy(totalPracticeMs = skill.totalPracticeMs + finalActiveMs))
        }

        // 4. Award Stat XP and auto-convert to Stat Points
        val currentStat = getStat(mission.affectedStat) ?: PlayerStatEntity(mission.affectedStat, 0, 0L)
        val statResult = ProgressionRules.applyStatXp(
            currentStatValue = currentStat.value,
            currentAccumulatedXp = currentStat.accumulatedXp,
            gainedXp = mission.xpReward.toLong()
        )
        upsertStat(
            currentStat.copy(
                value = statResult.newStatValue,
                accumulatedXp = statResult.remainingStatXp
            )
        )

        // 5. Auto-complete parent Quest if all its Missions are now completed
        val quest = getQuestById(mission.questId)
        val siblingMissions = getMissionsForQuest(mission.questId)
        if (quest != null && siblingMissions.isNotEmpty() && siblingMissions.all { it.isCompleted }) {
            val finalQuestElapsed = quest.currentElapsedMs(nowMs)
            updateQuest(
                quest.copy(
                    status = QuestStatus.COMPLETED,
                    accumulatedElapsedMs = finalQuestElapsed,
                    runningSinceEpochMs = null,
                    completedAtEpochMs = nowMs
                )
            )
        }
    }

    @Transaction
    suspend fun deleteMissionAndCheckQuest(mission: MissionEntity, nowMs: Long = System.currentTimeMillis()) {
        if (mission.isCompleted) return
        deleteMission(mission)

        val quest = getQuestById(mission.questId)
        val remaining = getMissionsForQuest(mission.questId)
        if (quest != null && quest.status != QuestStatus.COMPLETED && remaining.isNotEmpty() && remaining.all { it.isCompleted }) {
            updateQuest(
                quest.copy(
                    status = QuestStatus.COMPLETED,
                    accumulatedElapsedMs = quest.currentElapsedMs(nowMs),
                    runningSinceEpochMs = null,
                    completedAtEpochMs = nowMs
                )
            )
        }
    }
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        PlayerStatEntity::class,
        SkillEntity::class,
        QuestEntity::class,
        MissionEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(SystemConverters::class)
abstract class SystemDatabase : RoomDatabase() {
    abstract fun systemDao(): SystemDao

    companion object {
        @Volatile
        private var INSTANCE: SystemDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN playerName TEXT NOT NULL DEFAULT 'Player'")
            }
        }

        fun getInstance(context: Context): SystemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SystemDatabase::class.java,
                    "solo_leveling_system.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}