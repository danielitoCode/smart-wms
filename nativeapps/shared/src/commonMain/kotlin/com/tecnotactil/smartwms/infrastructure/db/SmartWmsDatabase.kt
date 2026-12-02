package com.tecnotactil.smartwms.infrastructure.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [OutboxEntity::class],
    version = 1,
    exportSchema = true,
)
@ConstructedBy(SmartWmsDatabaseConstructor::class)
abstract class SmartWmsDatabase : RoomDatabase() {
    abstract fun outboxDao(): OutboxDao

    companion object {
        const val DEFAULT_FILE_NAME = "smartwms.db"

        /**
         * Build the shared DB at [absolutePath] (full path including file name).
         * Host apps pass Android filesDir or Desktop ~/.smartwms path — same pattern as DataStore.
         */
        fun create(absolutePath: String): SmartWmsDatabase =
            Room.databaseBuilder<SmartWmsDatabase>(name = absolutePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object SmartWmsDatabaseConstructor : RoomDatabaseConstructor<SmartWmsDatabase> {
    override fun initialize(): SmartWmsDatabase
}
