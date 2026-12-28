package com.mycoffee.app

import android.app.Application
import com.mycoffee.app.data.AppDatabase
import com.mycoffee.app.data.Photos
import com.mycoffee.app.export.AutoBackup
import com.mycoffee.app.ui.theme.AppSettings
import com.mycoffee.app.data.defaultMethods
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyCoffeeApplication : Application() {
    val db: AppDatabase by lazy { AppDatabase.build(this) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        AutoBackup.init(this)
        scope.launch {
            val methods = db.methodDao()
            if (methods.count() == 0) methods.insertAll(defaultMethods)
            Photos.cleanup(this@MyCoffeeApplication, db)
        }
    }
}
