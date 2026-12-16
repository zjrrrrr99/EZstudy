package com.tcnzhou.ezstudy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库。
 *
 * 版本历史：
 * - v1：P1 题库地基（学科/章节/题目/选项/笔记/标签）
 * - v2：P2 刷题引擎，加 `questions.favorite` + `attempts` 表
 *
 * v1→v2 写了正式迁移，升级不丢数据（用户已经录入过题目）。
 * 以后再改表结构，同样要写迁移，别依赖 fallbackToDestructiveMigration 把数据清掉。
 */
@Database(
    entities = [
        SubjectEntity::class,
        ChapterEntity::class,
        QuestionEntity::class,
        OptionEntity::class,
        NoteEntity::class,
        TagEntity::class,
        QuestionTagEntity::class,
        AttemptEntity::class,
        ImportBatchEntity::class,
        HomeworkEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun chapterDao(): ChapterDao
    abstract fun questionDao(): QuestionDao
    abstract fun optionDao(): OptionDao
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun attemptDao(): AttemptDao
    abstract fun importBatchDao(): ImportBatchDao
    abstract fun homeworkDao(): HomeworkDao

    companion object {
        private const val DB_NAME = "ezstudy.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `questions` ADD COLUMN `favorite` INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attempts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`questionId` INTEGER NOT NULL, " +
                        "`answeredAt` INTEGER NOT NULL, " +
                        "`isCorrect` INTEGER NOT NULL, " +
                        "`selfRating` TEXT, " +
                        "`durationMs` INTEGER NOT NULL, " +
                        "`userAnswer` TEXT NOT NULL, " +
                        "FOREIGN KEY(`questionId`) REFERENCES `questions`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_attempts_questionId` ON `attempts` (`questionId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_attempts_answeredAt` ON `attempts` (`answeredAt`)",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `questions` ADD COLUMN `importBatchId` INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `import_batches` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`sourceType` TEXT NOT NULL, " +
                        "`fileName` TEXT, " +
                        "`subjectId` INTEGER NOT NULL, " +
                        "`chapterId` INTEGER NOT NULL, " +
                        "`questionCount` INTEGER NOT NULL)",
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `questions` ADD COLUMN `numberInt` INTEGER NOT NULL DEFAULT 0",
                )
                // 给已有题按 id 顺序补章节内序号，避免全是 0
                db.execSQL(
                    "UPDATE `questions` SET `numberInt` = (" +
                        "SELECT COUNT(*) FROM `questions` q2 " +
                        "WHERE q2.`chapterId` = `questions`.`chapterId` AND q2.`id` <= `questions`.`id`)",
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `homeworks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`platform` TEXT NOT NULL, " +
                        "`course` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`dueAt` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`leadMinutes` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
