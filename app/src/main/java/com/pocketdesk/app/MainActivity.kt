package com.pocketdesk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pocketdesk.app.ui.PocketDeskApp
import com.pocketdesk.app.ui.theme.PocketDeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val report = DeviceReport.collect(this)
        setContent {
            PocketDeskTheme {
                PocketDeskApp(report)
            }
        }
    }
}
