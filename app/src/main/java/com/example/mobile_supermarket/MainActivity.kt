package com.example.mobile_supermarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mobile_supermarket.ui.MarketPrototype
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Mobile_supermarketTheme { MarketPrototype() } }
    }
}
