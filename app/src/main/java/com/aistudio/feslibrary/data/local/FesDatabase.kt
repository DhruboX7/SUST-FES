package com.aistudio.feslibrary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ResourceEntity::class,
        BookmarkEntity::class,
        NoticeEntity::class,
        SpeciesEntity::class,
        GalleryEntity::class,
        StudentPhotoEntity::class,
        ThesisEntity::class,
        QuickLinkEntity::class,
        BatchFundEntity::class,
        RoutineEntity::class,
        ContributionRequestEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FesDatabase : RoomDatabase() {
    abstract fun fesDao(): FesDao

    companion object {
        @Volatile
        private var INSTANCE: FesDatabase? = null

        fun getInstance(context: Context): FesDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FesDatabase::class.java,
                    "fes_library_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
