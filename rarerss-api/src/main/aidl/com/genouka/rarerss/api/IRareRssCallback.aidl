package com.genouka.rarerss.api;

/** 异步操作回调：code 为 RESULT_*，dataJson 为完整响应信封 JSON。 */
oneway interface IRareRssCallback {
    void onResult(int code, String dataJson, String message);
}
