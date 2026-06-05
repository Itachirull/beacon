package app.beacon

import android.app.Application
import app.beacon.log.AppJournal

class BeaconApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppJournal.init(this)
        installCrashLogging()
    }

    private fun installCrashLogging() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppJournal.logThrowable("crash", "uncaught exception on thread=${thread.name}", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }
}
