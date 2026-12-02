package com.aistudio.feslibrary.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String {
        return if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonPrimitive) element.content else element.toString()
        } else {
            decoder.decodeString()
        }
    }
}

@Serializable
data class Course(
    val id: String = "",
    val code: String = "",
    val shortCode: String = "",
    val title: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val year: String = "1", // "1", "2", "3", "4", "msc", "general"
    @Serializable(with = FlexibleStringSerializer::class)
    val semester: String = "1", // "1", "2", "both", "all"
    val credits: Double = 0.0,
    val description: String = "",
    val category: String = "core",
    val courseType: String = "Theory",
    val hoursTheory: Double = 0.0,
    val hoursLab: Double = 0.0,
    val rationale: String? = null,
    val objectives: List<String> = emptyList(),
    val learningOutcomes: List<String> = emptyList(),
    val contents: List<String> = emptyList(),
    val recommendedBooks: List<String> = emptyList()
)

@Serializable
data class ResourceItem(
    val id: String = "",
    val title: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    val year: String = "1",
    @Serializable(with = FlexibleStringSerializer::class)
    val semester: String = "1",
    val category: String = "notes", // slides, notes, pyq, practical, book, syllabus
    val driveUrl: String = "",
    val fileId: String = "",
    val fileType: String = "pdf", // pdf, doc, ppt, sheet, folder, link
    val previewUrl: String = "",
    val downloadUrl: String = "",
    val sessionYear: String? = null,
    val authorOrTeacher: String? = null,
    val description: String? = null,
    val fileSize: String? = null,
    val examTerm: String? = null, // midterm, final, quiz, all
    val isFeatured: Boolean = false,
    val createdAt: String = ""
)

data class DriveParseResult(
    val valid: Boolean,
    val fileId: String,
    val fileType: String,
    val previewUrl: String,
    val downloadUrl: String,
    val isFolder: Boolean,
    val errorMessage: String? = null
)

@Serializable
data class SyllabusProgress(
    val completedCourseIds: List<String> = emptyList(),
    val completedTopicKeys: Map<String, List<Int>> = emptyMap(),
    val lastUpdated: String = ""
)

@Serializable
data class TreePhoto(
    val url: String = "",
    val caption: String? = null,
    val tag: String? = null,
    val credit: String? = null,
    val sourceUrl: String? = null
)

@Serializable
data class TreeSpecies(
    val id: String = "",
    val scientificName: String = "",
    val commonName: String = "",
    val banglaName: String = "",
    val family: String = "",
    val uses: List<String> = emptyList(),
    val habitat: String = "",
    val habitatBn: String? = null,
    val conservationStatus: String = "",
    val distribution: String = "",
    val distributionBn: String? = null,
    val silviculturalNotes: String = "",
    val silviculturalNotesBn: String? = null,
    val imageUrl: String? = null,
    val photoCredit: String? = null,
    val floraUrl: String? = null,
    val sourceUrl: String? = null,
    val forestEcosystem: String? = null,
    val morePhotos: List<TreePhoto> = emptyList(),
    val verifiedAt: String? = null
)

@Serializable
data class GalleryItem(
    val id: String = "",
    val title: String = "",
    val caption: String = "",
    val location: String = "",
    val year: String = "",
    val category: String = "field-tour",
    val imageUrl: String = "",
    val photographer: String? = null
)

@Serializable
data class ThesisItem(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val supervisor: String = "",
    val degree: String = "B.Sc. (Honours)",
    val year: String = "",
    val researchArea: String = "",
    val abstract: String = "",
    val driveUrl: String? = null
)

@Serializable
data class NoticeTypeDefinition(
    val id: String = "",
    val label: String = "",
    val color: String = "stone", // rose, amber, emerald, blue, purple, stone
    val showInBar: Boolean = true,
    val order: Int = 0
)

@Serializable
data class NoticeBarSettings(
    val enabled: Boolean = true,
    val maxItems: Int = 6,
    val autoRotate: Boolean = true,
    val rotationIntervalSeconds: Int = 5,
    val title: String = "Latest Notices"
)

@Serializable
data class NoticeItem(
    val id: String = "",
    val title: String = "",
    val date: String = "",
    val body: String = "",
    val imageUrl: String? = null,
    val attachmentUrl: String? = null,
    val link: String? = null,
    val pinned: Boolean = false,
    val tags: List<String> = emptyList()
)

@Serializable
data class QuickLinkItem(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val category: String = "general", // drive, syllabus, portal, form, general
    val description: String? = null
)

@Serializable
data class StudentPhotoItem(
    val id: String = "",
    val studentName: String = "",
    val studentBatch: String? = null,
    val studentRegNo: String? = null,
    val title: String = "",
    val caption: String = "",
    val location: String = "",
    val date: String = "",
    val imageUrl: String = "",
    val treeSpeciesId: String? = null,
    val speciesScientificName: String? = null,
    val status: String = "approved", // pending, approved, featured
    val submittedAt: String = ""
)

@Serializable
data class ContributionRequest(
    val id: String = "",
    val entityType: String = "resource", // resource, species, gallery, student_photo, thesis, notice, quick_link
    val title: String = "",
    val contributorName: String = "",
    val contributorBatch: String? = null,
    val contributorContact: String? = null,
    val summary: String = "",
    val payloadJson: String = "{}",
    val status: String = "pending", // pending, approved, rejected
    val submittedAt: String = "",
    val reviewedAt: String? = null,
    val reviewNote: String? = null
)

@Serializable
data class RoutineSlot(
    val id: String? = null,
    val day: String = "Sunday",
    val time: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val room: String = "",
    val teacher: String = "",
    val batch: String? = null,
    val notes: String? = null,
    val date: String? = null,
    val type: String? = "class",
    val typeLabel: String? = null,
    val isLab: Boolean = false,
    val sequenceNumber: Int? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val allDay: Boolean = false,
    val recurrence: String = "weekly",
    val weekdayConflict: Boolean = false,
    val confidence: String? = null,
    val warnings: List<String> = emptyList()
)

@Serializable
data class YearRoutine(
    val year: Int = 1,
    val semester: Int = 1,
    val schedule: List<RoutineSlot> = emptyList()
)

@Serializable
data class BatchFundTransaction(
    val id: String = "",
    val type: String = "collection", // collection, expense
    val title: String = "",
    val category: String = "Contribution",
    val amount: Double = 0.0,
    val date: String = "",
    val recordedBy: String? = null,
    val notes: String? = null
)

@Serializable
data class BatchFundRecord(
    val id: String = "",
    val batchName: String = "",
    val treasurerName: String = "",
    val treasurerContact: String? = null,
    val openingBalance: Double = 0.0,
    val transactions: List<BatchFundTransaction> = emptyList(),
    val notes: String? = null,
    val updatedAt: String = ""
)

@Serializable
data class FacultyEducation(
    val degree: String = "",
    val institute: String = "",
    val duration: String? = null
)

@Serializable
data class FacultyExternalLink(
    val label: String = "",
    val url: String = ""
)

@Serializable
data class FacultyPublication(
    val title: String = "",
    val year: Int? = null,
    val url: String? = null
)

@Serializable
data class FacultyAward(
    val title: String = "",
    val year: Int? = null
)

@Serializable
data class OfficialFaculty(
    val id: String = "",
    val name: String = "",
    val designation: String = "Lecturer",
    val isHead: Boolean = false,
    val onLeave: Boolean = false,
    val availabilityLabel: String? = null,
    val photoUrl: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val office: String? = null,
    val profileUrl: String? = null,
    val cvUrl: String? = null,
    val researchAreas: List<String> = emptyList(),
    val researchSummary: String? = null,
    val bio: String? = null,
    val education: List<FacultyEducation> = emptyList(),
    val teaching: List<String> = emptyList(),
    val links: List<FacultyExternalLink> = emptyList(),
    val publicationsCount: Int? = null,
    val selectedPublications: List<FacultyPublication> = emptyList(),
    val awards: List<FacultyAward> = emptyList()
)

@Serializable
data class CourseGradeEntry(
    val id: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val credits: Double = 3.0,
    val letterGrade: String = "A"
)

data class GradeScaleEntry(
    val letter: String,
    val gradePoint: Double,
    val marksRange: String
)

@Serializable
data class CoverFormData(
    val designId: String = "forestry-botanical",
    val coverType: String = "Lab Report",
    val universityName: String = "Shahjalal University of Science and Technology, Sylhet",
    val department: String = "Forestry and Environmental Science",
    val courseCode: String = "FES 08211124",
    val courseTitle: String = "Introduction to Forestry Laboratory",
    val topicTitle: String = "Canopy Stratification & Campus Woody Flora Survey",
    val topicDate: String = "",
    val submissionDate: String = "",
    val experimentNo: String = "01",
    val experimentName: String = "Identification and Taxonomic Documentation of Major Tree Species on SUST Campus",
    val experimentDate: String = "",
    val reportSubmissionDate: String = "",
    val teacherName: String = "Dr. Mohammad Redowan",
    val teacherDesignation: String = "Professor & Head",
    val teacherDepartment: String = "Forestry and Environmental Science",
    val teacherUniversity: String = "Shahjalal University of Science and Technology, Sylhet",
    val hasSecondTeacher: Boolean = false,
    val teacher2Name: String = "",
    val teacher2Designation: String = "",
    val teacher2Department: String = "Forestry and Environmental Science",
    val teacher2University: String = "Shahjalal University of Science and Technology, Sylhet",
    val studentName: String = "Tanvir Ahmed Chowdhury",
    val registrationNo: String = "2025631001",
    val batch: String = "",
    val group: String = "Group A",
    val semester: String = "1st Year 1st Semester",
    val session: String = "2025-26",
    val studentDepartment: String = "",
    val showLogo: Boolean = true,
    val monochromePrint: Boolean = false
)

data class CoverDesignOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val swatchPrimaryHex: Long,
    val swatchAccentHex: Long,
    val swatchPaperHex: Long
)

data class BotanyAiResult(
    val scientificName: String,
    val commonName: String,
    val banglaName: String,
    val family: String,
    val uses: List<String>,
    val habitat: String,
    val conservationStatus: String,
    val distribution: String,
    val silviculturalNotes: String,
    val confidence: Double,
    val taxonomyNotes: String,
    val isNomenclatureValid: Boolean
)

@Serializable
data class MasterLibraryBackup(
    val exportedAt: String = "",
    val institution: String = "Shahjalal University of Science and Technology, Sylhet",
    val department: String = "Department of Forestry and Environmental Science (FES)",
    val version: String = "1.0.0",
    val resources: List<ResourceItem> = emptyList(),
    val species: List<TreeSpecies> = emptyList(),
    val gallery: List<GalleryItem> = emptyList(),
    val theses: List<ThesisItem> = emptyList(),
    val notices: List<NoticeItem> = emptyList(),
    val quickLinks: List<QuickLinkItem> = emptyList(),
    val studentPhotos: List<StudentPhotoItem> = emptyList(),
    val contributionRequests: List<ContributionRequest> = emptyList(),
    val batchFunds: List<BatchFundRecord> = emptyList(),
    val routines: List<YearRoutine> = emptyList()
)
