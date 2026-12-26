package com.pracely.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.pracely.core.BuildConfig
import com.pracely.core.common.AppDispatchers
import com.pracely.core.common.DefaultAppDispatchers
import com.pracely.core.database.PracelyDatabase
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.core.datastore.UserPreferencesRepositoryImpl
import com.pracely.core.network.NetworkDefaults
import com.pracely.core.network.UserAgentInterceptor
import com.pracely.core.notification.NotificationDispatcher
import com.pracely.core.notification.NotificationDispatcherImpl
import com.pracely.core.repository.RefreshCoordinatorImpl
import com.pracely.core.repository.ShipmentReadRepositoryImpl
import com.pracely.core.repository.ShipmentWriteRepositoryImpl
import com.pracely.courier.allcargo.AllcargoCourierProvider
import com.pracely.courier.bluedart.BlueDartCourierProvider
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.dtdc.DtdcCourierProvider
import com.pracely.courier.ekart.EkartCourierProvider
import com.pracely.courier.gati.GatiCourierProvider
import com.pracely.courier.indiapost.IndiaPostCourierProvider
import com.pracely.courier.registry.DefaultCourierRegistry
import com.pracely.courier.shadowfax.ShadowfaxCourierProvider
import com.pracely.courier.shreemaruti.ShreeMarutiCourierProvider
import com.pracely.courier.stcourier.StCourierCourierProvider
import com.pracely.courier.trackon.TrackonCourierProvider
import com.pracely.courier.valmo.ValmoCourierProvider
import com.pracely.courier.xpressbees.XpressbeesCourierProvider
import com.pracely.courier.zopoxo.ZopoxoCourierProvider
import com.pracely.domain.courier.CourierRegistry
import com.pracely.domain.extraction.ShipmentExtractor
import com.pracely.domain.repository.RefreshCoordinator
import com.pracely.domain.repository.ShipmentReadRepository
import com.pracely.domain.repository.ShipmentWriteRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import javax.inject.Singleton

private val Context.pracelyDataStore by preferencesDataStore(name = "pracely_prefs")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PracelyDatabase =
        Room.databaseBuilder(context, PracelyDatabase::class.java, "pracely.db")
            .apply { PracelyDatabase.ALL_MIGRATIONS.forEach { addMigrations(it) } }
            .apply {
                // Release builds must ship explicit migrations; wiping user data is
                // acceptable only during development.
                if (BuildConfig.DEBUG) fallbackToDestructiveMigration(dropAllTables = true)
            }
            .build()

    @Provides fun provideShipmentDao(db: PracelyDatabase) = db.shipmentDao()

    @Provides fun provideTrackingEventDao(db: PracelyDatabase) = db.trackingEventDao()
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.pracelyDataStore
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient {
        val builder = NetworkDefaults.okHttpBuilder()
            .addInterceptor(UserAgentInterceptor())
        // Debug-only: OkHttp's BASIC level logs full URLs, and courier URLs carry the
        // tracking number as a query parameter. Never attach this in release builds.
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC },
            )
        }
        return builder.build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreBindModule {
    @Binds
    @Singleton
    abstract fun bindDispatchers(impl: DefaultAppDispatchers): AppDispatchers

    @Binds
    @Singleton
    abstract fun bindPreferences(impl: UserPreferencesRepositoryImpl): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindReadRepository(impl: ShipmentReadRepositoryImpl): ShipmentReadRepository

    @Binds
    @Singleton
    abstract fun bindWriteRepository(impl: ShipmentWriteRepositoryImpl): ShipmentWriteRepository

    @Binds
    @Singleton
    abstract fun bindRefreshCoordinator(impl: RefreshCoordinatorImpl): RefreshCoordinator

    @Binds
    @Singleton
    abstract fun bindNotificationDispatcher(impl: NotificationDispatcherImpl): NotificationDispatcher
}

@Module
@InstallIn(SingletonComponent::class)
object CourierBindingModule {
    @Provides
    @Singleton
    fun provideCourierRegistry(
        okHttpClient: OkHttpClient,
        dispatchers: AppDispatchers,
    ): CourierRegistry {
        // Registration order = integration priority (API_SPEC.md); the registry
        // breaks detection-confidence ties in this order.
        return DefaultCourierRegistry(
            providers = listOf(
                DelhiveryCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                EkartCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                BlueDartCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                DtdcCourierProvider(
                    httpClient = okHttpClient,
                    ioDispatcher = dispatchers.io,
                    proxyBaseUrl = BuildConfig.PROXY_BASE_URL,
                ),
                XpressbeesCourierProvider(),
                ShadowfaxCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                ValmoCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                GatiCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                AllcargoCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                ShreeMarutiCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                StCourierCourierProvider(),
                TrackonCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
                IndiaPostCourierProvider(),
                ZopoxoCourierProvider(httpClient = okHttpClient, ioDispatcher = dispatchers.io),
            ),
        )
    }

    @Provides
    @Singleton
    fun provideShipmentExtractor(registry: CourierRegistry): ShipmentExtractor =
        ShipmentExtractor(registry)
}
