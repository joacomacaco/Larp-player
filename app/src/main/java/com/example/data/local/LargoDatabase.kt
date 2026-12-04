package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [TrackEntity::class, PlaylistEntity::class, PlaylistTrackCrossRef::class],
  version = 1,
  exportSchema = false,
)
abstract class LargoDatabase : RoomDatabase() {
  abstract fun largoDao(): LargoDao

  companion object {
    @Volatile private var INSTANCE: LargoDatabase? = null

    fun getInstance(context: Context): LargoDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                LargoDatabase::class.java,
                "largo_player.db",
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
