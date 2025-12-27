package com.example.arsisi_frontend.ui.prestasi
import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
class PrestasiViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PrestasiViewModel::class.java)) {
            return PrestasiViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}