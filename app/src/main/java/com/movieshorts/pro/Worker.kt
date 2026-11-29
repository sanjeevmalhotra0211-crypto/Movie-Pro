package com.movieshorts.pro

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotifWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        if (store.token.isEmpty()) return Result.success()
        val r = Api.get("notifications&since=${store.lastNotif}", store.token)
        val arr = r.optJSONArray("items") ?: return Result.success()
        val first = store.lastNotif == 0
        var max = store.lastNotif
        for (i in arr.length() - 1 downTo 0) {
            val o = arr.getJSONObject(i)
            val id = o.getInt("id")
            if (id > max) max = id
            if (!first) Notifier.show(applicationContext, store, o.optString("title"), o.optString("body"), id)
        }
        store.lastNotif = max
        return Result.success()
    }
}
