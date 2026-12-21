package com.lightkrusher.vanguard.update

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class UpdateCheckJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            var shouldReschedule = false
            try {
                val installedVersion = packageManager
                    .getPackageInfo(packageName, 0)
                    .versionName
                if (!installedVersion.isNullOrBlank()) {
                    val release = checkLatestRelease(installedVersion)
                    saveUpdateCheckTime(applicationContext)
                    if (release != null && release.updateAvailable) {
                        showUpdateNotificationIfPermitted(applicationContext, release)
                    }
                }
            } catch (error: Exception) {
                logUpdateCheckFailure(error)
                shouldReschedule = true
            } finally {
                jobFinished(params, shouldReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
