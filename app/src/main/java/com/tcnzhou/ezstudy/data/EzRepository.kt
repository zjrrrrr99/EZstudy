package com.tcnzhou.ezstudy.data

import android.content.Context
import androidx.room.withTransaction
import com.tcnzhou.ezstudy.data.local.AppDatabase
import com.tcnzhou.ezstudy.data.local.AttemptEntity
import com.tcnzhou.ezstudy.data.local.AttemptHistoryRow
import com.tcnzhou.ezstudy.data.local.ChapterEntity
import com.tcnzhou.ezstudy.data.backup.BackupCodec
import com.tcnzhou.ezstudy.data.local.ChapterStat
import com.tcnzhou.ezstudy.data.local.ChapterWithCount
import com.tcnzhou.ezstudy.data.local.DraftQuestionRow
import com.tcnzhou.ezstudy.data.local.HomeworkEntity
import com.tcnzhou.ezstudy.data.local.ImportBatchEntity
import com.tcnzhou.ezstudy.data.local.NoteEntity
import com.tcnzhou.ezstudy.data.local.OptionEntity
import com.tcnzhou.ezstudy.data.local.QuestionEntity
import com.tcnzhou.ezstudy.data.local.QuestionStatRow
import com.tcnzhou.ezstudy.data.local.QuestionTagEntity
import com.tcnzhou.ezstudy.data.local.SubjectEntity
import com.tcnzhou.ezstudy.data.local.SubjectWithCount
import com.tcnzhou.ezstudy.data.local.SubjectProgressRow
import com.tcnzhou.ezstudy.data.local.ChapterProgressRow
import com.tcnzhou.ezstudy.data.local.ChapterPracticeRow
import com.tcnzhou.ezstudy.data.local.FavoriteQuestionRow
import com.tcnzhou.ezstudy.data.local.TodayStatsRow
import com.tcnzhou.ezstudy.data.local.TagEntity
import com.tcnzhou.ezstudy.data.model.QuestionType
import com.tcnzhou.ezstudy.data.importer.ParsedQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** 一道题的完整内容（题目 + 选项 + 笔记 + 标签）。 */
data class QuestionBundle(
    val question: QuestionEntity,
    val options: List<OptionEntity>,
    val note: String,
    val tags: List<String>,
)

/** 录题页提交的数据。optionContents 按 A/B/C/D 顺序。 */
data class QuestionDraft(
    val id: Long? = null,
    val subjectId: Long,
    val chapterId: Long,
    val type: QuestionType,
    val stem: String,
    val optionContents: List<String> = emptyList(),
    val correctLabels: Set<String> = emptySet(),
    val answer: String = "",
    val analysis: String = "",
    val note: String = "",
    val tags: List<String> = emptyList(),
)

/**
 * 数据门面。界面只跟它打交道，不直接碰 DAO。
 * 没上依赖注入，构造时传 Context 即可（个人项目，Hilt 是纯负担）。
 */
class EzRepository(context: Context) {

    private val db = AppDatabase.get(context)
    private val subjectDao = db.subjectDao()
    private val chapterDao = db.chapterDao()
    private val questionDao = db.questionDao()
    private val optionDao = db.optionDao()
    private val noteDao = db.noteDao()
    private val tagDao = db.tagDao()
    private val attemptDao = db.attemptDao()
    private val importBatchDao = db.importBatchDao()
    private val homeworkDao = db.homeworkDao()

    // ---------- 学科 ----------

    fun observeSubjects(): Flow<List<SubjectWithCount>> = subjectDao.observeAllWithCounts()

    suspend fun addSubject(name: String): Long =
        subjectDao.insert(SubjectEntity(name = name.trim()))

    suspend fun renameSubject(id: Long, name: String) {
        val existing = subjectDao.getById(id) ?: return
        subjectDao.update(existing.copy(name = name.trim()))
    }

    /** 删学科会级联删掉章节和题目，调用前必须提示用户影响多少题。 */
    suspend fun deleteSubject(id: Long) {
        val existing = subjectDao.getById(id) ?: return
        subjectDao.delete(existing)
    }

    suspend fun countQuestionsOfSubject(subjectId: Long): Int = subjectDao.countQuestions(subjectId)

    suspend fun getSubject(id: Long): SubjectEntity? = subjectDao.getById(id)

    // ---------- 章节 ----------

    fun observeChapters(subjectId: Long): Flow<List<ChapterWithCount>> =
        chapterDao.observeBySubjectWithCounts(subjectId)

    suspend fun addChapter(subjectId: Long, name: String): Long =
        chapterDao.insert(ChapterEntity(subjectId = subjectId, name = name.trim()))

    suspend fun renameChapter(id: Long, name: String) {
        val existing = chapterDao.getById(id) ?: return
        chapterDao.update(existing.copy(name = name.trim()))
    }

    suspend fun deleteChapter(id: Long) {
        val existing = chapterDao.getById(id) ?: return
        chapterDao.delete(existing)
    }

    suspend fun countQuestionsOfChapter(chapterId: Long): Int = chapterDao.countQuestions(chapterId)

    suspend fun getChapter(id: Long): ChapterEntity? = chapterDao.getById(id)

    // ---------- 题目 ----------

    fun observeQuestions(chapterId: Long): Flow<List<QuestionEntity>> =
        questionDao.observeByChapter(chapterId)

    /** chapterId 传 -1 表示不限章节；query 空表示不筛；tag 空表示不按标签筛；onlyFavorite 只看收藏。 */
    fun searchQuestions(
        chapterId: Long,
        query: String,
        tag: String = "",
        onlyFavorite: Boolean = false,
        onlyDraft: Boolean = false,
    ): Flow<List<QuestionEntity>> = questionDao.search(
        chapterId = chapterId,
        query = query.trim(),
        tag = tag.trim(),
        onlyFavorite = if (onlyFavorite) 1 else 0,
        status = if (onlyDraft) "draft" else "",
    )

    /** 已用过的标签，按使用次数排序，用于列表页的筛选条。 */
    fun observeUsedTags(): Flow<List<String>> = tagDao.observeUsedTags()

    suspend fun toggleFavorite(questionId: Long) {
        questionDao.toggleFavorite(questionId)
    }

    /** 显式设置收藏状态（刷题页用，避免 toggle 与界面状态不同步）。 */
    suspend fun setFavorite(questionId: Long, favorite: Boolean) {
        questionDao.setFavorite(questionId, favorite)
    }

    /** 保存或清空笔记。传空白等于删除。 */
    suspend fun saveNote(questionId: Long, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            noteDao.deleteByQuestion(questionId)
        } else {
            noteDao.upsert(
                NoteEntity(
                    questionId = questionId,
                    content = trimmed,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun observeFavoriteCount(): Flow<Int> = questionDao.observeFavoriteCount()

    // ---------- 作答记录 / 错题本 / 统计 ----------

    suspend fun recordAttempt(
        questionId: Long,
        isCorrect: Boolean,
        userAnswer: String,
        selfRating: String? = null,
        durationMs: Long = 0,
    ) {
        attemptDao.insert(
            AttemptEntity(
                questionId = questionId,
                isCorrect = isCorrect,
                userAnswer = userAnswer,
                selfRating = selfRating,
                durationMs = durationMs,
            ),
        )
    }

    fun observeWrongQuestions(): Flow<List<QuestionEntity>> = attemptDao.observeWrongQuestions()

    fun observeTodayStats(since: Long): Flow<TodayStatsRow> = attemptDao.observeTodayStats(since)

    fun observeSubjectProgress(): Flow<List<SubjectProgressRow>> = attemptDao.observeSubjectProgress()

    fun observeChapterProgress(): Flow<List<ChapterProgressRow>> = attemptDao.observeChapterProgress()

    fun observeAllChaptersWithCounts(): Flow<List<ChapterWithCount>> =
        chapterDao.observeAllWithCounts()

    fun observeChapterPractice(chapterId: Long): Flow<List<ChapterPracticeRow>> =
        attemptDao.observeChapterPractice(chapterId)

    /** 重做本章节所有题：清空本章节作答记录。 */
    suspend fun clearChapterAttempts(chapterId: Long) = attemptDao.deleteByChapter(chapterId)

    /** 仅重做错题：清空最近一次答错的题的作答记录。 */
    suspend fun clearChapterWrongAttempts(chapterId: Long) = attemptDao.deleteWrongByChapter(chapterId)

    /**
     * 每道题最近一次作答记录（questionId -> attempt）。
     * 题号多时分批查，避免 SQLite 变量数上限。
     */
    suspend fun getLatestAttempts(questionIds: List<Long>): Map<Long, AttemptEntity> {
        if (questionIds.isEmpty()) return emptyMap()
        val latest = mutableMapOf<Long, AttemptEntity>()
        questionIds.distinct().chunked(400).forEach { chunk ->
            attemptDao.getAttemptsForQuestions(chunk).forEach { attempt ->
                val old = latest[attempt.questionId]
                if (old == null ||
                    attempt.answeredAt > old.answeredAt ||
                    (attempt.answeredAt == old.answeredAt && attempt.id > old.id)
                ) {
                    latest[attempt.questionId] = attempt
                }
            }
        }
        return latest
    }

    fun observeFavoriteRows(): Flow<List<FavoriteQuestionRow>> = questionDao.observeFavoriteRows()

    fun observeChapterStats(): Flow<List<ChapterStat>> = attemptDao.observeChapterStats()

    /** 做题历史（最近 300 条，按次）。 */
    fun observeRecentHistory(): Flow<List<AttemptHistoryRow>> = attemptDao.observeRecentHistory()

    /** 按题统计：每题对几次、错几次、正确率。 */
    fun observeQuestionStats(): Flow<List<QuestionStatRow>> = attemptDao.observeQuestionStats()

    suspend fun countAttempts(): Int = attemptDao.countAll()

    // ---------- 出题 ----------

    private suspend fun toBundles(questions: List<QuestionEntity>): List<QuestionBundle> =
        questions.map { question ->
            val id = question.id
            QuestionBundle(
                question = question,
                options = optionDao.getByQuestion(id),
                note = noteDao.getByQuestion(id)?.content.orEmpty(),
                tags = tagDao.getNamesForQuestion(id),
            )
        }

    /** 按章节出题。random=true 走 SQL RANDOM()。 */
    suspend fun startQuizByChapter(
        chapterId: Long,
        count: Int,
        random: Boolean,
    ): List<QuestionBundle> {
        val picked = if (random) {
            questionDao.pickRandomByChapter(chapterId, count)
        } else {
            questionDao.pickByChapter(chapterId, ordered = 1, limit = count)
        }
        return toBundles(picked)
    }

    /**
     * 做题界面「从某题开始连续作答」：按做题界面同样的筛选条件取题，再按题号顺序返回。
     * filterType 空 = 不限题型；filterCategory：all / wrong / favorite / undone。
     */
    suspend fun startQuizChapterFiltered(
        chapterId: Long,
        filterType: String,
        filterCategory: String,
        limit: Int,
    ): List<QuestionBundle> {
        val rows = attemptDao.getChapterPractice(chapterId)
        val filtered = rows.filter { row ->
            (filterType.isBlank() || row.question.type == filterType) &&
                when (filterCategory) {
                    "wrong" -> row.lastCorrect == 0
                    "favorite" -> row.question.favorite
                    "undone" -> row.lastCorrect == null
                    else -> true
                }
        }
        val picked = if (limit in 1 until filtered.size) filtered.take(limit) else filtered
        return toBundles(picked.map { it.question })
    }

    /** 错题本出题：不传章节就跨全部章节。 */
    suspend fun startQuizWrongBook(limit: Int, chapterId: Long = -1): List<QuestionBundle> {
        val picked = if (chapterId < 0) {
            attemptDao.pickWrongQuestions(limit)
        } else {
            attemptDao.pickWrongByChapter(chapterId, limit)
        }
        return toBundles(picked)
    }

    /** 收藏夹出题。 */
    suspend fun startQuizFavorites(limit: Int): List<QuestionBundle> =
        toBundles(questionDao.pickFavorite(limit))

    // ---------- 导入 ----------

    fun observeImportBatches(): Flow<List<ImportBatchEntity>> = importBatchDao.observeRecent()

    /**
     * 把解析好的题整批写进指定学科/章节，返回批次 id（可用于整批撤销）。
     * 整个过程一个事务：要么全进，要么都不进。
     */
    suspend fun importQuestions(
        subjectId: Long,
        chapterId: Long,
        sourceType: String,
        fileName: String?,
        parsed: List<ParsedQuestion>,
    ): Long = db.withTransaction {
        require(parsed.isNotEmpty()) { "没有可导入的题目" }
        val batchId = importBatchDao.insert(
            ImportBatchEntity(
                sourceType = sourceType,
                fileName = fileName,
                subjectId = subjectId,
                chapterId = chapterId,
                questionCount = parsed.size,
            ),
        )
        var nextNumber = questionDao.maxNumber(chapterId)
        parsed.forEach { item ->
            // 残缺的题进草稿箱：不占序号、不出现在题库列表、不参与刷题
            val usable = item.usable
            if (usable) nextNumber += 1
            val questionId = questionDao.insert(
                QuestionEntity(
                    subjectId = subjectId,
                    chapterId = chapterId,
                    type = item.type.name,
                    stem = item.stem,
                    answer = item.answer,
                    analysis = item.analysis,
                    numberInt = if (usable) nextNumber else 0,
                    status = if (usable) "ready" else "draft",
                    importBatchId = batchId,
                ),
            )
            if (item.type.hasOptions && item.options.isNotEmpty()) {
                optionDao.insertAll(
                    item.options.mapIndexed { index, content ->
                        val label = ('A' + index).toString()
                        OptionEntity(
                            questionId = questionId,
                            label = label,
                            content = content,
                            isCorrect = label in item.correctLabels,
                            sortIndex = index,
                        )
                    },
                )
            }
        }
        batchId
    }

    /** 撤销一次导入：删掉这批题，再删批次记录。删完要把受影响章节的序号补齐。 */
    suspend fun rollbackBatch(batchId: Long) {
        db.withTransaction {
            val affectedChapters = questionDao.chapterIdsByBatch(batchId)
            questionDao.deleteByBatch(batchId)
            importBatchDao.deleteById(batchId)
            affectedChapters.forEach { renumberInTransaction(it) }
        }
    }

    // ---------- 备份与题库包 ----------

    /** 导出某个学科的题库包（不含做题进度、作业、AI Key）。 */
    suspend fun buildQuizPack(subjectId: Long): String = withContext(Dispatchers.IO) {
        val subject = subjectDao.getById(subjectId) ?: error("学科不存在")
        val chapters = chapterDao.getBySubject(subjectId)
        val questions = questionDao.getBySubject(subjectId)
        val questionIds = questions.map { it.id }.toSet()
        val options = optionDao.getAll().filter { it.questionId in questionIds }
        val notes = noteDao.getAll().filter { it.questionId in questionIds }
        val links = tagDao.getAllLinks().filter { it.questionId in questionIds }
        val tagIds = links.map { it.tagId }.toSet()
        val tags = tagDao.getAllTags().filter { it.id in tagIds }
        BackupCodec.encode(
            BackupCodec.Data(
                mode = BackupCodec.MODE_QUIZ,
                exportedAt = System.currentTimeMillis(),
                subjects = listOf(subject),
                chapters = chapters,
                questions = questions,
                options = options,
                notes = notes,
                tags = tags,
                links = links,
            ),
        )
    }

    /** 完整备份：题库 + 进度 + 笔记 + 作业，**不含 AI Key**。 */
    suspend fun buildFullBackup(): String = withContext(Dispatchers.IO) {
        BackupCodec.encode(
            BackupCodec.Data(
                mode = BackupCodec.MODE_FULL,
                exportedAt = System.currentTimeMillis(),
                subjects = subjectDao.getAll(),
                chapters = chapterDao.getAll(),
                questions = questionDao.getAll(),
                options = optionDao.getAll(),
                notes = noteDao.getAll(),
                tags = tagDao.getAllTags(),
                links = tagDao.getAllLinks(),
                attempts = attemptDao.getAll(),
                homeworks = homeworkDao.getAll(),
            ),
        )
    }

    /**
     * 恢复/导入。题库包是**追加**一个新学科；完整备份是**覆盖**全部数据。
     * 返回导进来的数量，供界面提示。
     */
    suspend fun restoreBackup(json: String): BackupCodec.Data = withContext(Dispatchers.IO) {
        val data = BackupCodec.decode(json)
        if (data.mode == BackupCodec.MODE_FULL) {
            db.clearAllTables()
            data.subjects.forEach { subjectDao.insert(it) }
            data.chapters.forEach { chapterDao.insert(it) }
            data.questions.forEach { questionDao.insert(it) }
            if (data.options.isNotEmpty()) optionDao.insertAll(data.options)
            data.notes.forEach { noteDao.upsert(it) }
            data.tags.forEach { tagDao.insert(it) }
            data.links.forEach { tagDao.insertLink(it) }
            data.attempts.forEach { attemptDao.insert(it) }
            data.homeworks.forEach { homeworkDao.insert(it) }
        } else {
            db.withTransaction {
                val subject = data.subjects.firstOrNull()
                    ?: throw BackupCodec.FormatException("题库包里没有学科")
                val newSubjectId = subjectDao.insert(
                    SubjectEntity(
                        name = "${subject.name}（导入）",
                        sortIndex = subject.sortIndex,
                    ),
                )
                val chapterMap = mutableMapOf<Long, Long>()
                data.chapters.forEach { chapter ->
                    chapterMap[chapter.id] = chapterDao.insert(
                        chapter.copy(id = 0, subjectId = newSubjectId),
                    )
                }
                val questionMap = mutableMapOf<Long, Long>()
                data.questions.forEach { question ->
                    val newChapterId = chapterMap[question.chapterId] ?: return@forEach
                    questionMap[question.id] = questionDao.insert(
                        question.copy(
                            id = 0,
                            subjectId = newSubjectId,
                            chapterId = newChapterId,
                            importBatchId = null,
                        ),
                    )
                }
                data.options
                    .filter { it.questionId in questionMap.keys }
                    .forEach { option ->
                        optionDao.insertAll(
                            listOf(option.copy(id = 0, questionId = questionMap.getValue(option.questionId))),
                        )
                    }
                data.notes
                    .filter { it.questionId in questionMap.keys }
                    .forEach { note ->
                        noteDao.upsert(note.copy(id = 0, questionId = questionMap.getValue(note.questionId)))
                    }
                val tagMap = mutableMapOf<Long, Long>()
                data.tags.forEach { tag ->
                    val existing = tagDao.findByName(tag.name)
                    tagMap[tag.id] = existing?.id ?: tagDao.insert(TagEntity(name = tag.name))
                }
                data.links
                    .filter { it.questionId in questionMap.keys }
                    .forEach { link ->
                        val newTagId = tagMap[link.tagId] ?: return@forEach
                        tagDao.insertLink(
                            QuestionTagEntity(
                                questionId = questionMap.getValue(link.questionId),
                                tagId = newTagId,
                            ),
                        )
                    }
            }
        }
        data
    }

    fun observeHomeworks(): Flow<List<HomeworkEntity>> = homeworkDao.observeAll()

    suspend fun saveHomework(entity: HomeworkEntity): Long {
        return if (entity.id == 0L) {
            homeworkDao.insert(entity)
        } else {
            homeworkDao.update(entity)
            entity.id
        }
    }

    suspend fun setHomeworkStatus(id: Long, status: String) {
        homeworkDao.setStatus(id, status)
    }

    suspend fun deleteHomework(id: Long) {
        homeworkDao.getById(id)?.let { homeworkDao.delete(it) }
    }

    suspend fun getHomework(id: Long): HomeworkEntity? = homeworkDao.getById(id)

    suspend fun getActiveHomeworks(): List<HomeworkEntity> = homeworkDao.getActive()

    // ---------- 草稿箱 ----------

    fun observeDrafts(): Flow<List<DraftQuestionRow>> = questionDao.observeDrafts()

    fun observeDraftCount(): Flow<Int> = questionDao.observeDraftCount()

    /**
     * 草稿转正：补上章节内序号，状态改为 ready，这样它才会出现在题库和刷题里。
     */
    suspend fun promoteDraft(questionId: Long) {
        val question = questionDao.getById(questionId) ?: return
        val nextNumber = questionDao.maxNumber(question.chapterId) + 1
        questionDao.promote(questionId, nextNumber)
    }

    suspend fun loadQuestion(id: Long): QuestionBundle? {
        val question = questionDao.getById(id) ?: return null
        return QuestionBundle(
            question = question,
            options = optionDao.getByQuestion(id),
            note = noteDao.getByQuestion(id)?.content.orEmpty(),
            tags = tagDao.getNamesForQuestion(id),
        )
    }

    /**
     * 新增或更新一道题，连带选项、笔记、标签一起写，整体在一个事务里。
     * 选项策略：先删后插（选项数量少，简单可靠）。
     */
    suspend fun saveQuestion(draft: QuestionDraft): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val existingId = draft.id

        val questionId: Long = if (existingId == null) {
            val nextNumber = questionDao.maxNumber(draft.chapterId) + 1
            questionDao.insert(
                QuestionEntity(
                    subjectId = draft.subjectId,
                    chapterId = draft.chapterId,
                    type = draft.type.name,
                    stem = draft.stem.trim(),
                    answer = draft.answer.trim(),
                    analysis = draft.analysis.trim(),
                    numberInt = nextNumber,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            val existing = questionDao.getById(existingId)
            if (existing != null) {
                questionDao.update(
                    existing.copy(
                        type = draft.type.name,
                        stem = draft.stem.trim(),
                        answer = draft.answer.trim(),
                        analysis = draft.analysis.trim(),
                        // 草稿保存后仍是草稿，要用户手动"导入题库"才转正
                        status = existing.status,
                        updatedAt = now,
                    ),
                )
            }
            existingId
        }

        // 选项
        optionDao.deleteByQuestion(questionId)
        if (draft.type.hasOptions) {
            val items = draft.optionContents.mapIndexedNotNull { index, content ->
                if (content.isBlank()) return@mapIndexedNotNull null
                val label = ('A' + index).toString()
                OptionEntity(
                    questionId = questionId,
                    label = label,
                    content = content.trim(),
                    isCorrect = label in draft.correctLabels,
                    sortIndex = index,
                )
            }
            if (items.isNotEmpty()) optionDao.insertAll(items)
        }

        // 笔记
        noteDao.deleteByQuestion(questionId)
        if (draft.note.isNotBlank()) {
            noteDao.upsert(
                NoteEntity(
                    questionId = questionId,
                    content = draft.note.trim(),
                    updatedAt = now,
                ),
            )
        }

        // 标签
        tagDao.clearLinksForQuestion(questionId)
        draft.tags
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { name ->
                val tagId = tagDao.findByName(name)?.id ?: tagDao.insert(TagEntity(name = name))
                tagDao.insertLink(QuestionTagEntity(questionId = questionId, tagId = tagId))
            }

        questionId
    }

    suspend fun deleteQuestion(id: Long) {
        val question = questionDao.getById(id) ?: return
        db.withTransaction {
            questionDao.delete(question)
            // 删掉之后，同一章节后面的题整体前移补齐序号
            renumberInTransaction(question.chapterId)
        }
    }

    /** 把某章节的正式题按顺序重排成 1..N（草稿不参与）。 */
    suspend fun renumberChapter(chapterId: Long) {
        db.withTransaction { renumberInTransaction(chapterId) }
    }

    private suspend fun renumberInTransaction(chapterId: Long) {
        val questions = questionDao.getReadyByChapter(chapterId)
        questions.forEachIndexed { index, question ->
            val expected = index + 1
            if (question.numberInt != expected) {
                questionDao.setNumber(question.id, expected)
            }
        }
    }

    suspend fun countAllQuestions(): Int = questionDao.countAll()

    // ---------- 维护工具（压测 / 清空） ----------

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
    }

    /**
     * 演示数据：1 个学科 + 1 个章节 + 6 道题，覆盖全部六种题型。
     * 用途：验收时不用手打六道题就能看到每种题型的样子；也用来验证笔记和标签。
     */
    suspend fun seedDemoData() {
        db.withTransaction {
            val subjectId = subjectDao.insert(SubjectEntity(name = "马克思主义基本原理"))
            val chapterId = chapterDao.insert(
                ChapterEntity(subjectId = subjectId, name = "第一章 世界的物质性"),
            )
            var demoNumber = 0

            suspend fun insertQuestion(
                type: QuestionType,
                stem: String,
                optionContents: List<String> = emptyList(),
                correctLabels: Set<String> = emptySet(),
                answer: String = "",
                analysis: String = "",
                note: String = "",
                tags: List<String> = emptyList(),
            ) {
                val questionId = questionDao.insert(
                    QuestionEntity(
                        subjectId = subjectId,
                        chapterId = chapterId,
                        type = type.name,
                        stem = stem,
                        answer = answer,
                        analysis = analysis,
                        numberInt = ++demoNumber,
                    ),
                )
                if (type.hasOptions && optionContents.isNotEmpty()) {
                    optionDao.insertAll(
                        optionContents.mapIndexed { index, content ->
                            val label = ('A' + index).toString()
                            OptionEntity(
                                questionId = questionId,
                                label = label,
                                content = content,
                                isCorrect = label in correctLabels,
                                sortIndex = index,
                            )
                        },
                    )
                }
                if (note.isNotBlank()) {
                    noteDao.upsert(NoteEntity(questionId = questionId, content = note))
                }
                tags.forEach { tagName ->
                    val tagId = tagDao.findByName(tagName)?.id
                        ?: tagDao.insert(TagEntity(name = tagName))
                    tagDao.insertLink(QuestionTagEntity(questionId = questionId, tagId = tagId))
                }
            }

            insertQuestion(
                type = QuestionType.Single,
                stem = "马克思主义的基石是（　）。",
                optionContents = listOf(
                    "世界是联系和发展的原理",
                    "世界统一于物质的原理",
                    "社会存在决定社会意识的原理",
                    "人民群众创造历史的原理",
                ),
                correctLabels = setOf("B"),
                answer = "B",
                analysis = "辩证唯物主义是整个马克思主义哲学的理论基石，而世界统一于物质是其最根本的出发点。",
                note = "易混：联系与发展是总特征，物质统一性是基石。",
                tags = listOf("易错", "必考"),
            )

            insertQuestion(
                type = QuestionType.Multiple,
                stem = "下列属于唯物辩证法基本规律的有（　）。",
                optionContents = listOf(
                    "对立统一规律",
                    "量变质变规律",
                    "否定之否定规律",
                    "因果必然规律",
                ),
                correctLabels = setOf("A", "B", "C"),
                answer = "ABC",
                analysis = "唯物辩证法三大规律：对立统一、量变质变、否定之否定。因果必然属于辩证法范畴，但不是基本规律。",
                note = "三大规律口诀：对、量、否。",
                tags = listOf("必考"),
            )

            insertQuestion(
                type = QuestionType.Judge,
                stem = "意识是人脑分泌出来的特殊物质。",
                answer = "错",
                analysis = "意识是人脑的机能和属性，是对客观存在的主观映象，不是物质本身。",
                note = "「分泌说」是庸俗唯物主义的典型错误。",
                tags = listOf("易错"),
            )

            insertQuestion(
                type = QuestionType.Blank,
                stem = "实践是认识的____，也是检验认识真理性的唯一标准。",
                answer = "来源|基础|源泉",
                analysis = "实践决定认识：实践是认识的来源、动力、目的和检验标准。",
            )

            insertQuestion(
                type = QuestionType.Short,
                stem = "简述物质与意识的辩证关系。",
                answer = "①物质决定意识，意识是物质的产物和反映；②意识具有能动作用，能够反作用于物质，" +
                    "正确的意识促进事物发展，错误的意识阻碍事物发展；③二者统一于实践。",
                analysis = "主观题按要点给分，记住「决定 + 能动 + 统一于实践」三段式。",
                note = "考试答题时先写结论句再展开。",
                tags = listOf("简答"),
            )

            insertQuestion(
                type = QuestionType.Calc,
                stem = "结合材料，运用矛盾分析法说明为什么建设中要坚持「两点论」与「重点论」的统一。",
                answer = "①矛盾具有普遍性，要求坚持两点论，全面看问题；②矛盾具有特殊性，主要矛盾规定事物发展方向，" +
                    "要求抓重点；③两点论与重点论是统一的，既要全面又要抓关键。",
                analysis = "论述题结构：原理 + 方法论 + 结合材料。缺材料分析会扣分。",
                tags = listOf("论述"),
            )
        }
    }

    /**
     * 生成压测数据：1 个学科 + 若干章节，每题 4 个选项。
     * 仅用于验证列表性能，验收时在「我的 → 测试工具」里触发。
     */
    suspend fun seedFakeData(totalQuestions: Int, perChapter: Int = 100) {
        require(totalQuestions > 0) { "totalQuestions 必须 > 0" }
        db.withTransaction {
            val subjectId = subjectDao.insert(
                SubjectEntity(name = "压测学科 ${System.currentTimeMillis() % 10000}"),
            )
            val chapterCount = (totalQuestions + perChapter - 1) / perChapter
            for (chapterIndex in 0 until chapterCount) {
                val chapterId = chapterDao.insert(
                    ChapterEntity(
                        subjectId = subjectId,
                        name = "第 ${chapterIndex + 1} 章",
                        sortIndex = chapterIndex,
                    ),
                )
                val count = minOf(perChapter, totalQuestions - chapterIndex * perChapter)
                for (i in 0 until count) {
                    val number = chapterIndex * perChapter + i + 1
                    val questionId = questionDao.insert(
                        QuestionEntity(
                            subjectId = subjectId,
                            chapterId = chapterId,
                            type = QuestionType.Single.name,
                            stem = "压测题目 $number：以下关于唯物辩证法的说法，哪一项是正确的？",
                            answer = "B",
                            analysis = "自动生成的压测数据，用于验证列表滚动与查询性能。",
                            numberInt = i + 1,
                        ),
                    )
                    optionDao.insertAll(
                        listOf(
                            OptionEntity(questionId = questionId, label = "A", content = "选项 A 的内容", sortIndex = 0),
                            OptionEntity(questionId = questionId, label = "B", content = "选项 B 的内容（正确）", isCorrect = true, sortIndex = 1),
                            OptionEntity(questionId = questionId, label = "C", content = "选项 C 的内容", sortIndex = 2),
                            OptionEntity(questionId = questionId, label = "D", content = "选项 D 的内容", sortIndex = 3),
                        ),
                    )
                }
            }
        }
    }
}
