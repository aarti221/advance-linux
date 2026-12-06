package com.nexos.app.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

@Suppress("UNCHECKED_CAST")
fun <T : ViewModel> viewModelFactory(create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <R : ViewModel> create(modelClass: Class<R>): R {
            val instance = create()
            require(modelClass.isInstance(instance)) {
                "Factory created ${instance::class.java.name}, expected ${modelClass.name}"
            }
            return instance as R
        }
    }