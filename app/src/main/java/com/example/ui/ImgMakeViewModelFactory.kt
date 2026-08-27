package com.example.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ImgMakeViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ImgMakeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ImgMakeViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
