package com.proofalarm.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface TaskSessionDao {
    @Insert
    suspend fun insert(session: TaskSessionEntity): Long

    @Query("SELECT * FROM task_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskSessionEntity?

    @Query("UPDATE task_sessions SET status = :status, completedAt = :completedAt WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, completedAt: Long? = null)

    @Query("UPDATE task_sessions SET attempts = attempts + 1, status = :status WHERE id = :id")
    suspend fun recordAttempt(id: Long, status: String)
}
