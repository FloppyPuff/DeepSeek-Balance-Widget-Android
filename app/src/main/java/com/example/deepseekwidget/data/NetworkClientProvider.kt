package com.example.deepseekwidget.data

import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * 共享底层 OkHttp Dispatcher 与低驻留 ConnectionPool
 * 避免 API 查询、版本检查与安装包下载各自维护独立线程池与长保活连接。
 */
object NetworkClientProvider {
    private val sharedConnectionPool = ConnectionPool(
        maxIdleConnections = 2,
        keepAliveDuration = 60L,
        timeUnit = TimeUnit.SECONDS,
    )

    val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .build()
    }
}
