package com.quotafit.app.data.backup

import android.content.Context
import android.content.Intent
import com.quotafit.app.domain.repository.FileRef
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import java.io.IOException

class DataBackupRepositoryImpl(
    private val context: Context,
    private val manager: DatabaseBackupManager
) : DataBackupRepository {
    override suspend fun exportTo(target: FileRef) {
        val output = context.contentResolver.openOutputStream(target.toUri(), "wt")
            ?: throw IOException("Cannot open the chosen file")
        output.use { manager.export(it) }
    }

    override suspend fun importFrom(source: FileRef) {
        val input = context.contentResolver.openInputStream(source.toUri())
            ?: throw IOException("Cannot open the chosen file")
        input.use { manager.restore(it) }
    }
}

class ProcessRestarter(
    private val context: Context
) : AppRestarter {
    override fun restart() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
        context.startActivity(Intent.makeRestartActivityTask(launch))
        Runtime.getRuntime().exit(0)
    }
}
