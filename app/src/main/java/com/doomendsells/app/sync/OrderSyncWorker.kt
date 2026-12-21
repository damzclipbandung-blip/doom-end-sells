package com.doomendsells.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.doomendsells.app.BuildConfig
import com.doomendsells.app.data.StoreDatabase

class OrderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val dao = StoreDatabase.get(applicationContext).storeDao()
        val pending = dao.pendingOrders()
        if (pending.isEmpty()) return Result.success()

        return try {
            val api = StoreApi.create(BuildConfig.API_BASE_URL)
            pending.forEach { order ->
                api.uploadOrder(OrderUpload(order.id, order.createdAt, order.total))
                dao.markOrderSynced(order.id)
            }
            Result.success()
        } catch (_: Exception) {
            // Keep local orders pending. WorkManager retries when connectivity returns.
            Result.retry()
        }
    }
}
