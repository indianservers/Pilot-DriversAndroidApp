package com.indianservers.busdriver.app

import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.service.sync.NetworkSyncScheduler

object ServiceLocator {
    lateinit var locationQueueRepository: LocationQueueRepository
        private set
    lateinit var syncRepository: SyncRepository
        private set
    lateinit var networkSyncScheduler: NetworkSyncScheduler
        private set

    fun initialize(
        locationQueueRepository: LocationQueueRepository,
        syncRepository: SyncRepository,
        networkSyncScheduler: NetworkSyncScheduler
    ) {
        this.locationQueueRepository = locationQueueRepository
        this.syncRepository = syncRepository
        this.networkSyncScheduler = networkSyncScheduler
    }

    fun isInitialized(): Boolean {
        return ::locationQueueRepository.isInitialized &&
            ::syncRepository.isInitialized &&
            ::networkSyncScheduler.isInitialized
    }
}
