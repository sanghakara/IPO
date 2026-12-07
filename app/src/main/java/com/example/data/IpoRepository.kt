package com.example.data

import com.example.model.CustomIpoStrategyPlan
import com.example.model.IpoFeedSnapshot
import kotlinx.coroutines.flow.Flow

class IpoRepository(
    private val remoteDataSource: IpoGmpRemoteDataSource,
    private val localStore: IpoLocalStore
) {
    val watchlistIdsFlow: Flow<Set<String>> = localStore.watchlistIdsFlow
    val defaultStcgTaxFlow: Flow<Boolean> = localStore.defaultStcgTaxFlow
    val strategyPlansFlow: Flow<Map<String, CustomIpoStrategyPlan>> = localStore.strategyPlansFlow

    suspend fun getCachedSnapshot(): IpoFeedSnapshot? = localStore.readCachedSnapshot()

    suspend fun refreshLiveFeed(): Result<IpoFeedSnapshot> {
        val result = remoteDataSource.fetchLiveIpoGmp()
        result.onSuccess { snapshot ->
            localStore.saveLiveSnapshot(snapshot)
        }
        return result
    }

    suspend fun toggleWatchlist(ipoId: String) {
        localStore.toggleWatchlist(ipoId)
    }

    suspend fun setDefaultStcgTax(enabled: Boolean) {
        localStore.setDefaultStcgTax(enabled)
    }

    suspend fun saveStrategyPlan(plan: CustomIpoStrategyPlan) {
        localStore.saveStrategyPlan(plan)
    }

    suspend fun removeStrategyPlan(ipoId: String) {
        localStore.removeStrategyPlan(ipoId)
    }
}
