package com.dark.darknama.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.dark.darknama.R
import com.dark.darknama.components.CompactPosterCard
import com.dark.darknama.components.goldFocus
import com.dark.darknama.data.model.HomeSlide
import com.dark.darknama.navigation.AppScreens
import com.dark.darknama.navigation.tvFocusItem
import com.dark.darknama.ui.home.HomeBannerViewModel
import com.dark.darknama.utils.InstalledApps
import com.dark.darknama.utils.LauncherApp
import com.dark.darknama.utils.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * TV launcher home: clock and quick buttons, the newest releases (hero + poster row) and an
 * app tray. Layout follows Matcher's tvOS-style home; the look is the Liquid Glass theme.
 */
@Composable
fun HomeScreen(navController: NavController, bannerViewModel: HomeBannerViewModel) {
    var showLibrary by remember { mutableStateOf(false) }
    val apps = rememberLauncherApps()
    val slides = bannerViewModel.slides

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "home-top") { HomeTopBar(navController) { showLibrary = true } }
            item(key = "home-hero") { HomeBanner(navController, bannerViewModel) }
            if (slides.isNotEmpty()) item(key = "home-new") { NewReleasesRow(slides, navController) }
            item(key = "home-apps") { AppTrayRow(apps) { showLibrary = true } }
        }
        if (showLibrary) AppLibraryDialog(apps) { showLibrary = false }
    }
}

/** Installed apps, reloaded whenever the launcher comes back to the foreground. */
@Composable
private fun rememberLauncherApps(): List<LauncherApp> {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val apps by produceState(emptyList<LauncherApp>(), refresh) {
        value = withContext(Dispatchers.IO) {
            InstalledApps.ordered(context, InstalledApps.load(context))
        }
    }
    return apps
}

@Composable
private fun HomeTopBar(navController: NavController, onApps: () -> Unit) {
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
    val date = remember(now) { SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(now)) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(greeting.uppercase(Locale.getDefault()), color = Color.White.copy(alpha = 0.75f),
                fontSize = 13.sp, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(time, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.width(16.dp))
                Text(date, color = Color.White.copy(alpha = 0.80f), fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 10.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(Icons.Default.Search, stringResource(R.string.search), "home-pill-search") {
                navController.navigate(AppScreens.Search.route) { launchSingleTop = true }
            }
            PillButton(Icons.Default.Apps, stringResource(R.string.home_all_apps), "home-pill-apps", onApps)
            PillButton(Icons.Default.Settings, stringResource(R.string.settings), "home-pill-settings") {
                navController.navigate(AppScreens.Settings.route) { launchSingleTop = true }
            }
        }
    }
}

@Composable
private fun PillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    focusKey: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier.tvFocusItem(focusKey).size(width = 60.dp, height = 48.dp)
            .goldFocus(focused, shape)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 24.dp))
}

@Composable
private fun NewReleasesRow(slides: List<HomeSlide>, navController: NavController) {
    val context = LocalContext.current
    Column {
        SectionTitle(stringResource(R.string.home_new_releases))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(slides, key = { it.key }) { slide ->
                CompactPosterCard(
                    title = slide.title, image = slide.poster, imdb = slide.imdb, year = slide.year,
                    typeLabel = stringResource(
                        if (slide is HomeSlide.MovieSlide) R.string.card_movie else R.string.card_series),
                    onClick = {
                        when (slide) {
                            is HomeSlide.MovieSlide -> {
                                StorageUtils.saveMovieToFile(context, slide.movie)
                                navController.navigate("single_movie/${slide.movie.id}")
                            }
                            is HomeSlide.SeriesSlide -> {
                                StorageUtils.saveSeriesToFile(context, slide.series)
                                navController.navigate("single_series/${slide.series.id}")
                            }
                        }
                    },
                    modifier = Modifier.width(150.dp),
                    focusKey = "home-${slide.key}"
                )
            }
        }
    }
}

@Composable
private fun AppTrayRow(apps: List<LauncherApp>, onAll: () -> Unit) {
    val context = LocalContext.current
    var focusedLabel by remember { mutableStateOf<String?>(null) }
    val panel = RoundedCornerShape(10.dp)
    Column {
        // Like Matcher's dock: the focused app's name is shown large above the row.
        Text(focusedLabel ?: stringResource(R.string.home_apps), color = Color.White,
            fontSize = 28.sp, fontWeight = FontWeight.Light, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(panel)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), panel)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(apps.take(24), key = { it.packageName }) { app ->
                    AppTile(app, "home-app-${app.packageName}",
                        onFocus = { gained ->
                            if (gained) focusedLabel = app.label
                            else if (focusedLabel == app.label) focusedLabel = null
                        }) { InstalledApps.launch(context, app) }
                }
                item(key = "all-apps") { AllAppsTile(onAll) }
            }
        }
    }
}

@Composable
private fun AppTile(app: LauncherApp, focusKey: String, onFocus: (Boolean) -> Unit, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) { onFocus(focused) }
    val hasBanner = app.banner != null
    val image by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.Default) {
            try {
                val drawable = app.banner ?: app.icon
                if (hasBanner) drawable?.toBitmap(320, 180)?.asImageBitmap()
                else drawable?.toBitmap(160, 160)?.asImageBitmap()
            } catch (_: Throwable) { null }
        }
    }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier.tvFocusItem(focusKey).size(width = 188.dp, height = 106.dp)
            .goldFocus(focused, shape, scaleOnFocus = true)
            .clip(shape)
            .background(if (hasBanner) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = image
        if (bitmap != null) {
            if (hasBanner) {
                Image(bitmap, contentDescription = app.label, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize())
            } else {
                Image(bitmap, contentDescription = app.label, modifier = Modifier.size(54.dp)
                    .padding(bottom = 0.dp))
                Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun AllAppsTile(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = Modifier.tvFocusItem("home-all-apps").size(width = 188.dp, height = 106.dp)
            .goldFocus(focused, shape, scaleOnFocus = true)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Apps, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.home_all_apps), color = Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun AppLibraryDialog(apps: List<LauncherApp>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val firstTile = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        try { firstTile.requestFocus() } catch (_: IllegalStateException) { }
    }
    val shape = RoundedCornerShape(12.dp)
    val rim = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f),
        Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.25f)))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 56.dp, vertical = 32.dp)) {
            Column(Modifier.fillMaxSize().clip(shape).background(Color(0xFF17110D).copy(alpha = 0.86f))
                .border(1.dp, rim, shape).padding(24.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_app_library), color = Color.White, fontSize = 28.sp,
                        fontWeight = FontWeight.Light, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.home_apps_count, apps.size),
                        color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                }
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                        LibraryTile(app, if (index == 0) Modifier.focusRequester(firstTile) else Modifier) {
                            InstalledApps.launch(context, app)
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTile(app: LauncherApp, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.Default) {
            try { (app.icon ?: app.banner)?.toBitmap(128, 128)?.asImageBitmap() } catch (_: Throwable) { null }
        }
    }
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier.fillMaxWidth().aspectRatio(1.15f)
            .goldFocus(focused, shape, scaleOnFocus = true)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon?.let { Image(it, contentDescription = app.label, modifier = Modifier.size(56.dp)) }
        Spacer(Modifier.height(8.dp))
        Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 16.sp)
    }
}
