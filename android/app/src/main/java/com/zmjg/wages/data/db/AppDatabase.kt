package com.zmjg.wages.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.UserDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.model.ProjectEntity
import com.zmjg.wages.data.model.UserEntity
import com.zmjg.wages.data.model.WorkRecordEntity

@Database(
    entities = [UserEntity::class, ProjectEntity::class, WorkRecordEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun projectDao(): ProjectDao
    abstract fun workRecordDao(): WorkRecordDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN location TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE projects ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE projects ADD COLUMN longitude REAL")
                db.execSQL("ALTER TABLE projects ADD COLUMN hours_per_day REAL NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE projects ADD COLUMN overtime_mode TEXT NOT NULL DEFAULT 'coefficient'")
                db.execSQL("ALTER TABLE projects ADD COLUMN overtime_hours_per_day REAL NOT NULL DEFAULT 8")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN yesterday_display REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE projects ADD COLUMN yesterday_overtime REAL NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wages_database"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}