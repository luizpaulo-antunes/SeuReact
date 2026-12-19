package com.seureact.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProjectEntity::class, TimelineEventEntity::class, CaptionCueEntity::class, EditClipEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class ReactionDatabase : RoomDatabase() {
    abstract fun reactionDao(): ReactionDao

    companion object {
        fun create(context: Context): ReactionDatabase = Room.databaseBuilder(
            context.applicationContext,
            ReactionDatabase::class.java,
            "reactions.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN initialLayout TEXT NOT NULL DEFAULT 'SOURCE_PRIMARY'")
                db.execSQL("ALTER TABLE projects ADD COLUMN artworkJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE timeline_events ADD COLUMN stringValue TEXT")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN captionsEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionStyle TEXT NOT NULL DEFAULT 'CLEAN'")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionTextColor INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionAccentColor INTEGER NOT NULL DEFAULT -10929")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionBackgroundColor INTEGER NOT NULL DEFAULT -1291845632")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionTextScale REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE projects ADD COLUMN captionVerticalPosition REAL NOT NULL DEFAULT 0.82")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS caption_cues (
                        id TEXT NOT NULL PRIMARY KEY,
                        projectId TEXT NOT NULL,
                        startMs INTEGER NOT NULL,
                        endMs INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        encodedWords TEXT NOT NULL,
                        FOREIGN KEY(projectId) REFERENCES projects(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_caption_cues_projectId ON caption_cues(projectId)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_caption_cues_projectId_startMs ON caption_cues(projectId, startMs)",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS edit_clips (
                        id TEXT NOT NULL PRIMARY KEY,
                        projectId TEXT NOT NULL,
                        ordinal INTEGER NOT NULL,
                        startNanos INTEGER NOT NULL,
                        endNanos INTEGER NOT NULL,
                        FOREIGN KEY(projectId) REFERENCES projects(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_edit_clips_projectId ON edit_clips(projectId)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_edit_clips_projectId_ordinal ON edit_clips(projectId, ordinal)",
                )
            }
        }
    }
}
