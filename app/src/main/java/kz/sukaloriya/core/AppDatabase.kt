package kz.sukaloriya.core

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kz.sukaloriya.diary.data.DiaryDao
import kz.sukaloriya.diary.data.DiaryEntry
import kz.sukaloriya.search.data.FavoriteProduct
import kz.sukaloriya.search.data.ProductDao
import kz.sukaloriya.search.data.ProductEntity
import kz.sukaloriya.search.data.SearchHit
import kz.sukaloriya.water.WaterDao
import kz.sukaloriya.water.WaterEntry

@Database(
    entities = [ProductEntity::class, SearchHit::class, FavoriteProduct::class, DiaryEntry::class, WaterEntry::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun diaryDao(): DiaryDao
    abstract fun waterDao(): WaterDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "sukaloriya.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        /** 2-нұсқа: таңдаулы өнімдер. Ескі кестелерге тиіспейді, сондықтан дерек сақталады. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` " +
                        "(`barcode` TEXT NOT NULL, `addedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`barcode`))",
                )
            }
        }
    }
}
