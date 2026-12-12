package com.dark.darknama.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.dark.darknama.R
import com.dark.darknama.components.goldFocus
import com.dark.darknama.navigation.AppScreens
import com.dark.darknama.navigation.tvFocusItem
import com.dark.darknama.ui.settings.UpdateViewModel
import com.dark.darknama.utils.ProfileStore
import com.dark.darknama.utils.WeatherInfo
import com.dark.darknama.utils.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Launcher header: profile shortcut, greeting, clock, date and weather on the left; minimal
 * icon shortcuts (browse, search, apps, notifications, settings) on the right.
 */
@Composable
fun HomeTopBar(navController: NavController, onApps: () -> Unit) {
    val context = LocalContext.current
    var profileName by remember { mutableStateOf(ProfileStore.name(context)) }
    var showProfile by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var focusedLabel by remember { mutableStateOf<String?>(null) }
    val updates: UpdateViewModel = viewModel(viewModelStoreOwner = context as ComponentActivity)
    val updateState by updates.state.collectAsState()

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(15_000)
        }
    }
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greeting = stringResource(when (hour) {
        in 5..11 -> R.string.greeting_morning
        in 12..16 -> R.string.greeting_afternoon
        in 17..21 -> R.string.greeting_evening
        else -> R.string.greeting_night
    })
    val time = remember(now) { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(now)) }
    val weekday = remember(now) { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(now)) }
    val dayMonth = remember(now) { SimpleDateFormat("d MMMM", Locale.getDefault()).format(Date(now)) }

    fun track(label: String): (Boolean) -> Unit = { gained ->
        if (gained) focusedLabel = label else if (focusedLabel == label) focusedLabel = null
    }
    fun go(route: String) { navController.navigate(route) { launchSingleTop = true } }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileButton(profileName, stringResource(R.string.profile_title), track(stringResource(R.string.profile_title))) {
            showProfile = true
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text((greeting + if (profileName.isNotBlank()) ", $profileName" else "")
                .uppercase(Locale.getDefault()), color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp, letterSpacing = 1.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(time, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(weekday, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp,
                        fontWeight = FontWeight.Medium)
                    Text(dayMonth, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
                Spacer(Modifier.width(18.dp))
                WeatherChip()
            }
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                val movies = stringResource(R.string.movies)
                val series = stringResource(R.string.series)
                val live = stringResource(R.string.live_tv)
                val search = stringResource(R.string.search)
                val favorites = stringResource(R.string.favorites)
                val apps = stringResource(R.string.home_all_apps)
                val notifications = stringResource(R.string.notifications_title)
                val settings = stringResource(R.string.settings)
                MinimalIconButton(Icons.Default.Movie, movies, "home-nav-movies", track(movies)) { go(AppScreens.Movies.route) }
                MinimalIconButton(Icons.Default.Tv, series, "home-nav-series", track(series)) { go(AppScreens.Series.route) }
                MinimalIconButton(Icons.Default.LiveTv, live, "home-nav-live", track(live)) { go(AppScreens.LiveTv.route) }
                MinimalIconButton(Icons.Default.Search, search, "home-nav-search", track(search)) { go(AppScreens.Search.route) }
                MinimalIconButton(Icons.Default.Favorite, favorites, "home-nav-favorites", track(favorites)) { go(AppScreens.Favorites.route) }
                Spacer(Modifier.width(8.dp))
                MinimalIconButton(Icons.Default.Apps, apps, "home-nav-apps", track(apps), onClick = onApps)
                MinimalIconButton(Icons.Default.Notifications, notifications, "home-nav-notifications",
                    track(notifications), badge = updateState.release != null) { showNotifications = true }
                MinimalIconButton(Icons.Default.Settings, settings, "home-nav-settings", track(settings)) { go(AppScreens.Settings.route) }
            }
            // The focused shortcut's name appears under the icons, so the icons themselves stay minimal.
            Text(focusedLabel ?: " ", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
                maxLines = 1, modifier = Modifier.padding(top = 2.dp, end = 6.dp).height(16.dp))
        }
    }

    if (showProfile) {
        ProfileDialog(profileName, onSave = { name ->
            ProfileStore.save(context, name)
            profileName = ProfileStore.name(context)
            showProfile = false
        }, onDismiss = { showProfile = false })
    }
    if (showNotifications) {
        NotificationsDialog(
            updateVersion = updateState.release?.version,
            onOpenUpdate = { showNotifications = false; updates.openUpdate() },
            onDismiss = { showNotifications = false })
    }
}

@Composable
private fun MinimalIconButton(
    icon: ImageVector,
    label: String,
    focusKey: String,
    onFocus: (Boolean) -> Unit,
    badge: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) { onFocus(focused) }
    Box(
        modifier = Modifier.tvFocusItem(focusKey).size(44.dp)
            .goldFocus(focused, CircleShape)
            .clip(CircleShape)
            .background(if (focused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = if (focused) 1f else 0.85f),
            modifier = Modifier.size(24.dp))
        if (badge) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(9.dp)
                .clip(CircleShape).background(Color(0xFFFF5A36)))
        }
    }
}

@Composable
private fun ProfileButton(name: String, label: String, onFocus: (Boolean) -> Unit, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) { onFocus(focused) }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier.tvFocusItem("home-profile").size(48.dp)
            .goldFocus(focused, CircleShape)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f))))
            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (name.isNotBlank()) {
            Text(name.first().uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Default.Person, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun WeatherChip() {
    val context = LocalContext.current
    val weather by produceState<WeatherInfo?>(WeatherRepository.cached(context)) {
        while (true) {
            val fresh = withContext(Dispatchers.IO) { WeatherRepository.refresh(context) }
            if (fresh != null) value = fresh
            delay(30 * 60 * 1000L)
        }
    }
    val info = weather ?: return
    Row(
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(info.emoji, fontSize = 24.sp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text("${info.temperature}°", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            info.city?.let {
                Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.width(84.dp))
            }
        }
    }
}

@Composable
private fun GlassDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val rim = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f),
        Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.25f)))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(520.dp).clip(shape).background(Color(0xFF17110D).copy(alpha = 0.92f))
                    .border(1.dp, rim, shape).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) { content() }
        }
    }
}

@Composable
private fun NotificationsDialog(updateVersion: String?, onOpenUpdate: () -> Unit, onDismiss: () -> Unit) {
    GlassDialog(onDismiss) {
        Text(stringResource(R.string.notifications_title), color = Color.White, fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold)
        if (updateVersion != null) {
            Text(stringResource(R.string.notifications_update, updateVersion), color = Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp)
            Button(onClick = onOpenUpdate) { Text(stringResource(R.string.notifications_view)) }
        } else {
            Text(stringResource(R.string.notifications_none), color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
        }
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
    }
}

@Composable
private fun ProfileDialog(name: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(name) }
    GlassDialog(onDismiss) {
        Text(stringResource(R.string.profile_title), color = Color.White, fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.profile_hint), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
        OutlinedTextField(
            value = text, onValueChange = { text = it.take(24) }, singleLine = true,
            label = { Text(stringResource(R.string.profile_name_label)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                focusedLabelColor = Color.White, unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                cursorColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    }
}
