package com.tcnzhou.ezstudy.data.importer

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 本地 OCR（ML Kit 中文识别，bundled 模型）。
 *
 * 完全离线、不限量、不花钱——这是"半自动导入"的地基：
 * 先认出文字，再交给 [QuestionParser] 按题号/选项/答案规则切题。
 *
 * 注意：识别质量取决于拍照质量。公式、图表、手写体基本会丢，
 * 所以导入后要走"待校对"流程人工过一遍。
 */
object OcrReader {

    private val recognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }

    /** 识别一张图，返回纯文本（按行）。失败抛异常，由调用方提示。 */
    suspend fun recognize(context: Context, uri: Uri): String = suspendCancellableCoroutine { cont ->
        try {
            val image = InputImage.fromFilePath(context, uri)
            recognizer.process(image)
                .addOnSuccessListener { result -> cont.resume(result.text) }
                .addOnFailureListener { error ->
                    cont.resumeWithException(error)
                }
        } catch (e: Exception) {
            cont.resumeWithException(e)
        }
    }

    /**
     * 识别多张图并按顺序拼接。
     * 用途：一道题跨两页、或者长截图被切成几张时，拼起来再切题。
     */
    suspend fun recognizeAll(context: Context, uris: List<Uri>): String {
        val builder = StringBuilder()
        uris.forEachIndexed { index, uri ->
            if (index > 0) builder.append("\n")
            builder.append(recognize(context, uri))
        }
        return builder.toString()
    }
}
