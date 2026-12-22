package be.ap.nowaste.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Everything in here is a cache, except FavoriteStore (K12). Versions 1 to 3 only existed during development and may be
// wiped. From version 4 on, a schema change needs a Migration: without one the app fails at once instead of losing favorites.
@Database(entities = [CachedAddress::class, CachedReservation::class, FavoriteStore::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cachedAddressDao(): CachedAddressDao
    abstract fun cachedReservationDao(): CachedReservationDao
    abstract fun favoriteStoreDao(): FavoriteStoreDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "nowaste.db")
                .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
                .build()
                .also { instance = it }
        }
    }
}
