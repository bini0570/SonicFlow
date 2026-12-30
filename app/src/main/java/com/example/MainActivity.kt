package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.SonicFlowApp

class MainActivity : ComponentActivity() {
    private var lastAppliedDarkBars: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            SonicFlowApp(
                onUpdateSystemBars = { isDark ->
                    if (isDark == lastAppliedDarkBars) return@SonicFlowApp
                    lastAppliedDarkBars = isDark
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                AndroidColor.TRANSPARENT,
                                AndroidColor.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                AndroidColor.TRANSPARENT,
                                AndroidColor.TRANSPARENT
                            )
                        }
                    )
                }
            )
        }
    }
}
