package com.sentatsentut.mopo

import android.app.Application
import com.sentatsentut.mopo.di.MopoAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MopoApplication : Application() {

    lateinit var container: MopoAppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = MopoAppContainer(this)
        applicationScope.launch {
            container.catalogSeedManager.syncCatalogIfNeeded()
        }
    }
}
