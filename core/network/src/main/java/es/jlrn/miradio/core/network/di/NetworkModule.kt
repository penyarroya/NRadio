package es.jlrn.miradio.core.network.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import es.jlrn.miradio.core.domain.repository.EmisorasRepository
import es.jlrn.miradio.core.network.api.RadioBrowserApi
import es.jlrn.miradio.core.network.repository.EmisorasRepositoryImpl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    internal abstract fun bindEmisorasRepository(impl: EmisorasRepositoryImpl): EmisorasRepository

    companion object {
        @Provides
        @Singleton
        internal fun provideOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .dns(DnsResiliente)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .followSslRedirects(true)
                .followRedirects(true)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("User-Agent", "NRadio-Android/1.0")
                        .build()
                    chain.proceed(req)
                }
                .build()
        }

        @Provides
        @Singleton
        internal fun provideRadioBrowserApi(client: OkHttpClient): RadioBrowserApi {
            val baseUrl = "https://fi1.api." + "radio-browser.info/"
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(RadioBrowserApi::class.java)
        }
    }
}