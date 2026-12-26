package com.genouka.rarerss.api

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.RemoteException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Rare RSS 外部 API 客户端。
 *
 * 使用前先在接入应用清单声明所需权限（仅用于被 Rare RSS 发现申请的能力，无需申请系统
 * 运行时权限），再 [RareRssClient.connect] 绑定宿主服务。Rare RSS 自行保存按应用授权，
 * 与安装顺序和系统运行时权限状态无关；授权不足、应用内授权被撤销、服务断开或超时都以
 * [RareRssException] 抛出，code 见 [RareRssApiContract]。
 *
 * 所有方法都可能执行 binder 事务；异步方法（[addFeed]、[refreshFeeds]）不会阻塞调用线程。
 */
class RareRssClient private constructor(
    private val appContext: Context,
    private val connection: ServiceConnection,
    private val serviceHolder: AtomicReference<IRareRssApi?>,
    private val closed: AtomicBoolean,
) : Closeable {

    companion object {
        /** 宿主是否已安装且可被发现（依赖本库清单中的 `<queries>` 包可见性声明）。 */
        fun isInstalled(context: Context): Boolean {
            val intent = Intent(RareRssApiContract.ACTION_API).setPackage(RareRssApiContract.WATCH_PACKAGE)
            return context.packageManager.resolveService(intent, 0) != null
        }

        /**
         * 绑定 Rare RSS 服务；宿主未安装、无权绑定或超时抛出 [RareRssApiContract.RESULT_UNAVAILABLE]。
         */
        suspend fun connect(context: Context, timeoutMs: Long = 5_000L): RareRssClient {
            val app = context.applicationContext
            val holder = AtomicReference<IRareRssApi?>(null)
            val deferred = CompletableDeferred<IRareRssApi>()
            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                    val api = IRareRssApi.Stub.asInterface(service)
                    if (api != null) {
                        holder.set(api)
                        deferred.complete(api)
                    } else {
                        deferred.completeExceptionally(
                            RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, "Rare RSS 服务返回空 Binder"),
                        )
                    }
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    holder.set(null)
                }

                override fun onBindingDied(name: ComponentName?) {
                    holder.set(null)
                }
            }

            val intent = Intent(RareRssApiContract.ACTION_API).setPackage(RareRssApiContract.WATCH_PACKAGE)
            val bound = try {
                app.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            } catch (e: SecurityException) {
                false
            }
            if (!bound) {
                throw RareRssException(
                    RareRssApiContract.RESULT_UNAVAILABLE,
                    "无法连接 Rare RSS：未安装或缺少绑定权限",
                )
            }

            return try {
                withTimeout(timeoutMs) { deferred.await() }
                RareRssClient(app, connection, holder, AtomicBoolean(false))
            } catch (e: TimeoutCancellationException) {
                runCatching { app.unbindService(connection) }
                deferred.cancel()
                throw RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, "连接 Rare RSS 超时")
            } catch (e: CancellationException) {
                runCatching { app.unbindService(connection) }
                throw e
            } catch (e: Exception) {
                runCatching { app.unbindService(connection) }
                throw if (e is RareRssException) e
                else RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, e.message ?: "无法连接 Rare RSS")
            }
        }
    }

    private fun requireApi(): IRareRssApi {
        if (closed.get()) {
            throw RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, "RareRssClient 已关闭")
        }
        return serviceHolder.get()
            ?: throw RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, "Rare RSS 服务已断开")
    }

    fun apiVersion(): Int = try {
        requireApi().apiVersion
    } catch (e: RemoteException) {
        throw unavailable()
    }

    fun hasCapability(capability: String): Boolean = try {
        requireApi().hasCapability(capability)
    } catch (e: RemoteException) {
        throw unavailable()
    }

    fun listFeeds(): List<RssFeedInfo> {
        val env = callRaw { listFeeds() }
        return RareRssWire.decodeData(ListSerializer(RssFeedInfo.serializer()), env).orEmpty()
    }

    fun getFeed(feedId: String): RssFeedInfo? {
        val env = callRaw { getFeed(feedId) }
        if (env.code == RareRssApiContract.RESULT_NOT_FOUND) return null
        return RareRssWire.decodeData(RssFeedInfo.serializer(), env)
    }

    fun queryArticles(
        feedId: String? = null,
        starredOnly: Boolean = false,
        unreadOnly: Boolean = false,
        mediaOnly: Boolean = false,
        text: String? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): RssArticlePage {
        val env = callRaw { queryArticles(feedId, starredOnly, unreadOnly, mediaOnly, text, limit, offset) }
        return RareRssWire.decodeData(RssArticlePage.serializer(), env)
            ?: throw RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, "响应缺少 data")
    }

    /** null 表示不修改该字段；searchUrl 传空串表示清除。 */
    fun updateFeed(
        feedId: String,
        title: String? = null,
        group: String? = null,
        searchUrl: String? = null,
    ): RssFeedInfo {
        val env = callRaw { updateFeed(feedId, title, group, searchUrl) }
        return RareRssWire.decodeData(RssFeedInfo.serializer(), env)
            ?: throw RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, "响应缺少 data")
    }

    fun removeFeed(feedId: String): Boolean {
        val env = callRaw { removeFeed(feedId) }
        if (env.code == RareRssApiContract.RESULT_NOT_FOUND) return false
        return RareRssWire.decodeData(Boolean.serializer(), env) ?: false
    }

    /** read / starred 传 null 表示不改该状态。 */
    fun setArticleState(guid: String, read: Boolean? = null, starred: Boolean? = null): Boolean {
        val readState = when (read) {
            null -> RareRssApiContract.STATE_UNCHANGED
            true -> RareRssApiContract.STATE_TRUE
            false -> RareRssApiContract.STATE_FALSE
        }
        val starredState = when (starred) {
            null -> RareRssApiContract.STATE_UNCHANGED
            true -> RareRssApiContract.STATE_TRUE
            false -> RareRssApiContract.STATE_FALSE
        }
        val env = callRaw { setArticleState(guid, readState, starredState) }
        if (env.code == RareRssApiContract.RESULT_NOT_FOUND) return false
        return RareRssWire.decodeData(Boolean.serializer(), env) ?: false
    }

    fun listSchedules(): List<RssScheduleInfo> {
        val env = callRaw { listSchedules() }
        return RareRssWire.decodeData(ListSerializer(RssScheduleInfo.serializer()), env).orEmpty()
    }

    /** feedIds 为空表示定时刷新全部订阅；intervalMinutes 范围 15..10080。 */
    fun setSchedule(
        taskId: String,
        feedIds: List<String> = emptyList(),
        intervalMinutes: Int = 60,
        enabled: Boolean = true,
    ): RssScheduleInfo {
        val feedIdsJson = RareRssWire.encode(ListSerializer(String.serializer()), feedIds)
        val env = callRaw { setSchedule(taskId, feedIdsJson, intervalMinutes, enabled) }
        return RareRssWire.decodeData(RssScheduleInfo.serializer(), env)
            ?: throw RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, "响应缺少 data")
    }

    fun removeSchedule(taskId: String): Boolean {
        val env = callRaw { removeSchedule(taskId) }
        if (env.code == RareRssApiContract.RESULT_NOT_FOUND) return false
        return RareRssWire.decodeData(Boolean.serializer(), env) ?: false
    }

    /** 添加订阅并抓取首篇文章（需 MANAGE_FEEDS）。 */
    suspend fun addFeed(
        rawUrl: String,
        group: String = "",
        searchUrl: String = "",
    ): RssFeedInfo = awaitCallback(RssFeedInfo.serializer()) { callback ->
        requireApi().addFeed(rawUrl, group, searchUrl, callback)
    }

    /** 刷新指定订阅（feedIds 为空或 null 表示全部；需 MANAGE_FEEDS）。 */
    suspend fun refreshFeeds(feedIds: List<String>? = null): List<RssRefreshResult> {
        val json = if (feedIds == null) {
            ""
        } else {
            RareRssWire.encode(ListSerializer(String.serializer()), feedIds)
        }
        return awaitCallback(ListSerializer(RssRefreshResult.serializer())) { callback ->
            requireApi().refreshFeeds(json, callback)
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        serviceHolder.set(null)
        runCatching { appContext.unbindService(connection) }
    }

    private fun callRaw(block: IRareRssApi.() -> String?): RssApiEnvelope {
        val raw = try {
            requireApi().block()
        } catch (e: RemoteException) {
            throw unavailable()
        }
        return try {
            RareRssWire.decodeEnvelope(raw)
        } catch (e: Exception) {
            throw RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, e.message ?: "无法解析响应")
        }
    }

    private suspend fun <T> awaitCallback(
        serializer: KSerializer<T>,
        invoke: (IRareRssCallback) -> Unit,
    ): T = suspendCancellableCoroutine { cont ->
        val callback = object : IRareRssCallback.Stub() {
            override fun onResult(code: Int, dataJson: String?, message: String?) {
                if (!cont.isActive) return
                try {
                    val env = RareRssWire.decodeEnvelope(dataJson)
                    if (env.code != RareRssApiContract.RESULT_OK) {
                        cont.resumeWithException(RareRssException(env.code, env.message.ifBlank { message.orEmpty() }))
                        return
                    }
                    val value = RareRssWire.decodeData(serializer, env)
                        ?: throw RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, "响应缺少 data")
                    cont.resume(value)
                } catch (e: Exception) {
                    cont.resumeWithException(
                        if (e is RareRssException) e
                        else RareRssException(RareRssApiContract.RESULT_INTERNAL_ERROR, e.message ?: "无法解析响应"),
                    )
                }
            }
        }
        try {
            invoke(callback)
        } catch (e: RareRssException) {
            if (cont.isActive) cont.resumeWithException(e)
        } catch (e: RemoteException) {
            if (cont.isActive) cont.resumeWithException(unavailable())
        }
    }

    private fun unavailable(): RareRssException =
        RareRssException(RareRssApiContract.RESULT_UNAVAILABLE, "Rare RSS 服务通信失败")
}
