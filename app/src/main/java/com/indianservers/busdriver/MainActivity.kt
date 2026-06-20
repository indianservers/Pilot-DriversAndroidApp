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
import com.indianservers.busdriver.data.preferences.DiagnosticsPreferences
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.preferences.BroadcastStatePreferences
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.SessionPreferences
import com.indianservers.busdriver.data.preferences.TrackingStatePreferences
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.data.remote.network.TokenProvider
import com.indianservers.busdriver.data.repository.AuthRepository
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.DiagnosticsRepository
import com.indianservers.busdriver.data.repository.DriverMessageRepository
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.data.repository.SafetySyncRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.security.DataStoreSecureStoragePlaceholder
import com.indianservers.busdriver.service.location.LocationServiceController
import com.indianservers.busdriver.service.sync.NetworkSyncScheduler
import com.indianservers.busdriver.service.sync.SafetySyncScheduler
import com.indianservers.busdriver.ui.main.AppNavigation
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.data.remote.network.ApiErrorParser
import com.indianservers.busdriver.utils.LocationThrottler
import com.indianservers.busdriver.utils.SequenceNumberGenerator
import com.indianservers.busdriver.utils.TripStateMachine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val deviceUtils = DeviceUtils(applicationContext)
        val settingsPreferences = SettingsPreferences(applicationContext)
        val settingsRepository = SettingsRepository(settingsPreferences)
        val diagnosticsPreferences = DiagnosticsPreferences(
            context = applicationContext,
            settingsPreferences = settingsPreferences
        )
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
        val diagnosticsRepository = DiagnosticsRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            settingsPreferences = settingsPreferences,
            diagnosticsPreferences = diagnosticsPreferences,
            apiErrorParser = ApiErrorParser()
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
        val safetySyncScheduler = SafetySyncScheduler(applicationContext)
        val syncRepository = SyncRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            locationQueueRepository = locationQueueRepository,
            sessionManager = sessionManager
        )
        val locationBroadcastRepository = LocationBroadcastRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            settingsPreferences = settingsPreferences,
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
            settingsPreferences = settingsPreferences,
            tripDao = database.tripDao(),
            busConfigRepository = busConfigRepository,
            locationRepository = locationRepository,
            locationBroadcastRepository = locationBroadcastRepository,
            broadcastStatePreferences = broadcastStatePreferences,
            deviceUtils = deviceUtils,
            tripStateMachine = TripStateMachine()
        )
        val safetyRepository = SafetyRepository(
            context = applicationContext,
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            settingsPreferences = settingsPreferences,
            tripRepository = tripRepository,
            locationRepository = locationRepository,
            locationBroadcastRepository = locationBroadcastRepository,
            safetyEventDao = database.safetyEventDao(),
            safetySyncScheduler = safetySyncScheduler
        )
        val safetySyncRepository = SafetySyncRepository(
            context = applicationContext,
            safetyEventDao = database.safetyEventDao(),
            safetyRepository = safetyRepository
        )
        val driverMessageRepository = DriverMessageRepository(
            dynamicRetrofitFactory = dynamicRetrofitFactory,
            sessionManager = sessionManager,
            driverMessageDao = database.driverMessageDao(),
            busConfigRepository = busConfigRepository,
            locationBroadcastRepository = locationBroadcastRepository,
            authRepository = authRepository
        )
        ServiceLocator.initialize(
            locationQueueRepository = locationQueueRepository,
            syncRepository = syncRepository,
            safetySyncRepository = safetySyncRepository,
            networkSyncScheduler = networkSyncScheduler,
            safetySyncScheduler = safetySyncScheduler
        )
        networkSyncScheduler.schedulePeriodicSync()
        safetySyncScheduler.schedulePeriodicSafetySync()

        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface {
                    AppNavigation(
                        settingsRepository = settingsRepository,
                        diagnosticsRepository = diagnosticsRepository,
                        sessionManager = sessionManager,
                        authRepository = authRepository,
                        busConfigRepository = busConfigRepository,
                        locationRepository = locationRepository,
                        locationBroadcastRepository = locationBroadcastRepository,
                        locationQueueRepository = locationQueueRepository,
                        syncRepository = syncRepository,
                        safetyRepository = safetyRepository,
                        safetySyncRepository = safetySyncRepository,
                        driverMessageRepository = driverMessageRepository,
                        tripRepository = tripRepository,
                        locationServiceController = locationServiceController,
                        deviceUtils = deviceUtils
                    )
                }
            }
        }
    }
}
