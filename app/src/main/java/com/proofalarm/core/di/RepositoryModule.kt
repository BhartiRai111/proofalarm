package com.proofalarm.core.di

import com.proofalarm.data.repository.RoomAlarmRepository
import com.proofalarm.data.repository.RoomProofRepository
import com.proofalarm.domain.repository.AlarmRepository
import com.proofalarm.domain.repository.ProofRepository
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

    @Binds @Singleton
    abstract fun bindProofRepository(repository: RoomProofRepository): ProofRepository
}
