package com.aistudio.feslibrary.data.util

import com.aistudio.feslibrary.data.model.Course
import com.aistudio.feslibrary.data.model.RoutineSlot

object ScheduleParser {

    private val banglaDigits = listOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val banglaWeekdays = listOf(
        "বৃহস্পতিবার" to "Thursday",
        "বৃহস্পতি" to "Thursday",
        "রবিবার" to "Sunday",
        "রবি" to "Sunday",
        "সোমবার" to "Monday",
        "সোম" to "Monday",
        "মঙ্গলবার" to "Tuesday",
        "মঙ্গল" to "Tuesday",
        "বুধবার" to "Wednesday",
        "বুধ" to "Wednesday",
        "শুক্রবার" to "Friday",
        "শুক্র" to "Friday",
        "শনিবার" to "Saturday",
        "শনি" to "Saturday"
    )

    private val dayRegex = Regex(
        """\b(Sunday|Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sun|Mon|Tue|Wed|Thu|Fri|Sat)\b""",
        RegexOption.IGNORE_CASE
    )
    private val timeRangeRegex = Regex(
        """(\d{1,2}[:.]\d{2}\s*(?:AM|PM)?\s*[-–to]+\s*\d{1,2}[:.]\d{2}\s*(?:AM|PM)?)""",
        RegexOption.IGNORE_CASE
    )
    private val courseCodeRegex = Regex("""\b([A-Z]{2,4}\s*[-–]?\s*\d{3,8}[A-Z]?)\b""")
    private val roomRegex = Regex("""\b(Room\s*\d+|Lab\s*\d*|Seminar\s*Room\s*\d*|Arboretum|Building\s*[A-Z])\b""", RegexOption.IGNORE_CASE)

    fun normalizeBanglaText(text: String): String {
        var result = text
        banglaDigits.forEachIndexed { idx, ch ->
            result = result.replace(ch, ('0' + idx))
        }
        for ((bn, en) in banglaWeekdays) {
            result = result.replace(bn, en)
        }
        return result
    }

    fun normalizeDayName(raw: String): String {
        val clean = raw.trim().lowercase()
        return when {
            clean.startsWith("sun") -> "Sunday"
            clean.startsWith("mon") -> "Monday"
            clean.startsWith("tue") -> "Tuesday"
            clean.startsWith("wed") -> "Wednesday"
            clean.startsWith("thu") -> "Thursday"
            clean.startsWith("fri") -> "Friday"
            clean.startsWith("sat") -> "Saturday"
            else -> "Sunday"
        }
    }

    fun parseRoutineText(rawText: String, knownCourses: List<Course>): List<RoutineSlot> {
        val normalized = normalizeBanglaText(rawText)
        val lines = normalized.lines().map { it.trim() }.filter { it.isNotBlank() }
        var currentDay = "Sunday"
        val slots = mutableListOf<RoutineSlot>()

        for ((index, line) in lines.withIndex()) {
            val dayMatch = dayRegex.find(line)
            if (dayMatch != null) {
                currentDay = normalizeDayName(dayMatch.value)
            }

            val timeMatch = timeRangeRegex.find(line)
            val codeMatch = courseCodeRegex.find(line)

            if (timeMatch != null || codeMatch != null) {
                val rawCode = codeMatch?.value?.replace(Regex("""\s+"""), " ")?.trim() ?: "FES"
                val matchedCourse = knownCourses.find {
                    it.code.equals(rawCode, ignoreCase = true) ||
                        it.shortCode.equals(rawCode, ignoreCase = true)
                }
                val timeStr = timeMatch?.value?.replace('.', ':')?.trim() ?: "09:00 - 10:30"
                val roomStr = roomRegex.find(line)?.value?.trim() ?: "Academic Building E"
                val isLab = line.contains("lab", ignoreCase = true) ||
                    line.contains("practical", ignoreCase = true) ||
                    line.contains("field", ignoreCase = true) ||
                    matchedCourse?.courseType == "Sessional"

                val title = matchedCourse?.title ?: line
                    .replace(dayMatch?.value ?: "", "")
                    .replace(timeMatch?.value ?: "", "")
                    .replace(codeMatch?.value ?: "", "")
                    .replace(roomStr, "")
                    .trim(' ', '-', '|', ',', ':')
                    .ifBlank { "Departmental Class" }

                slots.add(
                    RoutineSlot(
                        id = "parsed-${System.currentTimeMillis()}-$index",
                        day = currentDay,
                        time = timeStr,
                        courseCode = matchedCourse?.code ?: rawCode,
                        courseTitle = title,
                        room = roomStr,
                        teacher = "Course Instructor · FES",
                        type = if (isLab) "lab" else "class",
                        isLab = isLab,
                        recurrence = "weekly",
                        confidence = if (matchedCourse != null && timeMatch != null) "high" else "medium"
                    )
                )
            }
        }

        return slots
    }
}
