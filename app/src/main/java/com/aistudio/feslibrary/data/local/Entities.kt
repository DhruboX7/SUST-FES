package com.aistudio.feslibrary.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "resources")
data class ResourceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseCode: String,
    val courseTitle: String,
    val year: String,
    val semester: String,
    val category: String,
    val driveUrl: String,
    val fileId: String,
    val fileType: String,
    val previewUrl: String,
    val downloadUrl: String,
    val sessionYear: String?,
    val authorOrTeacher: String?,
    val description: String?,
    val fileSize: String?,
    val examTerm: String?,
    val isFeatured: Boolean,
    val createdAt: String
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val resourceId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: String,
    val body: String,
    val imageUrl: String?,
    val attachmentUrl: String?,
    val link: String?,
    val pinned: Boolean,
    val tagsJson: String
)

@Entity(tableName = "species")
data class SpeciesEntity(
    @PrimaryKey val id: String,
    val scientificName: String,
    val commonName: String,
    val banglaName: String,
    val family: String,
    val payloadJson: String
)

@Entity(tableName = "gallery")
data class GalleryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val caption: String,
    val location: String,
    val year: String,
    val category: String,
    val imageUrl: String,
    val photographer: String?
)

@Entity(tableName = "student_photos")
data class StudentPhotoEntity(
    @PrimaryKey val id: String,
    val studentName: String,
    val studentBatch: String?,
    val studentRegNo: String?,
    val title: String,
    val caption: String,
    val location: String,
    val date: String,
    val imageUrl: String,
    val treeSpeciesId: String?,
    val speciesScientificName: String?,
    val status: String,
    val submittedAt: String
)

@Entity(tableName = "theses")
data class ThesisEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val supervisor: String,
    val degree: String,
    val year: String,
    val researchArea: String,
    val abstractText: String,
    val driveUrl: String?
)

@Entity(tableName = "quick_links")
data class QuickLinkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val category: String,
    val description: String?
)

@Entity(tableName = "batch_funds")
data class BatchFundEntity(
    @PrimaryKey val id: String,
    val batchName: String,
    val treasurerName: String,
    val treasurerContact: String?,
    val openingBalance: Double,
    val transactionsJson: String,
    val notes: String?,
    val updatedAt: String
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String, // e.g. "1-1"
    val year: Int,
    val semester: Int,
    val scheduleJson: String
)

@Entity(tableName = "contribution_requests")
data class ContributionRequestEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val title: String,
    val contributorName: String,
    val contributorBatch: String?,
    val contributorContact: String?,
    val summary: String,
    val payloadJson: String,
    val status: String,
    val submittedAt: String,
    val reviewedAt: String?,
    val reviewNote: String?
)
