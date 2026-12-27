package id.mi14t.prismlauncher

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.mi14t.prismlauncher.data.SettingsRepository
import id.mi14t.prismlauncher.data.WeatherRepository
import id.mi14t.prismlauncher.ui.LauncherScreen

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepo: SettingsRepository
    private lateinit var weatherRepo: WeatherRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settingsRepo = SettingsRepository(applicationContext)
        weatherRepo = WeatherRepository(applicationContext)

        setContent {
            LauncherScreen(
                settingsRepo = settingsRepo,
                weatherRepo = weatherRepo,
                onSystemBarContrastChanged = { isLightTheme ->
                    val style = if (isLightTheme) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }
}
