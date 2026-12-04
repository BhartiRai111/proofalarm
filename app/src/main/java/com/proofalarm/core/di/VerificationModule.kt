package com.proofalarm.core.di

import com.proofalarm.domain.verification.VerificationEngine
import com.proofalarm.domain.verification.VerificationRouter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VerificationModule {
    @Binds @Singleton abstract fun bindVerificationEngine(router: VerificationRouter): VerificationEngine
}

