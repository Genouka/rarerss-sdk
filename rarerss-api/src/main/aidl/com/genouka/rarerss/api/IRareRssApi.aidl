package com.genouka.rarerss.api;

import com.genouka.rarerss.api.IRareRssCallback;

/**
 * Rare RSS 外部 API。每次调用返回一个 JSON 信封字符串：
 *   {"code":0,"message":"","data":...}
 * code 取值见 RareRssApiContract.RESULT_*。
 * 同步方法直接返回信封；addFeed / refreshFeeds 把结果经 IRareRssCallback 回调。
 */
interface IRareRssApi {
    int getApiVersion();
    boolean hasCapability(String capability);

    // 读取（需 READ_FEEDS）
    String listFeeds();
    String getFeed(String feedId);
    String queryArticles(String feedId, boolean starredOnly, boolean unreadOnly, boolean mediaOnly, String text, int limit, int offset);

    // 管理（需 MANAGE_FEEDS）
    String updateFeed(String feedId, String title, String group, String searchUrl);
    String removeFeed(String feedId);
    String setArticleState(String guid, int readState, int starredState);

    // 定时任务（需 MANAGE_SCHEDULES）
    String listSchedules();
    String setSchedule(String taskId, String feedIdsJson, int intervalMinutes, boolean enabled);
    String removeSchedule(String taskId);

    // 异步（需 MANAGE_FEEDS）
    void addFeed(String rawUrl, String group, String searchUrl, IRareRssCallback callback);
    void refreshFeeds(String feedIdsJson, IRareRssCallback callback);
}
