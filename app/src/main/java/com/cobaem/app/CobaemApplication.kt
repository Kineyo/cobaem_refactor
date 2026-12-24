package com.cobaem.app

import android.app.Application
import com.cobaem.app.core.data.DailySyncScheduler
import com.cobaem.app.core.native.NativeBridge

class CobaemApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val dbPath = filesDir.absolutePath + "/cobaem_offline.db"
        NativeBridge.initDatabase(dbPath)
        DailySyncScheduler.schedule(this)
    }
}
