package com.tcnzhou.ezstudy.data.backup

import com.tcnzhou.ezstudy.data.local.AttemptEntity
import com.tcnzhou.ezstudy.data.local.ChapterEntity
import com.tcnzhou.ezstudy.data.local.HomeworkEntity
import com.tcnzhou.ezstudy.data.local.NoteEntity
import com.tcnzhou.ezstudy.data.local.OptionEntity
import com.tcnzhou.ezstudy.data.local.QuestionEntity
import com.tcnzhou.ezstudy.data.local.QuestionTagEntity
import com.tcnzhou.ezstudy.data.local.SubjectEntity
import com.tcnzhou.ezstudy.data.local.TagEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * 备份/题库包的编解码。
 *
 * 都是纯 JSON（不打包图片之前够用），扩展名 `.ezq`（题库包）/`.ezb`（完整备份）。
 * 包里**不包含** AI Key 等设置项——发给朋友不会泄露。
 */
object BackupCodec {

    const val FORMAT = "ezstudy"
    const val VERSION = 1
    const val MODE_QUIZ = "quiz"
    const val MODE_FULL = "full"

    data class Data(
        val mode: String,
        val exportedAt: Long,
        val subjects: List<SubjectEntity> = emptyList(),
        val chapters: List<ChapterEntity> = emptyList(),
        val questions: List<QuestionEntity> = emptyList(),
        val options: List<OptionEntity> = emptyList(),
        val notes: List<NoteEntity> = emptyList(),
        val tags: List<TagEntity> = emptyList(),
        val links: List<QuestionTagEntity> = emptyList(),
        val attempts: List<AttemptEntity> = emptyList(),
        val homeworks: List<HomeworkEntity> = emptyList(),
    )

    class FormatException(message: String) : Exception(message)

    fun encode(data: Data): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("mode", data.mode)
        root.put("exportedAt", data.exportedAt)

        root.put("subjects", JSONArray().apply {
            data.subjects.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("sortIndex", item.sortIndex)
                    put("createdAt", item.createdAt)
                })
            }
        })
        root.put("chapters", JSONArray().apply {
            data.chapters.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subjectId", item.subjectId)
                    put("name", item.name)
                    put("sortIndex", item.sortIndex)
                })
            }
        })
        root.put("questions", JSONArray().apply {
            data.questions.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subjectId", item.subjectId)
                    put("chapterId", item.chapterId)
                    put("type", item.type)
                    put("stem", item.stem)
                    put("answer", item.answer)
                    put("analysis", item.analysis)
                    put("difficulty", item.difficulty)
                    put("status", item.status)
                    put("numberInt", item.numberInt)
                    put("favorite", item.favorite)
                    put("createdAt", item.createdAt)
                    put("updatedAt", item.updatedAt)
                })
            }
        })
        root.put("options", JSONArray().apply {
            data.options.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("questionId", item.questionId)
                    put("label", item.label)
                    put("content", item.content)
                    put("isCorrect", item.isCorrect)
                    put("sortIndex", item.sortIndex)
                })
            }
        })
        root.put("notes", JSONArray().apply {
            data.notes.forEach { item ->
                put(JSONObject().apply {
                    put("questionId", item.questionId)
                    put("content", item.content)
                    put("updatedAt", item.updatedAt)
                })
            }
        })
        root.put("tags", JSONArray().apply {
            data.tags.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                })
            }
        })
        root.put("links", JSONArray().apply {
            data.links.forEach { item ->
                put(JSONObject().apply {
                    put("questionId", item.questionId)
                    put("tagId", item.tagId)
                })
            }
        })
        root.put("attempts", JSONArray().apply {
            data.attempts.forEach { item ->
                put(JSONObject().apply {
                    put("questionId", item.questionId)
                    put("answeredAt", item.answeredAt)
                    put("isCorrect", item.isCorrect)
                    put("selfRating", item.selfRating ?: "")
                    put("durationMs", item.durationMs)
                    put("userAnswer", item.userAnswer)
                })
            }
        })
        root.put("homeworks", JSONArray().apply {
            data.homeworks.forEach { item ->
                put(JSONObject().apply {
                    put("platform", item.platform)
                    put("course", item.course)
                    put("title", item.title)
                    put("dueAt", item.dueAt)
                    put("status", item.status)
                    put("note", item.note)
                    put("createdAt", item.createdAt)
                })
            }
        })
        return root.toString()
    }

    fun decode(json: String): Data {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw FormatException("不是有效的备份文件（解析失败）")
        }
        if (root.optString("format") != FORMAT) {
            throw FormatException("不是 EZstudy 的备份文件")
        }
        val version = root.optInt("version", 0)
        if (version > VERSION) {
            throw FormatException("备份来自更新版本的 App（v$version），当前只支持到 v$VERSION")
        }
        if (version < 1) throw FormatException("备份版本号缺失")

        val mode = root.optString("mode", MODE_FULL)
        fun array(name: String): JSONArray = root.optJSONArray(name) ?: JSONArray()

        val subjects = array("subjects").mapObjects { o ->
            SubjectEntity(
                id = o.optLong("id"),
                name = o.optString("name"),
                sortIndex = o.optInt("sortIndex"),
                createdAt = o.optLong("createdAt"),
            )
        }
        val chapters = array("chapters").mapObjects { o ->
            ChapterEntity(
                id = o.optLong("id"),
                subjectId = o.optLong("subjectId"),
                name = o.optString("name"),
                sortIndex = o.optInt("sortIndex"),
            )
        }
        val questions = array("questions").mapObjects { o ->
            QuestionEntity(
                id = o.optLong("id"),
                subjectId = o.optLong("subjectId"),
                chapterId = o.optLong("chapterId"),
                type = o.optString("type", "Single"),
                stem = o.optString("stem"),
                answer = o.optString("answer"),
                analysis = o.optString("analysis"),
                difficulty = o.optInt("difficulty", 3),
                status = o.optString("status", "ready"),
                numberInt = o.optInt("numberInt", 0),
                favorite = o.optBoolean("favorite", false),
                createdAt = o.optLong("createdAt"),
                updatedAt = o.optLong("updatedAt"),
            )
        }
        val options = array("options").mapObjects { o ->
            OptionEntity(
                id = o.optLong("id"),
                questionId = o.optLong("questionId"),
                label = o.optString("label"),
                content = o.optString("content"),
                isCorrect = o.optBoolean("isCorrect", false),
                sortIndex = o.optInt("sortIndex"),
            )
        }
        val notes = array("notes").mapObjects { o ->
            NoteEntity(
                questionId = o.optLong("questionId"),
                content = o.optString("content"),
                updatedAt = o.optLong("updatedAt"),
            )
        }
        val tags = array("tags").mapObjects { o ->
            TagEntity(id = o.optLong("id"), name = o.optString("name"))
        }
        val links = array("links").mapObjects { o ->
            QuestionTagEntity(questionId = o.optLong("questionId"), tagId = o.optLong("tagId"))
        }
        val attempts = array("attempts").mapObjects { o ->
            AttemptEntity(
                questionId = o.optLong("questionId"),
                answeredAt = o.optLong("answeredAt"),
                isCorrect = o.optBoolean("isCorrect", false),
                selfRating = o.optString("selfRating").ifBlank { null },
                durationMs = o.optLong("durationMs"),
                userAnswer = o.optString("userAnswer"),
            )
        }
        val homeworks = array("homeworks").mapObjects { o ->
            HomeworkEntity(
                platform = o.optString("platform"),
                course = o.optString("course"),
                title = o.optString("title"),
                dueAt = o.optLong("dueAt"),
                status = o.optString("status", "active"),
                note = o.optString("note"),
                leadMinutes = "",
                createdAt = o.optLong("createdAt"),
            )
        }

        return Data(
            mode = mode,
            exportedAt = root.optLong("exportedAt"),
            subjects = subjects,
            chapters = chapters,
            questions = questions,
            options = options,
            notes = notes,
            tags = tags,
            links = links,
            attempts = attempts,
            homeworks = homeworks,
        )
    }

    private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        (0 until length()).mapNotNull { index -> optJSONObject(index)?.let(transform) }
}
