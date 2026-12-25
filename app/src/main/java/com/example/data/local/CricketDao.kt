package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CricketDao {
    @Query("SELECT * FROM bowlers ORDER BY id ASC")
    fun observeBowlers(): Flow<List<BowlerEntity>>

    @Query("SELECT COUNT(*) FROM bowlers")
    suspend fun getBowlerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBowler(bowler: BowlerEntity): Long

    @Delete
    suspend fun deleteBowler(bowler: BowlerEntity)

    @Query("SELECT * FROM sessions ORDER BY createdAt DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM deliveries ORDER BY createdAt ASC, id ASC")
    fun observeAllDeliveries(): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM deliveries WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeDeliveriesForSession(sessionId: Long): Flow<List<DeliveryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDelivery(delivery: DeliveryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliveries(deliveries: List<DeliveryEntity>)

    @Query("DELETE FROM deliveries WHERE id = :deliveryId")
    suspend fun deleteDeliveryById(deliveryId: Long)

    @Query("DELETE FROM deliveries WHERE sessionId = :sessionId")
    suspend fun clearSessionDeliveries(sessionId: Long)
}
