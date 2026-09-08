package com.solarflare.app.data.network

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit

object NetworkModule {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val okHttpClient: OkHttpClient by lazy {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 5
            maxRequestsPerHost = 5
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(120, TimeUnit.SECONDS) 
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .callTimeout(300, TimeUnit.SECONDS) // 5 minutes!
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val noaaApi: NoaaApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://services.swpc.noaa.gov/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(NoaaApiService::class.java)
    }

    val weatherApi: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/data/2.5/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(WeatherApiService::class.java)
    }

    private var repoInstance: com.solarflare.app.data.repository.SpaceWeatherRepository? = null

    fun getSpaceWeatherRepository(context: android.content.Context): com.solarflare.app.data.repository.SpaceWeatherRepository {
        return repoInstance ?: synchronized(this) {
            repoInstance ?: com.solarflare.app.data.repository.SpaceWeatherRepository(noaaApi, weatherApi, context.applicationContext).also {
                repoInstance = it
            }
        }
    }
}
