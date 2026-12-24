package com.pulsecart.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsecart.android.ui.PulseCartTheme
import com.pulsecart.android.ui.ShopApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PulseCartApp).container
        setContent {
            PulseCartTheme { ShopApp(viewModel { container.shopViewModel() }) }
        }
    }
}
