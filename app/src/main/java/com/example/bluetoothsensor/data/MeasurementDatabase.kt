package com.example.bluetoothsensor.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MeasurementEntity::class, SampleEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MeasurementDatabase : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao

    companion object {
        @Volatile
        private var instance: MeasurementDatabase? = null

        fun get(context: Context): MeasurementDatabase = instance ?: synchronized(this) {
            Room.databaseBuilder(
                context.applicationContext,
                MeasurementDatabase::class.java,
                "measurements.db",
            ).build().also { instance = it }
        }
    }
}
