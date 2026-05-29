package com.example

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme
import com.example.wallpaper.CosmicWallpaperService
import com.example.wallpaper.WallpaperConfig
import com.example.wallpaper.WallpaperConfigRepository
import com.example.wallpaper.WallpaperTheme
import com.example.wallpaper.WallpaperRenderer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true, dynamicColor = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF070913)
                ) {
                    WallpaperStudioScreen()
                }
            }
        }
    }
}

fun launchWallpaperChooser(context: Context) {
    val componentName = ComponentName(context, CosmicWallpaperService::class.java)
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, componentName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback live wallpaper picker selection screen
        val fallbackIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallbackIntent)
        } catch (ex: Exception) {
            Toast.makeText(context, "Live Wallpapers not supported on this device.", Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LivePreviewFrame(
    config: WallpaperConfig,
    modifier: Modifier = Modifier
) {
    val renderer = remember { WallpaperRenderer() }
    val density = LocalDensity.current.density

    // Clock tick simulator running infinite frame ticks to force redraw at ~60fps
    var frameTick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { ns ->
                frameTick = ns
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, Color(0xFF1F294D), RoundedCornerShape(24.dp))
            .background(Color(config.theme.backgroundColor))
    ) {
        ComposeCanvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("wallpaper_interaction_canvas")
                .pointerInteropFilter { motionEvent ->
                    renderer.onTouchEvent(motionEvent, config.touchRipples)
                    true
                }
        ) {
            val width = size.width.toInt()
            val height = size.height.toInt()
            if (width > 0 && height > 0) {
                renderer.setSize(width, height)
                drawIntoCanvas { composeCanvas ->
                    val nativeCanvas = composeCanvas.nativeCanvas
                    renderer.render(nativeCanvas, config, density)
                }
            }
        }

        // Overlay Title and Subtitles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent),
                        startY = 0f,
                        endY = 160f
                    )
                )
                .padding(14.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF00FF87), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "REAL-TIME SIMULATION",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = config.theme.displayName,
                    color = Color(0xFF3DCEE3),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tap helper floating note
        if (config.touchRipples) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "gestures",
                        tint = Color(0xFF3DCEE3),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tap or drag to repel waves and particles",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ThemePresetCard(
    theme: WallpaperTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) Color(0xFF3DCEE3) else Color(0xFF15193B)
    val cardBg = if (isSelected) Color(0xFF13172F) else Color(0xFF0F1227)
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Box(
        modifier = modifier
            .width(135.dp)
            .height(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = theme.displayName,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                fontSize = 12.8.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Draw color dots representation
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color(theme.backgroundColor), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color(theme.accentColor1), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color(theme.accentColor2), CircleShape)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color(0xFF3DCEE3),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun CustomSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    displayValue: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1227)),
        border = BorderStroke(1.dp, Color(0xFF15193B)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = displayValue,
                    color = Color(0xFF3DCEE3),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF3DCEE3),
                    activeTrackColor = Color(0xFF3DCEE3),
                    inactiveTrackColor = Color(0xFF1F294D)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SwitchOptionCard(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1227)),
        border = BorderStroke(1.dp, Color(0xFF15193B)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF3DCEE3),
                    checkedTrackColor = Color(0xFF3DCEE3).copy(alpha = 0.4f),
                    uncheckedThumbColor = Color.LightGray,
                    uncheckedTrackColor = Color(0xFF1F294D)
                )
            )
        }
    }
}

@Composable
fun WallpaperStudioScreen() {
    val context = LocalContext.current
    var config by remember { mutableStateOf(WallpaperConfig()) }
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        config = WallpaperConfigRepository.loadConfig(context)
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF04060E))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "QUANTUM FLOW",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = "Aetherspace Design Studio",
                            color = Color(0xFF3DCEE3),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            Toast.makeText(
                                context,
                                "Double-buffered native wallpaper canvases running customized particle fluid calculations.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "info",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF04060E))
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = { launchWallpaperChooser(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3DCEE3),
                        contentColor = Color(0xFF070913)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("apply_wallpaper_button"),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "apply",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "ACTIVATE LIVE WALLPAPER",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        },
        containerColor = Color(0xFF070913)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Live Preview Frame
            LivePreviewFrame(
                config = config,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .testTag("live_preview_card")
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Themes
            SectionHeader(title = "DESIGN PRESETS", icon = Icons.Default.Settings)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val themes = WallpaperTheme.entries
                items(themes) { t ->
                    ThemePresetCard(
                        theme = t,
                        isSelected = config.theme == t,
                        onClick = {
                            val newConfig = config.copy(theme = t)
                            config = newConfig
                            WallpaperConfigRepository.saveConfig(context, newConfig)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Particles
            SectionHeader(title = "QUANTUM PARTICLES", icon = Icons.Default.Refresh)
            Spacer(modifier = Modifier.height(12.dp))

            // Slider: Particle Count
            CustomSlider(
                label = "Particle Density",
                value = config.particleCount.toFloat(),
                valueRange = 15f..150f,
                displayValue = "${config.particleCount} particles",
                onValueChange = {
                    val newConfig = config.copy(particleCount = it.toInt())
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Slider: Speed
            CustomSlider(
                label = "Flow Drift Speed",
                value = config.particleSpeed,
                valueRange = 0.5f..5.0f,
                displayValue = String.format("%.1fx", config.particleSpeed),
                onValueChange = {
                    val newConfig = config.copy(particleSpeed = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Slider: Particle Size
            CustomSlider(
                label = "Particle Radius",
                value = config.particleSize,
                valueRange = 2.0f..15.0f,
                displayValue = String.format("%.1fdp", config.particleSize),
                onValueChange = {
                    val newConfig = config.copy(particleSize = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Toggle: Constellation Grid
            SwitchOptionCard(
                label = "Plexus Network Lines",
                description = "Interconnect adjacent drifting particles inside gravitational grids",
                checked = config.connectParticles,
                onCheckedChange = {
                    val newConfig = config.copy(connectParticles = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Waves
            SectionHeader(title = "ENERGY RESONANCE WAVES", icon = Icons.Default.Favorite)
            Spacer(modifier = Modifier.height(12.dp))

            // Slider: Wave Amplitude
            CustomSlider(
                label = "Wave Amplitude",
                value = config.waveAmplitude,
                valueRange = 10.0f..100.0f,
                displayValue = String.format("%.0fdp", config.waveAmplitude),
                onValueChange = {
                    val newConfig = config.copy(waveAmplitude = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Slider: Wave Speed
            CustomSlider(
                label = "Wave Oscillation Frequency",
                value = config.waveSpeed,
                valueRange = 0.3f..4.0f,
                displayValue = String.format("%.1fx", config.waveSpeed),
                onValueChange = {
                    val newConfig = config.copy(waveSpeed = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Interaction
            SectionHeader(title = "USER INTERACTION", icon = Icons.Default.Star)
            Spacer(modifier = Modifier.height(12.dp))

            SwitchOptionCard(
                label = "Elastic Touch Repulsion",
                description = "Simulate repellant gravity shockwaves on tapping or dragging fingers",
                checked = config.touchRipples,
                onCheckedChange = {
                    val newConfig = config.copy(touchRipples = it)
                    config = newConfig
                    WallpaperConfigRepository.saveConfig(context, newConfig)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
