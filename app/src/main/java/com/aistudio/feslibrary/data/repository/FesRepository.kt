package com.aistudio.feslibrary.data.repository

import android.content.Context
import com.aistudio.feslibrary.data.local.*
import com.aistudio.feslibrary.data.model.*
import com.aistudio.feslibrary.data.util.DriveUrlParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

class FesRepository(
    private val context: Context,
    private val dao: FesDao,
    val preferences: PreferencesStore
) {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    val resources: Flow<List<ResourceItem>> = dao.observeResources().map { list ->
        list.map { it.toModel() }
    }
    val bookmarkIds: Flow<Set<String>> = dao.observeBookmarkIds().map { it.toSet() }
    val notices: Flow<List<NoticeItem>> = dao.observeNotices().map { list ->
        list.map { it.toModel() }
    }
    val species: Flow<List<TreeSpecies>> = dao.observeSpecies().map { list ->
        list.mapNotNull { runCatching { json.decodeFromString<TreeSpecies>(it.payloadJson) }.getOrNull() }
    }
    val gallery: Flow<List<GalleryItem>> = dao.observeGallery().map { list ->
        list.map { it.toModel() }
    }
    val studentPhotos: Flow<List<StudentPhotoItem>> = dao.observeStudentPhotos().map { list ->
        list.map { it.toModel() }
    }
    val theses: Flow<List<ThesisItem>> = dao.observeTheses().map { list ->
        list.map { it.toModel() }
    }
    val quickLinks: Flow<List<QuickLinkItem>> = dao.observeQuickLinks().map { list ->
        list.map { it.toModel() }
    }
    val batchFunds: Flow<List<BatchFundRecord>> = dao.observeBatchFunds().map { list ->
        list.map { it.toModel() }
    }
    val routines: Flow<List<YearRoutine>> = dao.observeRoutines().map { list ->
        list.map { it.toModel() }
    }
    val contributionRequests: Flow<List<ContributionRequest>> = dao.observeContributionRequests().map { list ->
        list.map { it.toModel() }
    }

    suspend fun loadBundledCourses(): List<Course> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.assets.open("data/courses.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<Course>>(raw)
        }.getOrElse { emptyList() }
    }

    suspend fun loadBundledFaculty(): List<OfficialFaculty> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.assets.open("data/faculty.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<OfficialFaculty>>(raw)
        }.getOrElse { emptyList() }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (preferences.isSeeded()) return@withContext
        seedAllFromAssets()
        preferences.setSeeded(true)
    }

    suspend fun seedAllFromAssets() = withContext(Dispatchers.IO) {
        // Resources
        val sampleResources = readAssetJson<List<ResourceItem>>("data/resources.sample.json").orEmpty()
            .map { item ->
                val parsed = DriveUrlParser.parseGoogleDriveUrl(item.driveUrl)
                val fType = DriveUrlParser.guessFileType(item.driveUrl, item.category, item.fileType)
                item.copy(
                    fileId = item.fileId.ifBlank { parsed.fileId },
                    fileType = fType,
                    previewUrl = item.previewUrl.ifBlank { parsed.previewUrl },
                    downloadUrl = item.downloadUrl.ifBlank { parsed.downloadUrl }
                )
            }
        dao.clearResources()
        dao.insertResources(sampleResources.map { it.toEntity() })

        // Notices
        val sampleNotices = readAssetJson<List<NoticeItem>>("data/notices.json").orEmpty()
        dao.clearNotices()
        dao.insertNotices(sampleNotices.map { it.toEntity() })

        // Species
        val sampleSpecies = readAssetJson<List<TreeSpecies>>("data/species.json").orEmpty()
        dao.clearSpecies()
        dao.insertAllSpecies(sampleSpecies.map { it.toEntity() })

        // Gallery
        val sampleGallery = readAssetJson<List<GalleryItem>>("data/gallery.json").orEmpty()
        dao.clearGallery()
        dao.insertGalleryItems(sampleGallery.map { it.toEntity() })

        // Student Photos
        val sampleStudentPhotos = readAssetJson<List<StudentPhotoItem>>("data/student_photos.json").orEmpty()
        dao.clearStudentPhotos()
        dao.insertStudentPhotos(sampleStudentPhotos.map { it.toEntity() })

        // Theses
        val sampleTheses = readAssetJson<List<ThesisItem>>("data/theses.json").orEmpty()
        dao.clearTheses()
        dao.insertTheses(sampleTheses.map { it.toEntity() })

        // Routines
        val sampleRoutines = readAssetJson<List<YearRoutine>>("data/routine.json").orEmpty()
        dao.clearRoutines()
        dao.insertRoutines(sampleRoutines.map { it.toEntity() })

        // Quick Links
        dao.clearQuickLinks()
        dao.insertQuickLinks(defaultQuickLinks().map { it.toEntity() })

        // Batch Funds
        dao.clearBatchFunds()
        dao.insertBatchFunds(defaultBatchFunds().map { it.toEntity() })
    }

    private inline fun <reified T> readAssetJson(path: String): T? {
        return runCatching {
            val raw = context.assets.open(path).bufferedReader().use { it.readText() }
            json.decodeFromString<T>(raw)
        }.getOrNull()
    }

    // Mutations
    suspend fun toggleBookmark(resourceId: String) {
        if (dao.isBookmarked(resourceId) > 0) {
            dao.removeBookmark(resourceId)
        } else {
            dao.addBookmark(BookmarkEntity(resourceId))
        }
    }

    suspend fun upsertResource(item: ResourceItem) = dao.insertResource(item.toEntity())
    suspend fun deleteResource(id: String) = dao.deleteResourceById(id)

    suspend fun upsertNotice(item: NoticeItem) = dao.insertNotice(item.toEntity())
    suspend fun deleteNotice(id: String) = dao.deleteNoticeById(id)

    suspend fun upsertSpecies(item: TreeSpecies) = dao.insertSpecies(item.toEntity())
    suspend fun deleteSpecies(id: String) = dao.deleteSpeciesById(id)

    suspend fun upsertGalleryItem(item: GalleryItem) = dao.insertGalleryItem(item.toEntity())
    suspend fun deleteGalleryItem(id: String) = dao.deleteGalleryById(id)

    suspend fun upsertStudentPhoto(item: StudentPhotoItem) = dao.insertStudentPhoto(item.toEntity())
    suspend fun deleteStudentPhoto(id: String) = dao.deleteStudentPhotoById(id)

    suspend fun upsertThesis(item: ThesisItem) = dao.insertThesis(item.toEntity())
    suspend fun deleteThesis(id: String) = dao.deleteThesisById(id)

    suspend fun upsertQuickLink(item: QuickLinkItem) = dao.insertQuickLink(item.toEntity())
    suspend fun deleteQuickLink(id: String) = dao.deleteQuickLinkById(id)

    suspend fun upsertBatchFund(item: BatchFundRecord) = dao.insertBatchFund(item.toEntity())
    suspend fun deleteBatchFund(id: String) = dao.deleteBatchFundById(id)

    suspend fun upsertRoutine(item: YearRoutine) = dao.insertRoutine(item.toEntity())

    suspend fun submitContribution(request: ContributionRequest) {
        dao.insertContributionRequest(request.toEntity())
    }

    suspend fun approveContribution(request: ContributionRequest, reviewNote: String?) {
        val suffix = System.currentTimeMillis().toString()
        when (request.entityType) {
            "resource" -> {
                val item = runCatching { json.decodeFromString<ResourceItem>(request.payloadJson) }.getOrNull()
                if (item != null) {
                    val parsed = DriveUrlParser.parseGoogleDriveUrl(item.driveUrl)
                    upsertResource(
                        item.copy(
                            id = item.id.ifBlank { "res-$suffix" },
                            fileId = parsed.fileId,
                            fileType = DriveUrlParser.guessFileType(item.driveUrl, item.category, item.fileType),
                            previewUrl = parsed.previewUrl,
                            downloadUrl = parsed.downloadUrl,
                            createdAt = Instant.now().toString()
                        )
                    )
                }
            }
            "species" -> {
                val sp = runCatching { json.decodeFromString<TreeSpecies>(request.payloadJson) }.getOrNull()
                if (sp != null) upsertSpecies(sp.copy(id = sp.id.ifBlank { "sp-$suffix" }))
            }
            "gallery" -> {
                val gal = runCatching { json.decodeFromString<GalleryItem>(request.payloadJson) }.getOrNull()
                if (gal != null) upsertGalleryItem(gal.copy(id = gal.id.ifBlank { "gal-$suffix" }))
            }
            "student_photo" -> {
                val photo = runCatching { json.decodeFromString<StudentPhotoItem>(request.payloadJson) }.getOrNull()
                if (photo != null) {
                    upsertStudentPhoto(photo.copy(id = photo.id.ifBlank { "stu-$suffix" }, status = "approved"))
                }
            }
            "thesis" -> {
                val th = runCatching { json.decodeFromString<ThesisItem>(request.payloadJson) }.getOrNull()
                if (th != null) upsertThesis(th.copy(id = th.id.ifBlank { "th-$suffix" }))
            }
            "notice" -> {
                val notice = runCatching { json.decodeFromString<NoticeItem>(request.payloadJson) }.getOrNull()
                if (notice != null) upsertNotice(notice.copy(id = notice.id.ifBlank { "notice-$suffix" }))
            }
            "quick_link" -> {
                val link = runCatching { json.decodeFromString<QuickLinkItem>(request.payloadJson) }.getOrNull()
                if (link != null) upsertQuickLink(link.copy(id = link.id.ifBlank { "link-$suffix" }))
            }
        }
        dao.insertContributionRequest(
            request.copy(
                status = "approved",
                reviewedAt = Instant.now().toString(),
                reviewNote = reviewNote?.takeIf { it.isNotBlank() }
            ).toEntity()
        )
    }

    suspend fun rejectContribution(request: ContributionRequest, reviewNote: String?) {
        dao.insertContributionRequest(
            request.copy(
                status = "rejected",
                reviewedAt = Instant.now().toString(),
                reviewNote = reviewNote?.takeIf { it.isNotBlank() }
            ).toEntity()
        )
    }

    suspend fun deleteContribution(id: String) = dao.deleteContributionRequestById(id)

    suspend fun exportBackupJson(
        resources: List<ResourceItem>,
        species: List<TreeSpecies>,
        gallery: List<GalleryItem>,
        theses: List<ThesisItem>,
        notices: List<NoticeItem>,
        quickLinks: List<QuickLinkItem>,
        studentPhotos: List<StudentPhotoItem>,
        contributions: List<ContributionRequest>,
        batchFunds: List<BatchFundRecord>,
        routines: List<YearRoutine>
    ): String {
        val backup = MasterLibraryBackup(
            exportedAt = Instant.now().toString(),
            resources = resources,
            species = species,
            gallery = gallery,
            theses = theses,
            notices = notices,
            quickLinks = quickLinks,
            studentPhotos = studentPhotos,
            contributionRequests = contributions,
            batchFunds = batchFunds,
            routines = routines
        )
        return json.encodeToString(backup)
    }

    suspend fun importBackupJson(rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = json.decodeFromString<MasterLibraryBackup>(rawJson)
            if (backup.resources.isNotEmpty()) {
                dao.clearResources()
                dao.insertResources(backup.resources.map { it.toEntity() })
            }
            if (backup.species.isNotEmpty()) {
                dao.clearSpecies()
                dao.insertAllSpecies(backup.species.map { it.toEntity() })
            }
            if (backup.gallery.isNotEmpty()) {
                dao.clearGallery()
                dao.insertGalleryItems(backup.gallery.map { it.toEntity() })
            }
            if (backup.theses.isNotEmpty()) {
                dao.clearTheses()
                dao.insertTheses(backup.theses.map { it.toEntity() })
            }
            if (backup.notices.isNotEmpty()) {
                dao.clearNotices()
                dao.insertNotices(backup.notices.map { it.toEntity() })
            }
            if (backup.quickLinks.isNotEmpty()) {
                dao.clearQuickLinks()
                dao.insertQuickLinks(backup.quickLinks.map { it.toEntity() })
            }
            if (backup.studentPhotos.isNotEmpty()) {
                dao.clearStudentPhotos()
                dao.insertStudentPhotos(backup.studentPhotos.map { it.toEntity() })
            }
            if (backup.batchFunds.isNotEmpty()) {
                dao.clearBatchFunds()
                dao.insertBatchFunds(backup.batchFunds.map { it.toEntity() })
            }
            if (backup.routines.isNotEmpty()) {
                dao.clearRoutines()
                dao.insertRoutines(backup.routines.map { it.toEntity() })
            }
        }
    }

    // Mappers
    private fun ResourceEntity.toModel() = ResourceItem(
        id, title, courseCode, courseTitle, year, semester, category, driveUrl,
        fileId, fileType, previewUrl, downloadUrl, sessionYear, authorOrTeacher,
        description, fileSize, examTerm, isFeatured, createdAt
    )

    private fun ResourceItem.toEntity() = ResourceEntity(
        id, title, courseCode, courseTitle, year, semester, category, driveUrl,
        fileId, fileType, previewUrl, downloadUrl, sessionYear, authorOrTeacher,
        description, fileSize, examTerm, isFeatured, createdAt
    )

    private fun NoticeEntity.toModel() = NoticeItem(
        id = id, title = title, date = date, body = body, imageUrl = imageUrl,
        attachmentUrl = attachmentUrl, link = link, pinned = pinned,
        tags = runCatching { json.decodeFromString<List<String>>(tagsJson) }.getOrElse { emptyList() }
    )

    private fun NoticeItem.toEntity() = NoticeEntity(
        id = id, title = title, date = date, body = body, imageUrl = imageUrl,
        attachmentUrl = attachmentUrl, link = link, pinned = pinned,
        tagsJson = json.encodeToString(tags)
    )

    private fun TreeSpecies.toEntity() = SpeciesEntity(
        id = id,
        scientificName = scientificName,
        commonName = commonName,
        banglaName = banglaName,
        family = family,
        payloadJson = json.encodeToString(this)
    )

    private fun GalleryEntity.toModel() = GalleryItem(id, title, caption, location, year, category, imageUrl, photographer)
    private fun GalleryItem.toEntity() = GalleryEntity(id, title, caption, location, year, category, imageUrl, photographer)

    private fun StudentPhotoEntity.toModel() = StudentPhotoItem(
        id, studentName, studentBatch, studentRegNo, title, caption, location, date,
        imageUrl, treeSpeciesId, speciesScientificName, status, submittedAt
    )

    private fun StudentPhotoItem.toEntity() = StudentPhotoEntity(
        id, studentName, studentBatch, studentRegNo, title, caption, location, date,
        imageUrl, treeSpeciesId, speciesScientificName, status, submittedAt
    )

    private fun ThesisEntity.toModel() = ThesisItem(id, title, author, supervisor, degree, year, researchArea, abstractText, driveUrl)
    private fun ThesisItem.toEntity() = ThesisEntity(id, title, author, supervisor, degree, year, researchArea, abstract, driveUrl)

    private fun QuickLinkEntity.toModel() = QuickLinkItem(id, title, url, category, description)
    private fun QuickLinkItem.toEntity() = QuickLinkEntity(id, title, url, category, description)

    private fun BatchFundEntity.toModel() = BatchFundRecord(
        id = id, batchName = batchName, treasurerName = treasurerName, treasurerContact = treasurerContact,
        openingBalance = openingBalance,
        transactions = runCatching { json.decodeFromString<List<BatchFundTransaction>>(transactionsJson) }.getOrElse { emptyList() },
        notes = notes, updatedAt = updatedAt
    )

    private fun BatchFundRecord.toEntity() = BatchFundEntity(
        id = id, batchName = batchName, treasurerName = treasurerName, treasurerContact = treasurerContact,
        openingBalance = openingBalance, transactionsJson = json.encodeToString(transactions),
        notes = notes, updatedAt = updatedAt
    )

    private fun RoutineEntity.toModel() = YearRoutine(
        year = year, semester = semester,
        schedule = runCatching { json.decodeFromString<List<RoutineSlot>>(scheduleJson) }.getOrElse { emptyList() }
    )

    private fun YearRoutine.toEntity() = RoutineEntity(
        id = "${year}-${semester}", year = year, semester = semester, scheduleJson = json.encodeToString(schedule)
    )

    private fun ContributionRequestEntity.toModel() = ContributionRequest(
        id, entityType, title, contributorName, contributorBatch, contributorContact,
        summary, payloadJson, status, submittedAt, reviewedAt, reviewNote
    )

    private fun ContributionRequest.toEntity() = ContributionRequestEntity(
        id, entityType, title, contributorName, contributorBatch, contributorContact,
        summary, payloadJson, status, submittedAt, reviewedAt, reviewNote
    )

    companion object {
        fun defaultQuickLinks(): List<QuickLinkItem> = listOf(
            QuickLinkItem("link-1", "SUST Official Portal", "https://www.sust.edu", "portal", "Main Shahjalal University of Science and Technology portal"),
            QuickLinkItem("link-2", "Department of FES Homepage", "https://www.sust.edu/d/fes", "portal", "Official department directory, notice board, and faculty profiles"),
            QuickLinkItem("link-3", "B.Sc. Forestry OBE Curriculum (142p PDF)", "asset://docs/Final_BSc_Curriculum-2025-2026_9f635d9c.pdf", "syllabus", "Outcome-based education curriculum approved for session 2025-2026"),
            QuickLinkItem("link-4", "Department Google Drive Archive", "https://drive.google.com", "drive", "Cloud archive storing course materials, slides, and previous year papers"),
            QuickLinkItem("link-5", "SUST Central Library Repository", "https://elibrary.sust.edu", "general", "Access to subscribed research journals and repositories")
        )

        fun defaultBatchFunds(): List<BatchFundRecord> = listOf(
            BatchFundRecord(
                id = "batch-fes-28",
                batchName = "FES28 (2025-26)",
                treasurerName = "Treasurer (Update in Manage)",
                treasurerContact = "FES28 Treasurer · Session 2025-26",
                openingBalance = 4500.0,
                notes = "Official FES28 batch treasury ledger (Session 2025-26) for semester collections, lab printing, and field tour expenses.",
                updatedAt = "2026-11-24T00:00:00.000Z",
                transactions = listOf(
                    BatchFundTransaction("bf-tx-1", "collection", "FES28 Semester Subscription Collection (36 Members × ৳300)", "Contribution", 10800.0, "2026-10-12", "FES28 Treasurer", "Collected for 2025-26 semester practicals"),
                    BatchFundTransaction("bf-tx-2", "expense", "Dendrology Lab Manual & Herbarium Sheets Printing", "Printing & Notes", 2450.0, "2026-10-19", "FES28 Treasurer", "FES28 batch-wide copy set"),
                    BatchFundTransaction("bf-tx-3", "expense", "Khadimnagar Field Excursion Refreshments & Banner", "Field Tour", 4200.0, "2026-11-04", "FES28 Treasurer", "Transport coordination & drinking water")
                )
            ),
            BatchFundRecord(
                id = "batch-fes-27",
                batchName = "FES27 (2024-25)",
                treasurerName = "Treasurer (Update in Manage)",
                treasurerContact = "FES27 Treasurer · Session 2024-25",
                openingBalance = 6200.0,
                notes = "Shared batch fund ledger for field surveys, workshops, and departmental events.",
                updatedAt = "2026-11-24T00:00:00.000Z",
                transactions = listOf(
                    BatchFundTransaction("bf-27-tx-1", "collection", "Annual Batch Fund Deposit", "Contribution", 8500.0, "2026-09-25", "FES27 Treasurer"),
                    BatchFundTransaction("bf-27-tx-2", "expense", "Soil Science Practical Reagents & Containers", "Equipment", 3100.0, "2026-10-28", "FES27 Treasurer")
                )
            )
        )
    }
}
