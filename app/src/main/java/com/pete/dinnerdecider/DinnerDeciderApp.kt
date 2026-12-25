package com.pete.dinnerdecider

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class DinnerDeciderApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Installed as early as possible so crashes in ContentProviders / startup are caught too.
        installCrashHandler(this)
    }

    override fun onCreate() {
        super.onCreate()
        installCrashHandler(this)
    }

    companion object {
        @Volatile private var installed = false

        @Synchronized
        fun installCrashHandler(context: Context) {
            if (installed) return
            installed = true
            val appContext = context.applicationContext ?: context
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    if (!isCrashProcess(appContext)) {
                        showCrash(appContext, thread, throwable)
                        // Give the system a moment to start CrashActivity before this process dies.
                        try { Thread.sleep(400) } catch (_: InterruptedException) {}
                        Process.killProcess(Process.myPid())
                        exitProcess(10)
                    }
                } catch (_: Throwable) {
                    // fall through to the default handler
                }
                previous?.uncaughtException(thread, throwable)
            }
        }

        fun showCrash(context: Context, thread: Thread?, throwable: Throwable) {
            val sw = StringWriter()
            sw.append("Thread: ").append(thread?.name ?: "?").append('\n')
            throwable.printStackTrace(PrintWriter(sw))
            var trace = sw.toString()
            if (trace.length > 60000) trace = trace.substring(0, 60000) + "\n... (truncated)"
            val intent = Intent(context, CrashActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(CrashActivity.EXTRA_TRACE, trace)
            }
            context.startActivity(intent)
        }

        private fun isCrashProcess(context: Context): Boolean {
            val name = if (Build.VERSION.SDK_INT >= 28) {
                Application.getProcessName()
            } else {
                try {
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    am.runningAppProcesses?.firstOrNull { it.pid == Process.myPid() }?.processName
                } catch (_: Throwable) {
                    null
                }
            }
            return name?.endsWith(":crash") == true
        }
    }
}
