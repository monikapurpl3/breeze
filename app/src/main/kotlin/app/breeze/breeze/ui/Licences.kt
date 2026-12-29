package app.breeze.breeze.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.breeze.breeze.R
import app.breeze.breeze.Screen

@Composable
fun LicencesPage(screen: Screen) = Page(stringResource(R.string.settings_licences), screen) {
    Text(stringResource(R.string.app_legalese))
}
