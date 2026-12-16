package com.tcnzhou.ezstudy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tcnzhou.ezstudy.ui.EzStudyApp
import com.tcnzhou.ezstudy.ui.theme.EZstudyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EZstudyTheme {
                EzStudyApp()
            }
        }
    }
}
