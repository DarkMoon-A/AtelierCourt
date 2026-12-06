package com.atelier.court.di

import android.content.Context
import androidx.room.Room
import com.atelier.court.data.TrainingRepository
import com.atelier.court.data.local.AtelierCourtDatabase
import com.atelier.court.domain.TrainingCatalog
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AtelierCourtDatabase =
        Room.databaseBuilder(context, AtelierCourtDatabase::class.java, "atelier_court.db").build()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {
    @Binds
    fun bindTrainingCatalog(repository: TrainingRepository): TrainingCatalog
}
