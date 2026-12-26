package kz.sukaloriya.core

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kz.sukaloriya.diary.data.DiaryDao
import kz.sukaloriya.diary.data.DiaryEntry
import kz.sukaloriya.search.data.ProductDao
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.search.data.SearchHit
import kz.sukaloriya.water.WaterDao
import kz.sukaloriya.water.WaterEntry

@Database(
    entities = [ProductEntity::class, SearchHit::class, DiaryEntry::class, WaterEntry::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun diaryDao(): DiaryDao
    abstract fun waterDao(): WaterDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "sukaloriya.db").build()
    }
}
