package com.tcnzhou.ezstudy.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** 学科 + 统计（章节数、题目数），列表页直接用。草稿不计入题目数。 */
data class SubjectWithCount(
    @Embedded val subject: SubjectEntity,
    val chapterCount: Int,
    val questionCount: Int,
)

/** 今日统计聚合行。 */
data class TodayStatsRow(
    val total: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val durationMs: Long = 0,
)

/** 学科已作答题目数。 */
data class SubjectProgressRow(
    val subjectId: Long,
    val done: Int,
)

/** 章节已作答题目数。 */
data class ChapterProgressRow(
    val chapterId: Long,
    val done: Int,
)

/** 章节做题界面的一行：题目 + 最近一次作答结果。 */
data class ChapterPracticeRow(
    @Embedded val question: QuestionEntity,
    /** 1 = 最近一次答对；0 = 最近一次答错；null = 还没做过 */
    val lastCorrect: Int?,
)

/** 收藏列表的一行（带学科/章节名）。 */
data class FavoriteQuestionRow(
    @Embedded val question: QuestionEntity,
    val chapterName: String,
    val subjectName: String,
)

/** 章节 + 统计（题目数）。草稿不计入。 */
data class ChapterWithCount(
    @Embedded val chapter: ChapterEntity,
    val questionCount: Int,
)

/** 草稿箱一行：题目 + 它所属的章节/学科名。 */
data class DraftQuestionRow(
    @Embedded val question: QuestionEntity,
    val chapterName: String,
    val subjectName: String,
)

@Dao
interface SubjectDao {
    @Query(
        """
        SELECT *,
            (SELECT COUNT(*) FROM chapters c WHERE c.subjectId = subjects.id) AS chapterCount,
            (SELECT COUNT(*) FROM questions q WHERE q.subjectId = subjects.id AND q.status != 'draft') AS questionCount
        FROM subjects
        ORDER BY sortIndex ASC, id ASC
        """
    )
    fun observeAllWithCounts(): Flow<List<SubjectWithCount>>

    @Query("SELECT * FROM subjects ORDER BY sortIndex ASC, id ASC")
    suspend fun getAll(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getById(id: Long): SubjectEntity?

    @Query("SELECT COUNT(*) FROM questions WHERE subjectId = :subjectId")
    suspend fun countQuestions(subjectId: Long): Int

    @Insert
    suspend fun insert(entity: SubjectEntity): Long

    @Update
    suspend fun update(entity: SubjectEntity)

    @Delete
    suspend fun delete(entity: SubjectEntity)
}

@Dao
interface ChapterDao {
    @Query(
        """
        SELECT *,
            (SELECT COUNT(*) FROM questions q WHERE q.chapterId = chapters.id AND q.status != 'draft') AS questionCount
        FROM chapters
        WHERE subjectId = :subjectId
        ORDER BY sortIndex ASC, id ASC
        """
    )
    fun observeBySubjectWithCounts(subjectId: Long): Flow<List<ChapterWithCount>>

    /** 全部章节 + 每章题数，一次查完供学科展开用。 */
    @Query(
        """
        SELECT c.*,
               (SELECT COUNT(*) FROM questions q WHERE q.chapterId = c.id AND q.status != 'draft') AS questionCount
        FROM chapters c
        ORDER BY c.subjectId ASC, c.sortIndex ASC, c.id ASC
        """
    )
    fun observeAllWithCounts(): Flow<List<ChapterWithCount>>

    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY sortIndex ASC, id ASC")
    suspend fun getBySubject(subjectId: Long): List<ChapterEntity>

    @Query("SELECT * FROM chapters")
    suspend fun getAll(): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :id")
    suspend fun getById(id: Long): ChapterEntity?

    @Query("SELECT COUNT(*) FROM questions WHERE chapterId = :chapterId")
    suspend fun countQuestions(chapterId: Long): Int

    @Insert
    suspend fun insert(entity: ChapterEntity): Long

    @Update
    suspend fun update(entity: ChapterEntity)

    @Delete
    suspend fun delete(entity: ChapterEntity)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE chapterId = :chapterId ORDER BY id ASC")
    fun observeByChapter(chapterId: Long): Flow<List<QuestionEntity>>

    /**
     * 列表搜索。chapterId 传 -1 表示不限章节；query 为空表示不筛；tag 为空表示不按标签筛；
     * onlyFavorite=1 时只返回收藏的题。
     *
     * 草稿规则：status 传 "draft" 只看草稿箱；否则**排除草稿**（草稿不进正式题库）。
     */
    @Query(
        """
        SELECT * FROM questions q
        WHERE (:chapterId = -1 OR q.chapterId = :chapterId)
          AND (:query = '' OR q.stem LIKE '%' || :query || '%')
          AND (:tag = '' OR EXISTS (
                  SELECT 1 FROM question_tags qt
                  INNER JOIN tags t ON t.id = qt.tagId
                  WHERE qt.questionId = q.id AND t.name = :tag
              ))
          AND (:onlyFavorite = 0 OR q.favorite = 1)
          AND (CASE WHEN :status = 'draft' THEN q.status = 'draft' ELSE q.status != 'draft' END)
        -- 章节内按序号升序（#1 在最前）；"全部题目"按最新在前
        ORDER BY (CASE WHEN :chapterId = -1 THEN -q.id ELSE q.numberInt END) ASC, q.id ASC
        """
    )
    fun search(
        chapterId: Long,
        query: String,
        tag: String,
        onlyFavorite: Int,
        status: String,
    ): Flow<List<QuestionEntity>>

    /** 草稿箱：所有没入库的题，带章节/学科名。 */
    @Query(
        """
        SELECT q.*, c.name AS chapterName, s.name AS subjectName
        FROM questions q
        INNER JOIN chapters c ON c.id = q.chapterId
        INNER JOIN subjects s ON s.id = q.subjectId
        WHERE q.status = 'draft'
        ORDER BY q.id DESC
        """
    )
    fun observeDrafts(): Flow<List<DraftQuestionRow>>

    @Query("SELECT COUNT(*) FROM questions WHERE status = 'draft'")
    fun observeDraftCount(): Flow<Int>

    /** 草稿转正式：补上章节序号并改状态。 */
    @Query("UPDATE questions SET status = 'ready', numberInt = :number, updatedAt = :now WHERE id = :id")
    suspend fun promote(id: Long, number: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE questions SET favorite = NOT favorite, updatedAt = :now WHERE id = :id")
    suspend fun toggleFavorite(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE questions SET favorite = :favorite, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, now: Long = System.currentTimeMillis())

    /** 出题：按章节取题，ordered=false 时随机。草稿不参与。 */
    @Query(
        """
        SELECT * FROM questions
        WHERE chapterId = :chapterId AND status != 'draft'
        ORDER BY CASE WHEN :ordered = 1 THEN id END ASC,
                 CASE WHEN :ordered = 0 THEN id END ASC
        LIMIT :limit
        """
    )
    suspend fun pickByChapter(chapterId: Long, ordered: Int, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE chapterId = :chapterId AND status != 'draft' ORDER BY RANDOM() LIMIT :limit")
    suspend fun pickRandomByChapter(chapterId: Long, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE favorite = 1 AND status != 'draft' ORDER BY RANDOM() LIMIT :limit")
    suspend fun pickFavorite(limit: Int): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE favorite = 1")
    fun observeFavoriteCount(): Flow<Int>

    /** 收藏夹列表（跨学科），带学科/章节名。 */
    @Query(
        """
        SELECT q.*, c.name AS chapterName, s.name AS subjectName
        FROM questions q
        INNER JOIN chapters c ON c.id = q.chapterId
        INNER JOIN subjects s ON s.id = q.subjectId
        WHERE q.favorite = 1 AND q.status != 'draft'
        ORDER BY s.sortIndex ASC, c.sortIndex ASC, q.numberInt ASC, q.id ASC
        """
    )
    fun observeFavoriteRows(): Flow<List<FavoriteQuestionRow>>

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getById(id: Long): QuestionEntity?

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY chapterId ASC, numberInt ASC, id ASC")
    suspend fun getBySubject(subjectId: Long): List<QuestionEntity>

    @Query("SELECT * FROM questions")
    suspend fun getAll(): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE chapterId = :chapterId")
    suspend fun countByChapter(chapterId: Long): Int

    @Query("SELECT COALESCE(MAX(numberInt), 0) FROM questions WHERE chapterId = :chapterId")
    suspend fun maxNumber(chapterId: Long): Int

    /** 取某章节所有正式题（不含草稿），按现有序号排序，用于重排。 */
    @Query("SELECT * FROM questions WHERE chapterId = :chapterId AND status != 'draft' ORDER BY numberInt ASC, id ASC")
    suspend fun getReadyByChapter(chapterId: Long): List<QuestionEntity>

    @Query("UPDATE questions SET numberInt = :number WHERE id = :id")
    suspend fun setNumber(id: Long, number: Int)

    @Insert
    suspend fun insert(entity: QuestionEntity): Long

    @Update
    suspend fun update(entity: QuestionEntity)

    @Delete
    suspend fun delete(entity: QuestionEntity)

    @Query("DELETE FROM questions")
    suspend fun deleteAll()

    @Query("DELETE FROM questions WHERE importBatchId = :batchId")
    suspend fun deleteByBatch(batchId: Long)

    @Query("SELECT COUNT(*) FROM questions WHERE importBatchId = :batchId")
    suspend fun countByBatch(batchId: Long): Int

    @Query("SELECT DISTINCT chapterId FROM questions WHERE importBatchId = :batchId")
    suspend fun chapterIdsByBatch(batchId: Long): List<Long>
}

@Dao
interface OptionDao {
    @Query("SELECT * FROM options WHERE questionId = :questionId ORDER BY sortIndex ASC, id ASC")
    suspend fun getByQuestion(questionId: Long): List<OptionEntity>

    @Insert
    suspend fun insertAll(items: List<OptionEntity>)

    @Query("DELETE FROM options WHERE questionId = :questionId")
    suspend fun deleteByQuestion(questionId: Long)

    @Query("SELECT * FROM options")
    suspend fun getAll(): List<OptionEntity>
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE questionId = :questionId LIMIT 1")
    suspend fun getByQuestion(questionId: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity): Long

    @Query("DELETE FROM notes WHERE questionId = :questionId")
    suspend fun deleteByQuestion(questionId: Long)

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TagEntity): Long

    @Query("SELECT t.name FROM tags t INNER JOIN question_tags qt ON qt.tagId = t.id WHERE qt.questionId = :questionId ORDER BY t.name")
    suspend fun getNamesForQuestion(questionId: Long): List<String>

    @Query("SELECT t.name FROM tags t INNER JOIN question_tags qt ON qt.tagId = t.id GROUP BY t.id ORDER BY COUNT(*) DESC, t.name")
    fun observeUsedTags(): Flow<List<String>>

    @Query("DELETE FROM question_tags WHERE questionId = :questionId")
    suspend fun clearLinksForQuestion(questionId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLink(link: QuestionTagEntity)

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("SELECT * FROM question_tags")
    suspend fun getAllLinks(): List<QuestionTagEntity>
}

/** 章节统计：客观题正确率。 */
data class ChapterStat(
    val chapterId: Long,
    val chapterName: String,
    val subjectName: String,
    val total: Int,
    val correct: Int,
)

@Dao
interface AttemptDao {
    @Insert
    suspend fun insert(entity: AttemptEntity): Long

    /** 今日统计：按作答次数聚合（重复作答重复计），"今日"边界由调用方传 0 点时间戳。 */
    @Query(
        """
        SELECT COUNT(*) AS total,
               COALESCE(SUM(CASE WHEN isCorrect = 1 THEN 1 ELSE 0 END), 0) AS correct,
               COALESCE(SUM(CASE WHEN isCorrect = 0 THEN 1 ELSE 0 END), 0) AS wrong,
               COALESCE(SUM(durationMs), 0) AS durationMs
        FROM attempts
        WHERE answeredAt >= :since
        """
    )
    fun observeTodayStats(since: Long): Flow<TodayStatsRow>

    /** 每个学科「做过至少一次的不同题目数」，用于学科列表进度条。草稿不计。 */
    @Query(
        """
        SELECT q.subjectId AS subjectId,
               COUNT(DISTINCT a.questionId) AS done
        FROM attempts a
        INNER JOIN questions q ON q.id = a.questionId
        WHERE q.status != 'draft'
        GROUP BY q.subjectId
        """
    )
    fun observeSubjectProgress(): Flow<List<SubjectProgressRow>>

    /** 每个章节「做过至少一次的不同题目数」。 */
    @Query(
        """
        SELECT q.chapterId AS chapterId,
               COUNT(DISTINCT a.questionId) AS done
        FROM attempts a
        INNER JOIN questions q ON q.id = a.questionId
        WHERE q.status != 'draft'
        GROUP BY q.chapterId
        """
    )
    fun observeChapterProgress(): Flow<List<ChapterProgressRow>>

    /** 章节内每道题 + 最近一次作答结果（1 对 / 0 错 / null 未做），按题号排序。 */
    @Query(
        """
        SELECT q.*,
               (SELECT a.isCorrect FROM attempts a
                WHERE a.questionId = q.id
                ORDER BY a.answeredAt DESC, a.id DESC LIMIT 1) AS lastCorrect
        FROM questions q
        WHERE q.chapterId = :chapterId AND q.status != 'draft'
        ORDER BY q.numberInt ASC, q.id ASC
        """
    )
    fun observeChapterPractice(chapterId: Long): Flow<List<ChapterPracticeRow>>

    /** 同上，给"从某题开始刷"用的一次性查询。 */
    @Query(
        """
        SELECT q.*,
               (SELECT a.isCorrect FROM attempts a
                WHERE a.questionId = q.id
                ORDER BY a.answeredAt DESC, a.id DESC LIMIT 1) AS lastCorrect
        FROM questions q
        WHERE q.chapterId = :chapterId AND q.status != 'draft'
        ORDER BY q.numberInt ASC, q.id ASC
        """
    )
    suspend fun getChapterPractice(chapterId: Long): List<ChapterPracticeRow>

    /** 重做本章节所有试题：清空本章节所有题的作答记录。 */
    @Query("DELETE FROM attempts WHERE questionId IN (SELECT id FROM questions WHERE chapterId = :chapterId)")
    suspend fun deleteByChapter(chapterId: Long)

    /** 仅重做错题：清空「最近一次答错」的题的作答记录（清空后变回未做）。 */
    @Query(
        """
        DELETE FROM attempts WHERE questionId IN (
            SELECT q.id FROM questions q
            WHERE q.chapterId = :chapterId
              AND (
                  SELECT a.isCorrect FROM attempts a
                  WHERE a.questionId = q.id
                  ORDER BY a.answeredAt DESC, a.id DESC LIMIT 1
              ) = 0
        )
        """
    )
    suspend fun deleteWrongByChapter(chapterId: Long)

    /** 取一批题的作答记录（升序），供重新进入时还原上次作答结果用。 */
    @Query("SELECT * FROM attempts WHERE questionId IN (:questionIds) ORDER BY answeredAt ASC, id ASC")
    suspend fun getAttemptsForQuestions(questionIds: List<Long>): List<AttemptEntity>

    /**
     * 错题本：曾经答错、且"最后一次答错之后连续答对的次数 < 3"。
     * 连续答对 3 次即自动移出，符合 docs/02 §7 的规则。
     */
    @Query(
        """
        SELECT q.* FROM questions q
        WHERE q.status != 'draft'
          AND EXISTS (SELECT 1 FROM attempts a WHERE a.questionId = q.id AND a.isCorrect = 0)
          AND (
              SELECT COUNT(*) FROM attempts a2
              WHERE a2.questionId = q.id AND a2.isCorrect = 1
                AND a2.answeredAt > COALESCE(
                    (SELECT MAX(a3.answeredAt) FROM attempts a3 WHERE a3.questionId = q.id AND a3.isCorrect = 0),
                    0
                )
          ) < 3
        ORDER BY q.id DESC
        """
    )
    fun observeWrongQuestions(): Flow<List<QuestionEntity>>

    @Query(
        """
        SELECT q.* FROM questions q
        WHERE q.status != 'draft'
          AND EXISTS (SELECT 1 FROM attempts a WHERE a.questionId = q.id AND a.isCorrect = 0)
          AND (
              SELECT COUNT(*) FROM attempts a2
              WHERE a2.questionId = q.id AND a2.isCorrect = 1
                AND a2.answeredAt > COALESCE(
                    (SELECT MAX(a3.answeredAt) FROM attempts a3 WHERE a3.questionId = q.id AND a3.isCorrect = 0),
                    0
                )
          ) < 3
        ORDER BY RANDOM() LIMIT :limit
        """
    )
    suspend fun pickWrongQuestions(limit: Int): List<QuestionEntity>

    @Query(
        """
        SELECT q.chapterId AS chapterId, c.name AS chapterName, s.name AS subjectName,
               COUNT(a.id) AS total,
               SUM(CASE WHEN a.isCorrect = 1 THEN 1 ELSE 0 END) AS correct
        FROM attempts a
        INNER JOIN questions q ON q.id = a.questionId
        INNER JOIN chapters c ON c.id = q.chapterId
        INNER JOIN subjects s ON s.id = q.subjectId
        GROUP BY q.chapterId
        ORDER BY s.sortIndex ASC, c.sortIndex ASC
        """
    )
    fun observeChapterStats(): Flow<List<ChapterStat>>

    @Query(
        """
        SELECT q.* FROM questions q
        WHERE q.chapterId = :chapterId
          AND q.status != 'draft'
          AND q.id IN (SELECT DISTINCT questionId FROM attempts WHERE isCorrect = 0)
        ORDER BY RANDOM() LIMIT :limit
        """
    )
    suspend fun pickWrongByChapter(chapterId: Long, limit: Int): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM attempts")
    suspend fun countAll(): Int

    @Query("SELECT * FROM attempts")
    suspend fun getAll(): List<AttemptEntity>

    /** 做题历史：最近 300 条作答，带题目序号和章节名。 */
    @Query(
        """
        SELECT a.id AS attemptId,
               a.answeredAt AS answeredAt,
               a.isCorrect AS isCorrect,
               a.selfRating AS selfRating,
               q.id AS questionId,
               q.stem AS stem,
               q.numberInt AS number,
               q.type AS type,
               q.subjectId AS subjectId,
               q.chapterId AS chapterId,
               c.name AS chapterName
        FROM attempts a
        INNER JOIN questions q ON q.id = a.questionId
        INNER JOIN chapters c ON c.id = q.chapterId
        ORDER BY a.answeredAt DESC
        LIMIT 300
        """
    )
    fun observeRecentHistory(): Flow<List<AttemptHistoryRow>>

    /**
     * 按题统计：每道做过的题，做对几次、错几次、正确率、最近一次作答时间。
     * 主观题按自评算：「会」记为对，模糊/不会记为错。
     */
    @Query(
        """
        SELECT q.id AS questionId,
               q.stem AS stem,
               q.numberInt AS number,
               q.type AS type,
               q.subjectId AS subjectId,
               q.chapterId AS chapterId,
               c.name AS chapterName,
               COUNT(a.id) AS total,
               SUM(CASE WHEN a.isCorrect = 1 THEN 1 ELSE 0 END) AS correctCount,
               MAX(a.answeredAt) AS lastAnsweredAt
        FROM questions q
        INNER JOIN chapters c ON c.id = q.chapterId
        INNER JOIN attempts a ON a.questionId = q.id
        GROUP BY q.id
        ORDER BY q.id DESC
        """
    )
    fun observeQuestionStats(): Flow<List<QuestionStatRow>>
}

/** 按题统计的一行。 */
data class QuestionStatRow(
    val questionId: Long,
    val stem: String,
    val number: Int,
    val type: String,
    val subjectId: Long,
    val chapterId: Long,
    val chapterName: String,
    val total: Int,
    val correctCount: Int,
    val lastAnsweredAt: Long,
) {
    val wrongCount: Int get() = (total - correctCount).coerceAtLeast(0)
    val accuracy: Float get() = if (total > 0) correctCount.toFloat() / total else 0f
}

/** 做题历史的一行。 */
data class AttemptHistoryRow(
    val attemptId: Long,
    val answeredAt: Long,
    val isCorrect: Boolean,
    val selfRating: String?,
    val questionId: Long,
    val stem: String,
    val number: Int,
    val type: String,
    val subjectId: Long,
    val chapterId: Long,
    val chapterName: String,
)

@Dao
interface ImportBatchDao {
    @Insert
    suspend fun insert(entity: ImportBatchEntity): Long

    @Query("SELECT * FROM import_batches ORDER BY id DESC LIMIT 20")
    fun observeRecent(): Flow<List<ImportBatchEntity>>

    @Query("DELETE FROM import_batches WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HomeworkDao {
    /** 未完成的在前、按截止时间升序；已完成的沉底。 */
    @Query("SELECT * FROM homeworks ORDER BY CASE WHEN status = 'done' THEN 1 ELSE 0 END ASC, dueAt ASC")
    fun observeAll(): Flow<List<HomeworkEntity>>

    @Query("SELECT * FROM homeworks WHERE id = :id")
    suspend fun getById(id: Long): HomeworkEntity?

    @Query("SELECT * FROM homeworks WHERE status = 'active'")
    suspend fun getActive(): List<HomeworkEntity>

    @Query("SELECT * FROM homeworks")
    suspend fun getAll(): List<HomeworkEntity>

    @Insert
    suspend fun insert(entity: HomeworkEntity): Long

    @Update
    suspend fun update(entity: HomeworkEntity)

    @Delete
    suspend fun delete(entity: HomeworkEntity)

    @Query("UPDATE homeworks SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)
}
