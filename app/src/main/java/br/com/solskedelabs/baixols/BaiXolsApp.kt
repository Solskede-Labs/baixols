package br.com.solskedelabs.baixols

import android.app.Application
import br.com.solskedelabs.baixols.core.common.AppContainer
import br.com.solskedelabs.baixols.service.DownloadForegroundService

class BaiXolsApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DownloadForegroundService.ensureChannels(this)
        container.downloadCoordinator.reconcileOnStartup()
    }
}
