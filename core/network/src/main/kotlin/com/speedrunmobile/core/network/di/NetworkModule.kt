package com.speedrunmobile.core.network.di

import com.speedrunmobile.core.network.BuildConfig
import com.speedrunmobile.core.network.NetworkJson
import com.speedrunmobile.core.network.SpeedrunApi
import com.speedrunmobile.core.network.ApiHeaders
import com.speedrunmobile.core.network.interceptor.ApiKeyInterceptor
import com.speedrunmobile.core.network.interceptor.ApiKeyProvider
import com.speedrunmobile.core.network.interceptor.RateLimitInterceptor
import com.speedrunmobile.core.network.interceptor.RetryInterceptor
import com.speedrunmobile.core.network.interceptor.UserAgentInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun json(): Json = NetworkJson.json

    @Provides
    @Singleton
    fun rateLimiter(): RateLimitInterceptor = RateLimitInterceptor()

    @Provides
    @Singleton
    fun okHttpClient(apiKeyProvider: ApiKeyProvider, rateLimiter: RateLimitInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor(BuildConfig.USER_AGENT))
            .addInterceptor(RetryInterceptor())
            // The limiter sits after the retry interceptor so every retry is counted too.
            .addInterceptor(rateLimiter)
            .addInterceptor(ApiKeyInterceptor(apiKeyProvider))
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            redactHeader(ApiHeaders.API_KEY)
                        },
                    )
                }
            }
            .build()

    @Provides
    @Singleton
    fun retrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun speedrunApi(retrofit: Retrofit): SpeedrunApi = retrofit.create(SpeedrunApi::class.java)
}
