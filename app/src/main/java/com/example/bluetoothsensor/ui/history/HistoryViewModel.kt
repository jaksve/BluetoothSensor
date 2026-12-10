package com.example.bluetoothsensor.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.bluetoothsensor.data.Measurement
import com.example.bluetoothsensor.data.MeasurementDatabase
import com.example.bluetoothsensor.data.toDomain
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = MeasurementDatabase.get(application).measurementDao()

    val measurements: StateFlow<List<Measurement>> = dao.getAllWithSamples()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

class MeasurementDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val dao = MeasurementDatabase.get(application).measurementDao()
    private val id: Long = savedStateHandle["id"] ?: -1L

    val measurement: StateFlow<Measurement?> = dao.getWithSamples(id)
        .map { it?.toDomain() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}
