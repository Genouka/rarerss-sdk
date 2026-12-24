package com.genouka.rarerss.api

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** 信封与数据 JSON 编解码；宿主与客户端共用。 */
object RareRssWire {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun decodeEnvelope(raw: String?): RssApiEnvelope {
        if (raw.isNullOrBlank()) throw IllegalArgumentException("响应为空")
        return json.decodeFromString(RssApiEnvelope.serializer(), raw)
    }

    fun ok(data: JsonElement? = null, message: String = ""): String =
        json.encodeToString(
            RssApiEnvelope.serializer(),
            RssApiEnvelope(RareRssApiContract.RESULT_OK, message, data),
        )

    fun <T> ok(serializer: KSerializer<T>, value: T, message: String = ""): String =
        json.encodeToString(
            RssApiEnvelope.serializer(),
            RssApiEnvelope(
                RareRssApiContract.RESULT_OK,
                message,
                json.encodeToJsonElement(serializer, value),
            ),
        )

    fun error(code: Int, message: String, data: JsonElement? = null): String =
        json.encodeToString(
            RssApiEnvelope.serializer(),
            RssApiEnvelope(code, message, data),
        )

    fun <T> encode(serializer: KSerializer<T>, value: T): String =
        json.encodeToString(serializer, value)

    fun <T> decode(serializer: KSerializer<T>, raw: String?): T {
        if (raw.isNullOrBlank()) throw IllegalArgumentException("响应为空")
        return decodeData(serializer, decodeEnvelope(raw))
            ?: throw IllegalArgumentException("响应缺少 data")
    }

    /** 解析信封：非 OK 抛出 [RareRssException]；data 缺失返回 null。 */
    fun <T> decodeData(serializer: KSerializer<T>, envelope: RssApiEnvelope): T? {
        if (envelope.code != RareRssApiContract.RESULT_OK) {
            throw RareRssException(envelope.code, envelope.message)
        }
        val data = envelope.data ?: return null
        return json.decodeFromJsonElement(serializer, data)
    }

    fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return json.decodeFromString(ListSerializer(String.serializer()), raw)
    }
}

/** 宿主返回非 OK 结果码或客户端本地无法连接时抛出。 */
class RareRssException(val code: Int, message: String) : RuntimeException(message)
