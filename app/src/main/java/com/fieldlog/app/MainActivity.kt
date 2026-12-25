package com.fieldlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fieldlog.app.ui.FieldLogApp
import com.fieldlog.app.ui.FieldLogTheme
import com.fieldlog.app.ui.viewmodel.FieldLogViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FieldLogApplication).container
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                FieldLogViewModel(container, extras.createSavedStateHandle()) as T
        }
        setContent {
            FieldLogTheme { FieldLogApp(viewModel(factory = factory)) }
        }
    }
}
