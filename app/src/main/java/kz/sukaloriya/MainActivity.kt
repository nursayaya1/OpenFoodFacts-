package kz.sukaloriya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kz.sukaloriya.ui.AppNavigation
import kz.sukaloriya.ui.SuKaloriyaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuKaloriyaTheme { AppNavigation() }
        }
    }
}
