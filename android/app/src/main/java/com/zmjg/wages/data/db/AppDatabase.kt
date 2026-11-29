package com.zmjg.wages.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.UserDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.model.ProjectEntity
import com.zmjg.wages.data.model.UserEntity
import com.zmjg.wages.data.model.WorkRecordEntity

@Database(
    entities = [UserEntity::class, ProjectEntity::class, WorkRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun userDao(): UserDao
    abstract fun projectDao(): ProjectDao
    abstract fun workRecordDao(): WorkRecordDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wages_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
