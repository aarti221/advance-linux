package com.nexos.app.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.nexos.app.ui.home.HomeViewModel

/**
 * Lightweight manual dependency injection for Milestone 1.
 * Can be migrated to Hilt/Koin in later milestones as the graph grows.
 */
object Injection {

    fun provideHomeViewModel(): HomeViewModel = HomeViewModel()

    fun viewModelFactory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                return provideHomeViewModel() as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
