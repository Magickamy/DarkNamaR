package com.magickamy.liquid.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.magickamy.liquid.navigation.AppScreens
import com.magickamy.liquid.ui.theme.Button
import com.magickamy.liquid.ui.theme.GlassCard

@Composable
fun PlayHomeScreen(navController: NavController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Liquid", style = MaterialTheme.typography.displaySmall)
        Text("Your personal audio library", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(onClick = { navController.navigate(AppScreens.Podcasts.route) },
                    modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Podcasts, contentDescription = null)
                    Text(" Podcasts and music")
                }
                Button(onClick = { navController.navigate(AppScreens.Settings.route) },
                    modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Text(" Settings")
                }
            }
        }
    }
}

@Composable
fun PlaySettingsScreen(navController: NavController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = { navController.navigate(AppScreens.ThemeSettings.route) },
            modifier = Modifier.fillMaxWidth()) { Text("Appearance") }
        Button(onClick = { navController.navigate(AppScreens.LiqueedSettings.route) },
            modifier = Modifier.fillMaxWidth()) { Text("Liqueed") }
        Button(onClick = { navController.navigate(AppScreens.FontSettings.route) },
            modifier = Modifier.fillMaxWidth()) { Text("Fonts") }
        Button(onClick = { navController.navigate(AppScreens.About.route) },
            modifier = Modifier.fillMaxWidth()) { Text("About Liquid") }
    }
}
