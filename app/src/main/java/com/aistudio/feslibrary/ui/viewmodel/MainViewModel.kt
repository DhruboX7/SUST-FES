package com.aistudio.feslibrary.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.feslibrary.data.model.*
import com.aistudio.feslibrary.data.repository.FesRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.Instant

class MainViewModel(
    private val repository: FesRepository
) : ViewModel() {

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _faculty = MutableStateFlow<List<OfficialFaculty>>(emptyList())
    val faculty: StateFlow<List<OfficialFaculty>> = _faculty.asStateFlow()

    val isDarkMode: StateFlow<Boolean> = repository.preferences.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val language: StateFlow<String> = repository.preferences.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    val resources: StateFlow<List<ResourceItem>> = repository.resources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkIds: StateFlow<Set<String>> = repository.bookmarkIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val notices: StateFlow<List<NoticeItem>> = repository.notices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val species: StateFlow<List<TreeSpecies>> = repository.species
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gallery: StateFlow<List<GalleryItem>> = repository.gallery
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentPhotos: StateFlow<List<StudentPhotoItem>> = repository.studentPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val theses: StateFlow<List<ThesisItem>> = repository.theses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickLinks: StateFlow<List<QuickLinkItem>> = repository.quickLinks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batchFunds: StateFlow<List<BatchFundRecord>> = repository.batchFunds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<YearRoutine>> = repository.routines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contributionRequests: StateFlow<List<ContributionRequest>> = repository.contributionRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syllabusProgress: StateFlow<SyllabusProgress> = repository.preferences.syllabusProgressJson
        .map { raw ->
            if (raw.isNullOrBlank()) SyllabusProgress()
            else runCatching { repository.json.decodeFromString<SyllabusProgress>(raw) }.getOrElse { SyllabusProgress() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyllabusProgress())

    val cgpaEntries: StateFlow<List<CourseGradeEntry>> = combine(
        repository.preferences.cgpaEntriesJson,
        _courses
    ) { raw, allCourses ->
        if (!raw.isNullOrBlank()) {
            runCatching { repository.json.decodeFromString<List<CourseGradeEntry>>(raw) }.getOrNull()
        } else null
    }.map { saved ->
        saved ?: _courses.value.filter { it.year == "1" && it.semester == "1" }.map {
            CourseGradeEntry("cgpa-${it.code}", it.code, it.title, it.credits, "A")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coverFormData: StateFlow<CoverFormData> = repository.preferences.coverDraftJson
        .map { raw ->
            if (raw.isNullOrBlank()) CoverFormData()
            else runCatching { repository.json.decodeFromString<CoverFormData>(raw) }.getOrElse { CoverFormData() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CoverFormData())

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _courses.value = repository.loadBundledCourses()
            _faculty.value = repository.loadBundledFaculty()
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.preferences.setDarkMode(!isDarkMode.value)
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            repository.preferences.setLanguage(if (language.value == "en") "bn" else "en")
        }
    }

    fun toggleBookmark(resourceId: String) {
        viewModelScope.launch { repository.toggleBookmark(resourceId) }
    }

    // Syllabus Progress actions
    fun toggleCourseCompletion(course: Course) {
        viewModelScope.launch {
            val current = syllabusProgress.value
            val isDone = current.completedCourseIds.contains(course.id)
            val newIds = if (isDone) current.completedCourseIds - course.id else current.completedCourseIds + course.id
            val newTopics = current.completedTopicKeys.toMutableMap()
            if (isDone) {
                newTopics.remove(course.id)
            } else if (course.contents.isNotEmpty()) {
                newTopics[course.id] = course.contents.indices.toList()
            }
            val updated = SyllabusProgress(newIds, newTopics, Instant.now().toString())
            repository.preferences.saveSyllabusProgressJson(repository.json.encodeToString(updated))
        }
    }

    fun toggleTopicCompletion(course: Course, topicIndex: Int) {
        viewModelScope.launch {
            val current = syllabusProgress.value
            val existing = current.completedTopicKeys[course.id].orEmpty()
            val updatedList = if (existing.contains(topicIndex)) existing - topicIndex else existing + topicIndex
            val newTopics = current.completedTopicKeys.toMutableMap()
            newTopics[course.id] = updatedList
            val newIds = current.completedCourseIds.toMutableList()
            if (course.contents.isNotEmpty() && updatedList.size == course.contents.size) {
                if (!newIds.contains(course.id)) newIds.add(course.id)
            } else {
                newIds.remove(course.id)
            }
            val updated = SyllabusProgress(newIds, newTopics, Instant.now().toString())
            repository.preferences.saveSyllabusProgressJson(repository.json.encodeToString(updated))
        }
    }

    fun resetSyllabusProgress() {
        viewModelScope.launch {
            val empty = SyllabusProgress(emptyList(), emptyMap(), Instant.now().toString())
            repository.preferences.saveSyllabusProgressJson(repository.json.encodeToString(empty))
        }
    }

    // CGPA actions
    fun saveCgpaEntries(entries: List<CourseGradeEntry>) {
        viewModelScope.launch {
            repository.preferences.saveCgpaEntriesJson(repository.json.encodeToString(entries))
        }
    }

    // Coverpage actions
    fun saveCoverDraft(data: CoverFormData) {
        viewModelScope.launch {
            repository.preferences.saveCoverDraftJson(repository.json.encodeToString(data))
        }
    }

    fun saveStudentProfilePreset(data: CoverFormData) {
        viewModelScope.launch {
            repository.preferences.saveCoverProfileJson(repository.json.encodeToString(data))
        }
    }

    suspend fun loadStudentProfilePreset(): CoverFormData? {
        val raw = repository.preferences.coverProfileJson.first()
        return if (raw.isNullOrBlank()) null
        else runCatching { repository.json.decodeFromString<CoverFormData>(raw) }.getOrNull()
    }

    // Student Photo & Contribution submissions
    fun submitStudentPhoto(photo: StudentPhotoItem) {
        viewModelScope.launch {
            val req = ContributionRequest(
                id = "contrib-${System.currentTimeMillis()}",
                entityType = "student_photo",
                title = photo.title,
                contributorName = photo.studentName,
                contributorBatch = photo.studentBatch,
                summary = "${photo.speciesScientificName ?: "Field observation"} · ${photo.location}",
                payloadJson = repository.json.encodeToString(photo),
                status = "pending",
                submittedAt = Instant.now().toString()
            )
            repository.submitContribution(req)
        }
    }

    fun submitContribution(request: ContributionRequest) {
        viewModelScope.launch { repository.submitContribution(request) }
    }

    // Admin actions
    suspend fun verifyPin(pin: String): Boolean {
        val ok = repository.preferences.verifyAdminPin(pin)
        if (ok) _isAdminUnlocked.value = true
        return ok
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    fun changeAdminPin(newPin: String) {
        viewModelScope.launch { repository.preferences.setAdminPin(newPin.trim()) }
    }

    fun approveContribution(req: ContributionRequest, note: String?) {
        viewModelScope.launch { repository.approveContribution(req, note) }
    }

    fun rejectContribution(req: ContributionRequest, note: String?) {
        viewModelScope.launch { repository.rejectContribution(req, note) }
    }

    fun deleteContribution(id: String) {
        viewModelScope.launch { repository.deleteContribution(id) }
    }

    fun upsertResource(item: ResourceItem) = viewModelScope.launch { repository.upsertResource(item) }
    fun deleteResource(id: String) = viewModelScope.launch { repository.deleteResource(id) }

    fun upsertNotice(item: NoticeItem) = viewModelScope.launch { repository.upsertNotice(item) }
    fun deleteNotice(id: String) = viewModelScope.launch { repository.deleteNotice(id) }

    fun upsertSpecies(item: TreeSpecies) = viewModelScope.launch { repository.upsertSpecies(item) }
    fun deleteSpecies(id: String) = viewModelScope.launch { repository.deleteSpecies(id) }

    fun upsertGalleryItem(item: GalleryItem) = viewModelScope.launch { repository.upsertGalleryItem(item) }
    fun deleteGalleryItem(id: String) = viewModelScope.launch { repository.deleteGalleryItem(id) }

    fun upsertStudentPhoto(item: StudentPhotoItem) = viewModelScope.launch { repository.upsertStudentPhoto(item) }
    fun deleteStudentPhoto(id: String) = viewModelScope.launch { repository.deleteStudentPhoto(id) }

    fun upsertThesis(item: ThesisItem) = viewModelScope.launch { repository.upsertThesis(item) }
    fun deleteThesis(id: String) = viewModelScope.launch { repository.deleteThesis(id) }

    fun upsertQuickLink(item: QuickLinkItem) = viewModelScope.launch { repository.upsertQuickLink(item) }
    fun deleteQuickLink(id: String) = viewModelScope.launch { repository.deleteQuickLink(id) }

    fun upsertBatchFund(item: BatchFundRecord) = viewModelScope.launch { repository.upsertBatchFund(item) }
    fun deleteBatchFund(id: String) = viewModelScope.launch { repository.deleteBatchFund(id) }

    fun upsertRoutine(item: YearRoutine) = viewModelScope.launch { repository.upsertRoutine(item) }

    suspend fun exportMasterBackup(): String {
        return repository.exportBackupJson(
            resources = resources.value,
            species = species.value,
            gallery = gallery.value,
            theses = theses.value,
            notices = notices.value,
            quickLinks = quickLinks.value,
            studentPhotos = studentPhotos.value,
            contributions = contributionRequests.value,
            batchFunds = batchFunds.value,
            routines = routines.value
        )
    }

    suspend fun importMasterBackup(rawJson: String): Result<Unit> {
        return repository.importBackupJson(rawJson)
    }

    fun resetLibraryToDefaults() {
        viewModelScope.launch {
            repository.seedAllFromAssets()
        }
    }

    class Factory(
        private val repository: FesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
