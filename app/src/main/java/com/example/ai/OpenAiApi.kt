package com.example.ai

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface OpenAiApi {
    @POST
    suspend fun createChatCompletion(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("HTTP-Referer") referer: String? = null,
        @Header("X-Title") appTitle: String? = null,
        @Body request: ChatCompletionRequest
    ): Response<ChatCompletionResponse>
}

interface OpenAiVisionApi {
    @POST
    suspend fun createMultimodalCompletion(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("HTTP-Referer") referer: String? = null,
        @Header("X-Title") appTitle: String? = null,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): Response<ChatCompletionResponse>
}

object OpenAiClientFactory {
    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        // Deliberately omit body logging so user messages and API keys are never written to logs.
        OkHttpClient.Builder()
            .connectTimeout(AiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(AiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openai.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val api: OpenAiApi by lazy {
        retrofit.create(OpenAiApi::class.java)
    }

    val visionApi: OpenAiVisionApi by lazy {
        retrofit.create(OpenAiVisionApi::class.java)
    }
}
