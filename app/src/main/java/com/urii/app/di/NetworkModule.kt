package com.urii.app.di

import com.urii.app.BuildConfig
import com.urii.app.core.network.AuthInterceptor
import com.urii.app.core.network.HealthApi
import com.urii.app.core.network.NetworkConfig
import com.urii.app.core.network.PersistentCookieJar
import com.urii.app.data.ProvinceApi
import com.urii.app.data.UriiApi
import com.urii.app.data.remote.api.AuthApi
import com.urii.app.feature.pixelstudio.PixelStudioDatabase
import android.content.Context
import androidx.room.Room
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        authInterceptor: AuthInterceptor,
        cookieJar: PersistentCookieJar,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "urii_http_cache"), 10L * 1024L * 1024L))
        .cookieJar(cookieJar)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .retryOnConnectionFailure(true)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @Named("socket")
    fun provideSocketOkHttpClient(
        cookieJar: PersistentCookieJar
    ): OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .pingInterval(25, TimeUnit.SECONDS)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit = Retrofit.Builder()
        .baseUrl(NetworkConfig.apiBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideHealthApi(retrofit: Retrofit): HealthApi =
        retrofit.create(HealthApi::class.java)

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi =
        retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideUriiApi(retrofit: Retrofit): UriiApi =
        retrofit.create(UriiApi::class.java)

    @Provides
    @Singleton
    fun provideProvinceApi(retrofit: Retrofit): ProvinceApi =
        retrofit.create(ProvinceApi::class.java)

    @Provides
    @Singleton
    fun providePixelStudioDatabase(@ApplicationContext context: Context): PixelStudioDatabase =
        Room.databaseBuilder(context, PixelStudioDatabase::class.java, "urii_pixel_studio.db").build()
}
