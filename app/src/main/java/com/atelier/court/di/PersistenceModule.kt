package com.atelier.court.di

import android.content.Context
import androidx.room.Room
import com.atelier.court.data.TrainingRepository
import com.atelier.court.data.RoomExerciseCatalog
import com.atelier.court.data.RoomEquipmentSwaps
import com.atelier.court.data.RoomHonors
import com.atelier.court.data.RoomTrainingBackup
import com.atelier.court.data.RoomTrainingPlans
import com.atelier.court.data.RoomTrainingProgression
import com.atelier.court.data.RoomWorkoutSessions
import com.atelier.court.data.local.AtelierCourtDatabase
import com.atelier.court.data.local.migrate3To4
import com.atelier.court.data.local.migrate4To5
import com.atelier.court.data.local.migrate5To6
import com.atelier.court.domain.TrainingCatalog
import com.atelier.court.domain.EquipmentSwaps
import com.atelier.court.domain.ExerciseCatalog
import com.atelier.court.domain.HonorsRepository
import com.atelier.court.domain.TrainingBackup
import com.atelier.court.domain.TrainingPlans
import com.atelier.court.domain.TrainingProgression
import com.atelier.court.domain.WorkoutSessions
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AtelierCourtDatabase =
        Room.databaseBuilder(context, AtelierCourtDatabase::class.java, "atelier_court.db")
            .setQueryExecutor(Dispatchers.IO.asExecutor())
            .setTransactionExecutor(Dispatchers.IO.asExecutor())
            .addMigrations(migrate3To4, migrate4To5, migrate5To6)
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {
    @Binds
    fun bindTrainingCatalog(repository: TrainingRepository): TrainingCatalog

    @Binds fun bindTrainingPlans(repository: RoomTrainingPlans): TrainingPlans
    @Binds fun bindExerciseCatalog(repository: RoomExerciseCatalog): ExerciseCatalog
    @Binds fun bindWorkoutSessions(repository: RoomWorkoutSessions): WorkoutSessions
    @Binds fun bindEquipmentSwaps(repository: RoomEquipmentSwaps): EquipmentSwaps
    @Binds fun bindTrainingProgression(repository: RoomTrainingProgression): TrainingProgression
    @Binds fun bindHonors(repository: RoomHonors): HonorsRepository
    @Binds fun bindTrainingBackup(repository: RoomTrainingBackup): TrainingBackup
}
