package com.aistudio.feslibrary.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FesDao {

    // Resources
    @Query("SELECT * FROM resources ORDER BY createdAt DESC")
    fun observeResources(): Flow<List<ResourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResource(item: ResourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResources(items: List<ResourceEntity>)

    @Query("DELETE FROM resources WHERE id = :id")
    suspend fun deleteResourceById(id: String)

    @Query("DELETE FROM resources")
    suspend fun clearResources()

    // Bookmarks
    @Query("SELECT resourceId FROM bookmarks ORDER BY savedAt DESC")
    fun observeBookmarkIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE resourceId = :resourceId")
    suspend fun removeBookmark(resourceId: String)

    @Query("SELECT COUNT(*) FROM bookmarks WHERE resourceId = :resourceId")
    suspend fun isBookmarked(resourceId: String): Int

    // Notices
    @Query("SELECT * FROM notices ORDER BY pinned DESC, date DESC")
    fun observeNotices(): Flow<List<NoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(item: NoticeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotices(items: List<NoticeEntity>)

    @Query("DELETE FROM notices WHERE id = :id")
    suspend fun deleteNoticeById(id: String)

    @Query("DELETE FROM notices")
    suspend fun clearNotices()

    // Species
    @Query("SELECT * FROM species ORDER BY scientificName ASC")
    fun observeSpecies(): Flow<List<SpeciesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecies(item: SpeciesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSpecies(items: List<SpeciesEntity>)

    @Query("DELETE FROM species WHERE id = :id")
    suspend fun deleteSpeciesById(id: String)

    @Query("DELETE FROM species")
    suspend fun clearSpecies()

    // Gallery
    @Query("SELECT * FROM gallery ORDER BY year DESC")
    fun observeGallery(): Flow<List<GalleryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalleryItem(item: GalleryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGalleryItems(items: List<GalleryEntity>)

    @Query("DELETE FROM gallery WHERE id = :id")
    suspend fun deleteGalleryById(id: String)

    @Query("DELETE FROM gallery")
    suspend fun clearGallery()

    // Student Photos
    @Query("SELECT * FROM student_photos ORDER BY submittedAt DESC")
    fun observeStudentPhotos(): Flow<List<StudentPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentPhoto(item: StudentPhotoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentPhotos(items: List<StudentPhotoEntity>)

    @Query("DELETE FROM student_photos WHERE id = :id")
    suspend fun deleteStudentPhotoById(id: String)

    @Query("DELETE FROM student_photos")
    suspend fun clearStudentPhotos()

    // Theses
    @Query("SELECT * FROM theses ORDER BY year DESC")
    fun observeTheses(): Flow<List<ThesisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThesis(item: ThesisEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTheses(items: List<ThesisEntity>)

    @Query("DELETE FROM theses WHERE id = :id")
    suspend fun deleteThesisById(id: String)

    @Query("DELETE FROM theses")
    suspend fun clearTheses()

    // Quick Links
    @Query("SELECT * FROM quick_links")
    fun observeQuickLinks(): Flow<List<QuickLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickLink(item: QuickLinkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickLinks(items: List<QuickLinkEntity>)

    @Query("DELETE FROM quick_links WHERE id = :id")
    suspend fun deleteQuickLinkById(id: String)

    @Query("DELETE FROM quick_links")
    suspend fun clearQuickLinks()

    // Batch Funds
    @Query("SELECT * FROM batch_funds ORDER BY updatedAt DESC")
    fun observeBatchFunds(): Flow<List<BatchFundEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatchFund(item: BatchFundEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatchFunds(items: List<BatchFundEntity>)

    @Query("DELETE FROM batch_funds WHERE id = :id")
    suspend fun deleteBatchFundById(id: String)

    @Query("DELETE FROM batch_funds")
    suspend fun clearBatchFunds()

    // Routines
    @Query("SELECT * FROM routines ORDER BY year ASC, semester ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(item: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(items: List<RoutineEntity>)

    @Query("DELETE FROM routines")
    suspend fun clearRoutines()

    // Contribution Requests
    @Query("SELECT * FROM contribution_requests ORDER BY submittedAt DESC")
    fun observeContributionRequests(): Flow<List<ContributionRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributionRequest(item: ContributionRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributionRequests(items: List<ContributionRequestEntity>)

    @Query("DELETE FROM contribution_requests WHERE id = :id")
    suspend fun deleteContributionRequestById(id: String)

    @Query("DELETE FROM contribution_requests")
    suspend fun clearContributionRequests()
}
