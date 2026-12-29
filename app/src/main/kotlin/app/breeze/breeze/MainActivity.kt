package app.breeze.breeze

import android.content.res.Resources
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.breeze.breeze.ui.BreezeTheme
import app.breeze.breeze.ui.Home
import app.breeze.breeze.ui.PairingPage
import app.breeze.breeze.ui.WelcomePage
import app.breeze.breeze.ui.isDark

class MainActivity : ComponentActivity() {
    private var network: Network? = null
    private val networks = object : ConnectivityManager.NetworkCallback() {
        // At home, away, over the air: the old connection is dead and does not say so.
        override fun onAvailable(n: Network) {
            if (network != null && network != n) Breeze.act("again")
            network = n
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val screen by Breeze.screen.collectAsState()
            BreezeTheme(screen.likes) {
                Outside(screen.likes)
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Crossfade(screen.stage, label = "stage") { stage ->
                        when (stage) {
                            Stage.Starting -> {}
                            Stage.Welcome -> WelcomePage(screen)
                            Stage.Pairing -> PairingPage(screen)
                            Stage.Home -> Home(screen)
                        }
                    }
                }
            }
        }
    }

    /** What is not ours to draw, but should go with it: the bars, and what the next start begins with. */
    @Composable
    private fun Outside(likes: Likes) {
        val dark = MaterialTheme.colorScheme.isDark
        LaunchedEffect(dark, likes.black, likes.theme) {
            val clear = android.graphics.Color.TRANSPARENT
            val bars = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
            enableEdgeToEdge(bars, bars)
            if (Build.VERSION.SDK_INT >= 31) splashScreen.setSplashScreenTheme(when {
                likes.theme == Look.Light -> R.style.Breeze_Light
                likes.theme == Look.Dark -> if (likes.black) R.style.Breeze_Black else R.style.Breeze_Dark
                else -> Resources.ID_NULL
            })
        }
    }

    override fun onStart() {
        super.onStart()
        Breeze.act("look", "on" to true)
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(networks)
    }

    override fun onStop() {
        super.onStop()
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(networks)
        Breeze.act("look", "on" to false)
    }
}
