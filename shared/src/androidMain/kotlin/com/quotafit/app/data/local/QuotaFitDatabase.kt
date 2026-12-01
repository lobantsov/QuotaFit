package com.quotafit.app.data.local

import android.content.Context
import androidx.room.Room

/**
 * The single place where the on-device database is opened.
 * There is deliberately no destructive fallback: a missing migration must fail loudly
 * instead of silently erasing the user's history.
 */
object QuotaFitDatabase {
    const val NAME = "quotafit_db"

    fun build(context: Context, name: String = NAME): AppDatabase =
        Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
            .addMigrations(*DatabaseMigrations.ALL)
            .build()
}
