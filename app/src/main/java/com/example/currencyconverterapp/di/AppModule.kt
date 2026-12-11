package com.example.currencyconverterapp.di

import com.example.currencyconverterapp.BuildConfig
import com.example.currencyconverterapp.data.api.ApiService
import com.example.currencyconverterapp.domain.repository.Repository
import com.example.currencyconverterapp.data.repo.RepositoryImpl
import com.example.currencyconverterapp.domain.util.Constants
import com.example.currencyconverterapp.domain.util.DispatcherProvider
import com.example.currencyconverterapp.presentation.viewmodel.CurrencyViewModelFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Provides the HTTP client, rate repository, and ViewModel factory for the Android app.
 *
 * @author Stefan Bayne
 * @since 2022-10-26
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton
    @Provides
    fun provideHttpInterceptor(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("apikey")
        }

        val client = OkHttpClient.Builder().apply {
            addInterceptor { chain ->
                val request = chain.request().newBuilder()
                if (BuildConfig.API_KEY.isNotBlank()) {
                    request.addHeader("apikey", BuildConfig.API_KEY)
                }
                chain.proceed(request.build())
            }
            addInterceptor(loggingInterceptor)
                .callTimeout(25, TimeUnit.SECONDS)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
        }.build()

        return client
    }

    /*
    Api service, Repo, and Dispatchers provides methods.
     */
    @Singleton
    @Provides
    fun provideApiService(): ApiService = Retrofit.Builder()
        .baseUrl(Constants.BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .client(provideHttpInterceptor())
        .build()
        .create(ApiService::class.java)

    @Singleton
    @Provides
    fun provideRepository(apiService: ApiService): Repository = RepositoryImpl(apiService)

    @Singleton
    @Provides
    fun providesDispatcherProvider(): DispatcherProvider = object : DispatcherProvider {
        override val mainCD: CoroutineDispatcher
            get() = Dispatchers.Main
        override val ioCD: CoroutineDispatcher
            get() = Dispatchers.IO
        override val defaultCD: CoroutineDispatcher
            get() = Dispatchers.Default
        override val unconfinedCD: CoroutineDispatcher
            get() = Dispatchers.Unconfined
    }

    @Singleton
    @Provides
    fun provideCurrencyViewModelFactory(
        repository: Repository,
        dispatchers: DispatcherProvider
    ): CurrencyViewModelFactory {
        return CurrencyViewModelFactory(repository, dispatchers)
    }
}
