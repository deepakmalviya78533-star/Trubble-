package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        LikedTrackEntity::class,
        FollowedArtistEntity::class,
        SavedAlbumEntity::class,
        ListeningHistoryEntity::class,
        WatchHistoryEntity::class,
        SearchHistoryEntity::class,
        DownloadEntity::class,
        NotificationEntity::class,
        CustomTrackEntity::class,
        ArtistSubmissionEntity::class,
        ModerationReportEntity::class,
        SyncLogEntity::class,
        UserProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TrubbleDatabase : RoomDatabase() {
    abstract fun dao(): TrubbleDao

    companion object {
        @Volatile
        private var INSTANCE: TrubbleDatabase? = null

        fun getInstance(context: Context): TrubbleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrubbleDatabase::class.java,
                    "trubble_music.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
