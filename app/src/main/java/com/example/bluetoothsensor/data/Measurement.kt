package com.example.bluetoothsensor.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val source: String,
)

@Entity(
    tableName = "samples",
    foreignKeys = [
        ForeignKey(
            entity = MeasurementEntity::class,
            parentColumns = ["id"],
            childColumns = ["measurementId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("measurementId")],
)
data class SampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measurementId: Long,
    val timestampMs: Long,
    val ewmaDeg: Double,
    val fusedDeg: Double,
)

data class MeasurementWithSamples(
    @Embedded val measurement: MeasurementEntity,
    @Relation(parentColumn = "id", entityColumn = "measurementId") val samples: List<SampleEntity>,
)

data class Sample(
    val timestampMs: Long,
    val ewmaDeg: Double,
    val fusedDeg: Double,
)

data class Measurement(
    val id: Long,
    val startedAt: Long,
    val endedAt: Long,
    val source: String,
    val samples: List<Sample>,
)

fun MeasurementWithSamples.toDomain(): Measurement = Measurement(
    id = measurement.id,
    startedAt = measurement.startedAt,
    endedAt = measurement.endedAt,
    source = measurement.source,
    samples = samples
        .sortedBy { it.timestampMs }
        .map { Sample(it.timestampMs, it.ewmaDeg, it.fusedDeg) },
)
