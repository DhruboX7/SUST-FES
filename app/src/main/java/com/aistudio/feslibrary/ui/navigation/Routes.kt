package com.aistudio.feslibrary.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Catalog : AppRoute
    @Serializable data object ExamBank : AppRoute
    @Serializable data object Syllabus : AppRoute
    @Serializable data object Progress : AppRoute
    @Serializable data object Notices : AppRoute
    @Serializable data object Coverpage : AppRoute
    @Serializable data object BatchFund : AppRoute
    @Serializable data object Cgpa : AppRoute
    @Serializable data object Species : AppRoute
    @Serializable data object Gallery : AppRoute
    @Serializable data object Theses : AppRoute
    @Serializable data object Faculty : AppRoute
    @Serializable data object Bookmarks : AppRoute
    @Serializable data object Contribute : AppRoute
    @Serializable data object About : AppRoute
    @Serializable data object Manage : AppRoute
    @Serializable data class CourseDetail(val courseId: String) : AppRoute
}
