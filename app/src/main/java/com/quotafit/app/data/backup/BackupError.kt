package com.quotafit.app.data.backup

enum class BackupError {
    /** The file is not an archive created by QuotaFit. */
    NOT_A_BACKUP,
    /** The archive was created by a newer version of the app. */
    NEWER_VERSION,
    /** The archive comes from a version too old to upgrade. */
    TOO_OLD,
    /** The archive looks like a backup but its database cannot be read. */
    CORRUPTED
}

class BackupException(val error: BackupError, cause: Throwable? = null) : Exception(error.name, cause)
