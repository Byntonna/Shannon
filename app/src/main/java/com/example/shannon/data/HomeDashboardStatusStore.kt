package com.example.shannon.data

import android.content.Context
import com.example.shannon.domain.model.HomeDashboardStatus
import com.example.shannon.domain.model.HomeDashboardStatusKey
import com.example.shannon.domain.model.HomeDashboardStatusTone

class HomeDashboardStatusStore(
    private val context: Context,
    private val dashboardStatusDao: DashboardStatusDao,
) {
    suspend fun loadStatuses(): Map<HomeDashboardStatusKey, HomeDashboardStatus> {
        return dashboardStatusDao.getAll().mapNotNull { entity ->
            val key = runCatching {
                HomeDashboardStatusKey.valueOf(entity.toolKey)
            }.getOrNull() ?: return@mapNotNull null
            val tone = runCatching {
                HomeDashboardStatusTone.valueOf(entity.tone)
            }.getOrDefault(HomeDashboardStatusTone.Neutral)
            val text = DashboardStatusCodec.decode(context, entity.textValue)
            key to HomeDashboardStatus(
                key = key,
                text = text,
                tone = tone,
                storageToken = entity.textValue,
            )
        }.toMap()
    }

    suspend fun saveStatus(status: HomeDashboardStatus) {
        dashboardStatusDao.upsert(
            DashboardStatusEntity(
                toolKey = status.key.name,
                textValue = status.storageToken,
                tone = status.tone.name,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }
}
