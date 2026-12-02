package com.aistudio.feslibrary.data.util

import com.aistudio.feslibrary.data.model.CourseGradeEntry
import com.aistudio.feslibrary.data.model.GradeScaleEntry
import kotlin.math.roundToInt

object GradingUtils {

    val SUST_GRADE_SCALE: List<GradeScaleEntry> = listOf(
        GradeScaleEntry("A+", 4.00, "80% and above"),
        GradeScaleEntry("A", 3.75, "75% to <80%"),
        GradeScaleEntry("A-", 3.50, "70% to <75%"),
        GradeScaleEntry("B+", 3.25, "65% to <70%"),
        GradeScaleEntry("B", 3.00, "60% to <65%"),
        GradeScaleEntry("B-", 2.75, "55% to <60%"),
        GradeScaleEntry("C+", 2.50, "50% to <55%"),
        GradeScaleEntry("C", 2.25, "45% to <50%"),
        GradeScaleEntry("D", 2.00, "40% to <45%"),
        GradeScaleEntry("F", 0.00, "Less than 40%")
    )

    data class GpaResult(
        val gpa: Double,
        val totalCredits: Double,
        val earnedCredits: Double
    )

    fun calculateGpa(entries: List<CourseGradeEntry>): GpaResult {
        var totalPoints = 0.0
        var totalCredits = 0.0
        var earnedCredits = 0.0

        for (entry in entries) {
            val scale = SUST_GRADE_SCALE.find { it.letter == entry.letterGrade }
            val point = scale?.gradePoint ?: 0.0
            val credits = entry.credits.coerceAtLeast(0.0)

            totalCredits += credits
            if (point > 0.0) {
                earnedCredits += credits
            }
            totalPoints += point * credits
        }

        val gpa = if (totalCredits > 0.0) {
            ((totalPoints / totalCredits) * 100.0).roundToInt() / 100.0
        } else {
            0.0
        }

        return GpaResult(
            gpa = gpa,
            totalCredits = (totalCredits * 100.0).roundToInt() / 100.0,
            earnedCredits = (earnedCredits * 100.0).roundToInt() / 100.0
        )
    }

    fun calculateRequiredGpa(
        currentCgpa: Double?,
        completedCredits: Double?,
        upcomingCredits: Double?,
        targetCgpa: Double?
    ): Double? {
        if (currentCgpa == null || completedCredits == null || upcomingCredits == null || targetCgpa == null) {
            return null
        }
        if (upcomingCredits <= 0.0 || completedCredits < 0.0) return null
        val currentPoints = currentCgpa * completedCredits
        val totalTargetPoints = targetCgpa * (completedCredits + upcomingCredits)
        val neededPoints = totalTargetPoints - currentPoints
        val req = neededPoints / upcomingCredits
        return (req * 100.0).roundToInt() / 100.0
    }
}
