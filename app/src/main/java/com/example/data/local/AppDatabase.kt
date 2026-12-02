package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [RepeaterEntity::class, RecentCallsignEntity::class, CachedFeedEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun repeaterDao(): RepeaterDao

  abstract fun recentCallsignDao(): RecentCallsignDao

  abstract fun cachedFeedDao(): CachedFeedDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "vegas_ham_radio.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
