package com.quotafit.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataBackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val manager: DatabaseBackupManager
) : DataBackupRepository {
    override suspend fun exportTo(target: Uri) {
        val output = context.contentResolver.openOutputStream(target, "wt")
            ?: throw IOException("Cannot open the chosen file")
        output.use { manager.export(it) }
    }

    override suspend fun importFrom(source: Uri) {
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("Cannot open the chosen file")
        input.use { manager.restore(it) }
    }
}

@Singleton
class ProcessRestarter @Inject constructor(
    @ApplicationContext private val context: Context
) : AppRestarter {
    override fun restart() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
        context.startActivity(Intent.makeRestartActivityTask(launch))
        Runtime.getRuntime().exit(0)
    }
}
