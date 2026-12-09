package com.emanuel5014.trainable.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One specific piece of equipment an exercise is done on ("Cavo dritto", "Multipower 2"): the same exercise on another
 * cable or machine can need a different load, so its sets ([SetLogEntity.equipmentId]), the weights the next workout
 * starts from and its progress are kept apart. Its own machine setup replaces the exercise's while it is chosen.
 */
@Entity(
    tableName = "exercise_equipment",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("exercise_id")]
)
data class ExerciseEquipmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: Int,
    @ColumnInfo(name = "name")
    val name: String,
    /** Seat, pins, height of this one (see [com.emanuel5014.trainable.domain.exercise.SetupNote]); null for none. */
    @ColumnInfo(name = "setup_note")
    val setupNote: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
