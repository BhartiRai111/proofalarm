package com.proofalarm.core.di

import com.proofalarm.data.repository.RoomAlarmRepository
import com.proofalarm.domain.repository.AlarmRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun bindAlarmRepository(repository: RoomAlarmRepository): AlarmRepository
}
