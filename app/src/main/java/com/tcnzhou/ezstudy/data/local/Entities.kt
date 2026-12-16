package com.tcnzhou.ezstudy.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 数据模型。字段说明见 docs/02-技术方案.md §5。
 *
 * 删除规则：删学科 → 级联删章节 → 级联删题目 → 级联删选项/笔记/标签关联。
 * 所以界面上删学科前必须提示会影响多少题。
 */

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subjectId")],
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val name: String,
    val sortIndex: Int = 0,
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("chapterId"), Index("subjectId")],
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val chapterId: Long,
    /** QuestionType.name */
    val type: String,
    val stem: String,
    /** 客观题参考答案；填空可用 | 分隔多个可接受答案 */
    val answer: String = "",
    val analysis: String = "",
    val sourceImage: String? = null,
    val difficulty: Int = 3,
    /** draft / ready */
    val status: String = "ready",
    /** 章节内序号，从 1 开始，导入和手工录题都自动分配 */
    @ColumnInfo(defaultValue = "0") val numberInt: Int = 0,
    /** 收藏。defaultValue 必须写，否则迁移后 Room 校验会失败 */
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
    /** 来自哪个导入批次（手工录的题为 null），用于整批回滚 */
    val importBatchId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/** 一次导入的批次记录，支持整批撤销。 */
@Entity(tableName = "import_batches")
data class ImportBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** text / docx / csv / image / ai */
    val sourceType: String,
    val fileName: String? = null,
    val subjectId: Long,
    val chapterId: Long,
    val questionCount: Int,
)

/** 一条作业。 */
@Entity(tableName = "homeworks")
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 平台，如"学习通""雨课堂" */
    val platform: String,
    val course: String,
    val title: String,
    /** 截止时间（毫秒时间戳，精确到分钟） */
    val dueAt: Long,
    /** active / done */
    val status: String = "active",
    val note: String = "",
    /** 提前提醒（分钟），逗号分隔，如 "1440,180,30"。P4-2 用来排通知 */
    val leadMinutes: String = "1440,180,30",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "options",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("questionId")],
)
data class OptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    /** A / B / C / D… */
    val label: String,
    val content: String,
    val isCorrect: Boolean = false,
    val sortIndex: Int = 0,
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["questionId"], unique = true)],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "question_tags",
    primaryKeys = ["questionId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tagId")],
)
data class QuestionTagEntity(
    val questionId: Long,
    val tagId: Long,
)

/**
 * 一次作答记录。刷题每答一题写一条，用于错题本与统计。
 *
 * 主观题没有对错，`isCorrect` 恒为 false，用 `selfRating` 表示掌握程度：
 * know（会）/ fuzzy（模糊）/ unknown（不会）。
 */
@Entity(
    tableName = "attempts",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("questionId"), Index("answeredAt")],
)
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: Long,
    val answeredAt: Long = System.currentTimeMillis(),
    val isCorrect: Boolean,
    val selfRating: String? = null,
    val durationMs: Long = 0,
    val userAnswer: String = "",
)
