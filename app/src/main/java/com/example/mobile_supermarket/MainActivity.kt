package com.example.mobile_supermarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mobile_supermarket.ui.MarketPrototype
import com.example.mobile_supermarket.ui.ShoppingViewModel
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = viewModelFactory {
            initializer { ShoppingViewModel((application as MarketApplication).accounts) }
        }
        val shopping = ViewModelProvider(this, factory)[ShoppingViewModel::class.java]
        setContent { Mobile_supermarketTheme { MarketPrototype(shopping) } }
    }
}
