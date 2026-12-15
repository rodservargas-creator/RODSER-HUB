package com.rodserhub.panel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.rodserhub.panel.ui.screens.HubBgDeep
import com.rodserhub.panel.ui.screens.RodserHubApp
import com.rodserhub.panel.ui.screens.RodserHubDarkTheme
import com.rodserhub.panel.ui.screens.cargarAjustesGuardados
import com.rodserhub.panel.ui.screens.guardarAjustesEnDisco

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialConfig = cargarAjustesGuardados(this)

        setContent {
            RodserHubDarkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = HubBgDeep
                ) {
                    RodserHubApp(
                        configInicial = initialConfig,
                        onGuardarConfig = { nuevaConfig ->
                            guardarAjustesEnDisco(this, nuevaConfig)
                        }
                    )
                }
            }
        }
    }
}
