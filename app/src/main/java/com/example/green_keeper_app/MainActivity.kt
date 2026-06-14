package com.example.green_keeper_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.green_keeper_app.ui.app.GreenKeeperApp
import com.example.green_keeper_app.ui.theme.Green_Keeper_AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Green_Keeper_AppTheme {
                GreenKeeperApp()
            }
        }
    }
}
