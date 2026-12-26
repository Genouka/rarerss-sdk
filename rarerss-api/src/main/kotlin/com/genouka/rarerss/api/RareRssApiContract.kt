package com.genouka.rarerss.api

/**
 * Rare RSS 对外 API 的公共契约：版本、结果码、能力名、权限名与服务器限制。
 */
object RareRssApiContract {
    /** 当前 AIDL 接口版本；新增方法时递增。 */
    const val API_VERSION = 1

    const val WATCH_PACKAGE = "com.genouka.rarerss.watch"
    const val ACTION_API = "com.genouka.rarerss.watch.action.API"
    const val SERVICE_CLASS = "com.genouka.rarerss.watch.service.RareRssApiService"

    /** [IRareRssCallback.onResult] 与信封中的结果码。 */
    const val RESULT_OK = 0
    const val RESULT_PERMISSION_DENIED = 1
    const val RESULT_NOT_FOUND = 2
    const val RESULT_INVALID_ARGUMENT = 3
    const val RESULT_ALREADY_EXISTS = 4
    const val RESULT_CONSENT_REQUIRED = 5
    const val RESULT_LIMIT_EXCEEDED = 6
    const val RESULT_NETWORK_FAILED = 7
    const val RESULT_STORAGE_FAILED = 8
    const val RESULT_SCHEDULE_FAILED = 9
    const val RESULT_INTERNAL_ERROR = 10

    /** 仅客户端本地使用的错误码：未绑定、服务断开或超时。 */
    const val RESULT_UNAVAILABLE = -1

    /**
     * 能力名与手表宿主的自定义权限。权限声明用于发现调用方（`requestedPermissions`）与旧版兼容；
     * 实际授权由 Rare RSS 自管，不依赖系统运行时权限状态。
     */
    const val CAPABILITY_READ = "read"
    const val CAPABILITY_MANAGE = "manage"
    const val CAPABILITY_SCHEDULE = "schedule"

    const val PERMISSION_READ_FEEDS = "com.genouka.rarerss.watch.permission.READ_FEEDS"
    const val PERMISSION_MANAGE_FEEDS = "com.genouka.rarerss.watch.permission.MANAGE_FEEDS"
    const val PERMISSION_MANAGE_SCHEDULES = "com.genouka.rarerss.watch.permission.MANAGE_SCHEDULES"

    const val MAX_ARTICLES_PER_QUERY = 200
    const val MAX_FEEDS_PER_SCHEDULE = 200
    const val MAX_SCHEDULES_PER_APP = 20
    const val MAX_TOTAL_SCHEDULES = 100
    const val MIN_SCHEDULE_INTERVAL_MINUTES = 15
    const val MAX_SCHEDULE_INTERVAL_MINUTES = 7 * 24 * 60

    /** setArticleState 的 readState / starredState 取值。 */
    const val STATE_UNCHANGED = -1
    const val STATE_FALSE = 0
    const val STATE_TRUE = 1

    fun permissionFor(capability: String): String? = when (capability) {
        CAPABILITY_READ -> PERMISSION_READ_FEEDS
        CAPABILITY_MANAGE -> PERMISSION_MANAGE_FEEDS
        CAPABILITY_SCHEDULE -> PERMISSION_MANAGE_SCHEDULES
        else -> null
    }

    fun allPermissions(): List<String> = listOf(
        PERMISSION_READ_FEEDS,
        PERMISSION_MANAGE_FEEDS,
        PERMISSION_MANAGE_SCHEDULES,
    )
}
