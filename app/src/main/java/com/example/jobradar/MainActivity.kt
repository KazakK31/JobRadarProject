package com.example.jobradar

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.jobradar.ui.AppRoot
import com.example.jobradar.ui.JobRadarTheme

class MainActivity : ComponentActivity() {

    /** Вызывается до onCreate: здесь экран получает строки на выбранном языке. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withSavedLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        val code = resources.configuration.locales[0].language
        val language = Language.entries.find { it.code == code } ?: Language.RUSSIAN
        setContent {
            JobRadarTheme {
                AppRoot(
                    language = language,
                    onLanguageChange = {
                        saveLanguage(it)
                        recreate() // экран пересоздаётся уже с новыми строками
                    },
                )
            }
        }
    }
}
