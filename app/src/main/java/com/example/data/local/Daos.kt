package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RepeaterDao {
  @Query("SELECT * FROM repeaters ORDER BY isFavorite DESC, outputFreqMhz ASC")
  fun observeRepeaters(): Flow<List<RepeaterEntity>>

  @Query("SELECT * FROM repeaters")
  suspend fun getAllRepeatersOnce(): List<RepeaterEntity>

  @Query("SELECT id FROM repeaters WHERE isFavorite = 1")
  suspend fun getFavoriteIds(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<RepeaterEntity>)

  @Query("UPDATE repeaters SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: String, favorite: Boolean)

  @Query("SELECT MAX(updatedAtMillis) FROM repeaters")
  suspend fun getLastUpdatedMillis(): Long?

  @Transaction
  suspend fun replaceKeepingFavorites(items: List<RepeaterEntity>) {
    val favIds = getFavoriteIds().toSet()
    val merged = items.map { it.copy(isFavorite = favIds.contains(it.id)) }
    upsertAll(merged)
  }
}

@Dao
interface RecentCallsignDao {
  @Query("SELECT * FROM recent_callsigns ORDER BY searchedAtMillis DESC LIMIT 12")
  fun observeRecent(): Flow<List<RecentCallsignEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: RecentCallsignEntity)

  @Query("DELETE FROM recent_callsigns WHERE callsign = :callsign")
  suspend fun deleteByCallsign(callsign: String)

  @Query("DELETE FROM recent_callsigns")
  suspend fun clearAll()
}

@Dao
interface CachedFeedDao {
  @Query("SELECT * FROM cached_feeds WHERE feedKey = :key LIMIT 1")
  suspend fun getFeed(key: String): CachedFeedEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveFeed(feed: CachedFeedEntity)
}
