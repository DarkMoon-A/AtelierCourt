package com.atelier.court.ui.launch

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atelier.court.domain.ActiveWorkout
import com.atelier.court.domain.ResumeActiveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LaunchState { PREPARING, READY, ERROR }

@HiltViewModel
class LaunchViewModel @Inject constructor(
    private val resumeActiveSession: ResumeActiveSessionUseCase,
) : ViewModel() {
    private val launchState = MutableStateFlow(LaunchState.PREPARING)
    val state = launchState.asStateFlow()
    private val recoveredWorkout = MutableStateFlow<ActiveWorkout?>(null)
    val activeWorkout = recoveredWorkout.asStateFlow()
    private var prepareJob: Job? = null

    init {
        prepare()
    }

    fun prepare() {
        if (prepareJob?.isActive == true || launchState.value == LaunchState.READY) return
        prepareJob = viewModelScope.launch {
            launchState.value = LaunchState.PREPARING
            try {
                recoveredWorkout.value = resumeActiveSession()
                launchState.value = LaunchState.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e("AtelierCourt", "Unable to initialize the training catalog", failure)
                launchState.value = LaunchState.ERROR
            }
        }
    }
}
