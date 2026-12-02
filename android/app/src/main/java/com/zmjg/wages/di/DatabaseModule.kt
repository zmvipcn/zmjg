package com.zmjg.wages.di

import android.app.Application
import androidx.room.Room
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.dao.UserDao
import com.zmjg.wages.data.dao.WorkRecordDao
import com.zmjg.wages.data.db.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(app: Application): AppDatabase {
        return Room.databaseBuilder(
            app,
            AppDatabase::class.java,
            "wages_db"
        )
        .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
        .fallbackToDestructiveMigration()
        .build()
    }
    
    @Provides
    fun provideUserDao(db: AppDatabase): UserDao = db.userDao()
    
    @Provides
    fun provideProjectDao(db: AppDatabase): ProjectDao = db.projectDao()
    
    @Provides
    fun provideWorkRecordDao(db: AppDatabase): WorkRecordDao = db.workRecordDao()
}
