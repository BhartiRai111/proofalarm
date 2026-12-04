package com.proofalarm.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.ProofRecordDao
import com.proofalarm.core.database.ProofAlarmDatabase
import com.proofalarm.core.database.TaskSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE alarms ADD COLUMN soundUri TEXT NOT NULL DEFAULT 'default'")
            db.execSQL("ALTER TABLE alarms ADD COLUMN voiceAnnouncements INTEGER NOT NULL DEFAULT 1")
        }
    }

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ProofAlarmDatabase =
        Room.databaseBuilder(context, ProofAlarmDatabase::class.java, "proofalarm.db")
            .addMigrations(MIGRATION_1_2).build()

    @Provides
    fun provideAlarmDao(database: ProofAlarmDatabase): AlarmDao = database.alarmDao()

    @Provides
    fun provideTaskSessionDao(database: ProofAlarmDatabase): TaskSessionDao = database.taskSessionDao()

    @Provides
    fun provideProofRecordDao(database: ProofAlarmDatabase): ProofRecordDao = database.proofRecordDao()

    @Provides @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("settings") })
}
