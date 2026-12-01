package com.boxco.ezbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.boxco.ezbox.presentation.navigation.EzBoxRaiz
import com.boxco.ezbox.presentation.theme.EzBoxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { EzBoxTheme { EzBoxRaiz() } }
    }
}
