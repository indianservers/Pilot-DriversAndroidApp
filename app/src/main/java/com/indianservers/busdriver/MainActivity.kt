package com.indianservers.busdriver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.room.Room
import androidx.lifecycle.lifecycleScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.indianservers.busdriver.data.local.database.BusDriverDatabase
import com.indianservers.busdriver.app.ServiceLocator
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.preferences.BroadcastStatePreferences
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.SessionPreferences
import com.indianservers.busdriver.data.preferences.TrackingStatePreferences
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.data.remote.network.TokenProvider
import com.indianservers.busdriver.data.repository.AuthRepository
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.security.DataStoreSecureStoragePlaceholder
import com.indianservers.busdriver.service.location.LocationServiceController
import com.indianservers.busdriver.service.sync.NetworkSyncScheduler
import com.indianservers.busdriver.ui.main.AppNavigation
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.utils.LocationThrottler
import com.indianservers.busdriver.utils.SequenceNumberGenerator
import com.indianservers.busdriver.utils.TripStateMachine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val deviceUtils = DeviceUtils(applicationContext)
        val settingsPreferences = SettingsPreferences(applicationContext)
        val settingsRepository = SettingsRepository(settingsPreferences)
        val secureStorage = DataStoreSecureStoragePlaceholder(applicationContext)
        val sessionPreferences = SessionPreferences(
            context = applicationContext,
            secureStorage = secureStorage
        )
        val sessionManager = SessionManager(
            sessionPreferences = sessionPreferences,
            secureStorage = secureStorage
        )
        val tokenProvider = TokenProvider(
            sessionManager = sessionManager,
            appScope = lifecycleScope
        )
        val dynamicRetrofitFactory = DynamicRetrofitFactory(
            settingsPreferences = settingsPreferences,
            tokenProvider = tokenProvider,
            deviceUtils = deviceUtils
        )
        val authRepository = AuthRepository(
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            deviceUtils = deviceUtils
        )
        val database = Room.databaseBuilder(
            applicationContext,
            BusDriverDatabase::class.java,
            "bus_driver.db"
        )
            .fallbackToDestructiveMigration(true)
            .build()
        val busConfigRepository = BusConfigRepository(
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            busConfigDao = database.busConfigDao()
        )
        val trackingStatePreferences = TrackingStatePreferences(applicationContext)
        val broadcastStatePreferences = BroadcastStatePreferences(applicationContext)
        val locationServiceController = LocationServiceController(applicationContext)
        val locationRepository = LocationRepository(
            context = applicationContext,
            sessionManager = sessionManager,
            trackingStatePreferences = trackingStatePreferences,
            locationServiceController = locationServiceController
        )
        val locationQueueRepository = LocationQueueRepository(
            locationUpdateDao = database.locationUpdateDao(),
            syncLogDao = database.syncLogDao()
        )
        val networkSyncScheduler = NetworkSyncScheduler(applicationContext)
        val syncRepository = SyncRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            locationQueueRepository = locationQueueRepository,
            sessionManager = sessionManager
        )
        ServiceLocator.initialize(
            locationQueueRepository = locationQueueRepository,
            syncRepository = syncRepository,
            networkSyncScheduler = networkSyncScheduler
        )
        networkSyncScheduler.schedulePeriodicSync()
        val locationBroadcastRepository = LocationBroadcastRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            busConfigRepository = busConfigRepository,
            tripDao = database.tripDao(),
            locationRepository = locationRepository,
            locationQueueRepository = locationQueueRepository,
            networkSyncScheduler = networkSyncScheduler,
            broadcastStatePreferences = broadcastStatePreferences,
            sequenceNumberGenerator = SequenceNumberGenerator(broadcastStatePreferences),
            locationThrottler = LocationThrottler()
        )
        val tripRepository = TripRepository(
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            tripDao = database.tripDao(),
            busConfigRepository = busConfigRepository,
            locationRepository = locationRepository,
            locationBroadcastRepository = locationBroadcastRepository,
            broadcastStatePreferences = broadcastStatePreferences,
            deviceUtils = deviceUtils,
            tripStateMachine = TripStateMachine()
        )

        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface {
                    AppNavigation(
                        settingsRepository = settingsRepository,
                        sessionManager = sessionManager,
                        authRepository = authRepository,
                        busConfigRepository = busConfigRepository,
                        locationRepository = locationRepository,
                        locationBroadcastRepository = locationBroadcastRepository,
                        locationQueueRepository = locationQueueRepository,
                        syncRepository = syncRepository,
                        tripRepository = tripRepository,
                        locationServiceController = locationServiceController,
                        deviceUtils = deviceUtils
                    )
                }
            }
        }
    }
}
