package com.example.jobradar.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface RateDao {
    @Query("SELECT * FROM rates")
    suspend fun getAll(): List<RateEntity>

    @Upsert
    suspend fun upsertAll(rates: List<RateEntity>)
}
