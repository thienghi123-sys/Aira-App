package com.example.projecttkb

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedule_table")
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subjectName: String,
    val room: String,
    val date: String,
    val startTime: String,
    val color: String,
    val isImportant: Boolean,
    val owner: String
)