package com.proofalarm.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.proofalarm.core.database.AlarmDao
import com.proofalarm.core.database.ProofAlarmDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ProofAlarmDatabase =
        Room.databaseBuilder(context, ProofAlarmDatabase::class.java, "proofalarm.db").build()

    @Provides
    fun provideAlarmDao(database: ProofAlarmDatabase): AlarmDao = database.alarmDao()

    @Provides @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("settings") })
}
