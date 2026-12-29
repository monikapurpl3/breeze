package app.breeze.breeze

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.breeze.breeze.ui.AddPage
import app.breeze.breeze.ui.BreezeTheme
import app.breeze.breeze.ui.ChecksPage
import app.breeze.breeze.ui.DevicesPage
import app.breeze.breeze.ui.Home
import app.breeze.breeze.ui.LicencesPage
import app.breeze.breeze.ui.LocalWay
import app.breeze.breeze.ui.Pages
import app.breeze.breeze.ui.NerdPage
import app.breeze.breeze.ui.PairingPage
import app.breeze.breeze.ui.ProgramPage
import app.breeze.breeze.ui.ProgramsPage
import app.breeze.breeze.ui.ServersPage
import app.breeze.breeze.ui.SettingsPage
import app.breeze.breeze.ui.WelcomePage
import app.breeze.breeze.ui.isDark
import app.breeze.breeze.ui.rememberWay
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var network: Network? = null
    private val networks = object : ConnectivityManager.NetworkCallback() {
        // At home, away, over the air: the old connection is dead and does not say so.
        override fun onAvailable(n: Network) {
            if (network != null && network != n) Breeze.act("again")
            network = n
        }
    }

    /** Before Android 13 the app has to see to its own language by itself. */
    override fun attachBaseContext(base: Context) {
        val own = Breeze.screen.value.likes.language
        super.attachBaseContext(if (Build.VERSION.SDK_INT >= 33 || own == null) base else {
            val locale = Locale.forLanguageTag(own)
            Locale.setDefault(locale)
            base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(locale) })
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) want(intent)
        setContent {
            val screen by Breeze.screen.collectAsState()
            val way = rememberWay()
            val wanted by Breeze.wanted.collectAsState()
            LaunchedEffect(wanted) { if (wanted != null) way.home() }
            BreezeTheme(screen.likes) {
                Outside(screen.likes)
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Crossfade(screen.stage, label = "stage") { stage ->
                        when (stage) {
                            Stage.Starting -> {}
                            Stage.Welcome -> WelcomePage(screen)
                            Stage.Pairing -> PairingPage(screen)
                            Stage.Home -> CompositionLocalProvider(LocalWay provides way) {
                                Pages(way) { page ->
                                    when (page.substringBefore('/')) {
                                        "programs" -> ProgramsPage(screen)
                                        "program" -> ProgramPage(screen, page.substringAfter('/'))
                                        "settings" -> SettingsPage(screen)
                                        "servers" -> ServersPage(screen)
                                        "add" -> AddPage(screen)
                                        "devices" -> DevicesPage(screen)
                                        "checks" -> ChecksPage(screen)
                                        "nerd" -> NerdPage(screen)
                                        "licences" -> LicencesPage(screen)
                                        else -> Home(screen)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        want(intent)
    }

    private fun want(i: Intent) { i.getStringExtra("unit")?.let { Breeze.wanted.value = it } }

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
        Breeze.shown(1)
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(networks)
    }

    override fun onStop() {
        super.onStop()
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(networks)
        // Turned, or in another language: the next one is on its way.
        Breeze.shown(-1, isChangingConfigurations)
    }
}
