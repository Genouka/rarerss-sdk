package com.genouka.rarerss.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** 订阅源信息（不含内部状态）。 */
@Serializable
data class RssFeedInfo(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val siteUrl: String = "",
    val group: String = "",
    val searchUrl: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val lastFetchedAt: Long = 0,
    val lastError: String = "",
) {
    val displayTitle: String get() = title.ifBlank { url.ifBlank { "未命名订阅" } }
}

/**
 * 文章信息。为适配 Binder 事务上限，contentHtml 最多保留前 100000 字符，
 * summary 最多前 20000 字符；超长内容请通过 article.link 打开原文。
 */
@Serializable
data class RssArticleInfo(
    val guid: String = "",
    val feedId: String = "",
    val title: String = "",
    val link: String = "",
    val author: String = "",
    val publishedAt: Long = 0,
    val summary: String = "",
    val contentHtml: String = "",
    val mediaKind: String = "",
    val mediaUrl: String = "",
    val imageUrl: String = "",
    val mimeType: String = "",
    val durationSec: Long = 0,
    val read: Boolean = false,
    val starred: Boolean = false,
    val fetchedAt: Long = 0,
    val updatedAt: Long = 0,
)

/** 文章分页结果；按 publishedAt 倒序、fetchedAt 倒序排序。 */
@Serializable
data class RssArticlePage(
    val total: Int = 0,
    val offset: Int = 0,
    val limit: Int = 0,
    val items: List<RssArticleInfo> = emptyList(),
)

/** 单源刷新结果；error 为可读错误信息。 */
@Serializable
data class RssRefreshResult(
    val feedId: String = "",
    val ok: Boolean = false,
    val added: Int = 0,
    val total: Int = 0,
    val error: String = "",
)

/** 定时任务信息；taskId 在同一个调用方应用内唯一。 */
@Serializable
data class RssScheduleInfo(
    val taskId: String = "",
    val ownerPackage: String = "",
    val feedIds: List<String> = emptyList(),
    val intervalMinutes: Int = 0,
    val enabled: Boolean = false,
    val createdAt: Long = 0,
    val lastRunAt: Long = 0,
    val nextRunAt: Long = 0,
    val lastError: String = "",
)

/** 所有同步响应与异步回调共用的信封。 */
@Serializable
data class RssApiEnvelope(
    val code: Int = 0,
    val message: String = "",
    val data: JsonElement? = null,
)
