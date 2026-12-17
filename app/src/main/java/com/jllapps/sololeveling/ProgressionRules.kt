package com.jllapps.sololeveling

import kotlin.math.floor
import kotlin.math.pow

enum class StatType(val displayName: String, val shortCode: String) {
    STRENGTH("Strength", "STR"),
    AGILITY("Agility", "AGI"),
    PERCEPTION("Perception", "PER"),
    VITALITY("Vitality", "VIT"),
    INTELLIGENCE("Intelligence", "INT")
}

enum class Difficulty(val label: String, val minXp: Int, val maxXp: Int, val defaultXp: Int) {
    EASY("Easy", 10, 25, 15),
    MEDIUM("Medium", 25, 50, 35),
    HARD("Hard", 50, 100, 75)
}

// Used ONLY for individual Skills (Practice Hours)
data class SkillTier(
    val level: Int,
    val title: String,
    val minHours: Double,
    val maxHours: Double?
)

// Used ONLY for Personal Player Rank (Player Level 1..200)
data class HunterRankInfo(
    val title: String,
    val minLevel: Int,
    val nextRankTitle: String?,
    val nextRankLevel: Int?,
    val progressFraction: Float
)

data class StatCalculationResult(
    val newStatValue: Int,
    val remainingStatXp: Long,
    val nextPointCost: Long
)

data class PlayerLevelInfo(
    val level: Int,
    val currentLevelFloorXp: Long,
    val nextLevelRequiredXp: Long,
    val progressFraction: Float
)

object ProgressionRules {

    // 1. Skill Mastery Thresholds (Skills ONLY — Practice Hours)
    val SKILL_TIERS = listOf(
        SkillTier(1, "Beginner", 0.0, 100.0),
        SkillTier(2, "Novice", 100.0, 300.0),
        SkillTier(3, "Advanced Beginner", 300.0, 600.0),
        SkillTier(4, "Competent", 600.0, 1000.0),
        SkillTier(5, "Intermediate", 1000.0, 1500.0),
        SkillTier(6, "Upper Intermediate", 1500.0, 2500.0),
        SkillTier(7, "Advanced", 2500.0, 4000.0),
        SkillTier(8, "Expert", 4000.0, 6000.0),
        SkillTier(9, "Master", 6000.0, 8000.0),
        SkillTier(10, "Grandmaster", 8000.0, null)
    )

    fun getSkillTier(practiceHours: Double): SkillTier {
        return SKILL_TIERS.lastOrNull { practiceHours >= it.minHours } ?: SKILL_TIERS.first()
    }

    fun getSkillTierProgress(practiceHours: Double): Float {
        val tier = getSkillTier(practiceHours)
        val upper = tier.maxHours ?: return 1.0f
        val span = upper - tier.minHours
        if (span <= 0) return 1.0f
        return ((practiceHours - tier.minHours) / span).toFloat().coerceIn(0f, 1f)
    }

    // 2. Personal Player Rank Thresholds (Based on Player Level 1–200)
    private val PERSONAL_RANK_MILESTONES = listOf(
        1 to "E-Rank",
        30 to "D-Rank",
        60 to "C-Rank",
        90 to "B-Rank",
        120 to "A-Rank",
        150 to "S-Rank",
        175 to "National Level",
        190 to "Monarch"
    )

    fun getPersonalRankInfo(playerLevel: Int): HunterRankInfo {
        val currentIdx = PERSONAL_RANK_MILESTONES.indexOfLast { playerLevel >= it.first }.coerceAtLeast(0)
        val (minLv, title) = PERSONAL_RANK_MILESTONES[currentIdx]
        val nextMilestone = PERSONAL_RANK_MILESTONES.getOrNull(currentIdx + 1)

        return if (nextMilestone != null) {
            val (nextLv, nextTitle) = nextMilestone
            val span = (nextLv - minLv).coerceAtLeast(1)
            val fraction = ((playerLevel - minLv).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            HunterRankInfo(
                title = title,
                minLevel = minLv,
                nextRankTitle = nextTitle,
                nextRankLevel = nextLv,
                progressFraction = fraction
            )
        } else {
            HunterRankInfo(
                title = title,
                minLevel = minLv,
                nextRankTitle = null,
                nextRankLevel = null,
                progressFraction = 1.0f
            )
        }
    }

    // 3. HP & MP Formulas (Profile Screen)
    // HP = 100 + 0.865556 * V^2
    fun calculateMaxHp(vitality: Int): Int {
        val v = vitality.toDouble()
        return floor(100.0 + 0.865556 * v * v).toInt()
    }

    // MP = 10 + 1.444333 * I^2
    fun calculateMaxMp(intelligence: Int): Int {
        val i = intelligence.toDouble()
        return floor(10.0 + 1.444333 * i * i).toInt()
    }

    // 4. Stat Point Cost Formula: Cost(S) = 100 + 25 * floor(S / 5)
    fun getNextStatPointCost(currentStatValue: Int): Long {
        return 100L + 25L * (currentStatValue / 5)
    }

    fun applyStatXp(
        currentStatValue: Int,
        currentAccumulatedXp: Long,
        gainedXp: Long
    ): StatCalculationResult {
        var statVal = currentStatValue
        var xpPool = currentAccumulatedXp + gainedXp
        var cost = getNextStatPointCost(statVal)

        while (xpPool >= cost) {
            xpPool -= cost
            statVal += 1
            cost = getNextStatPointCost(statVal)
        }
        return StatCalculationResult(
            newStatValue = statVal,
            remainingStatXp = xpPool,
            nextPointCost = cost
        )
    }

    // 5. Player Level Progression: floor(1000 * (L - 1)^1.55)
    fun xpRequiredForLevel(targetLevel: Int): Long {
        if (targetLevel <= 1) return 0L
        val index = targetLevel - 1
        return floor(1000.0 * index.toDouble().pow(1.55)).toLong()
    }

    fun getPlayerLevelInfo(totalXp: Long): PlayerLevelInfo {
        var level = 1
        while (totalXp >= xpRequiredForLevel(level + 1)) {
            level++
        }
        val floorXp = xpRequiredForLevel(level)
        val nextXp = xpRequiredForLevel(level + 1)
        val fraction = if (nextXp > floorXp) {
            ((totalXp - floorXp).toFloat() / (nextXp - floorXp).toFloat()).coerceIn(0f, 1f)
        } else 1f

        return PlayerLevelInfo(
            level = level,
            currentLevelFloorXp = floorXp,
            nextLevelRequiredXp = nextXp,
            progressFraction = fraction
        )
    }
}