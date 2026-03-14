package com.example.projecttkb

import androidx.room.*

@Dao
interface ScheduleDao {
    @Insert
    fun insert(schedule: Schedule)

    @Update
    fun update(schedule: Schedule)

    @Delete
    fun delete(schedule: Schedule)

    @Query("SELECT * FROM schedule_table")
    fun getAllSchedules(): List<Schedule>

    @Query("SELECT * FROM schedule_table WHERE owner = :user")
    fun getSchedulesByUser(user: String): List<Schedule>
}