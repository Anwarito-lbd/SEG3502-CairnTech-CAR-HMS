package seg3102.carhms.domain.member.valueobjects

import seg3102.carhms.domain.trail.valueobjects.DifficultyLevel

enum class SkillLevel(val rank: Int) {
    BEGINNER(1),
    INTERMEDIATE(2),
    ADVANCED(3),
    EXPERT(4);

    fun canAttempt(difficulty: DifficultyLevel): Boolean = difficulty.rank <= this.rank + 1

    fun canLead(difficulty: DifficultyLevel): Boolean = this.rank >= difficulty.rank

    fun toDifficultyLevel(): DifficultyLevel = DifficultyLevel.valueOf(this.name)
}
