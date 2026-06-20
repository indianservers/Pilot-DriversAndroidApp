package com.indianservers.busdriver.app

import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SafetySyncRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.service.sync.NetworkSyncScheduler
import com.indianservers.busdriver.service.sync.SafetySyncScheduler

object ServiceLocator {
    lateinit var locationQueueRepository: LocationQueueRepository
        private set
    lateinit var syncRepository: SyncRepository
        private set
    lateinit var safetySyncRepository: SafetySyncRepository
        private set
    lateinit var networkSyncScheduler: NetworkSyncScheduler
        private set
    lateinit var safetySyncScheduler: SafetySyncScheduler
        private set

    fun initialize(
        locationQueueRepository: LocationQueueRepository,
        syncRepository: SyncRepository,
        safetySyncRepository: SafetySyncRepository,
        networkSyncScheduler: NetworkSyncScheduler,
        safetySyncScheduler: SafetySyncScheduler
    ) {
        this.locationQueueRepository = locationQueueRepository
        this.syncRepository = syncRepository
        this.safetySyncRepository = safetySyncRepository
        this.networkSyncScheduler = networkSyncScheduler
        this.safetySyncScheduler = safetySyncScheduler
    }

    fun isInitialized(): Boolean {
        return ::locationQueueRepository.isInitialized &&
            ::syncRepository.isInitialized &&
            ::safetySyncRepository.isInitialized &&
            ::networkSyncScheduler.isInitialized &&
            ::safetySyncScheduler.isInitialized
    }
}
