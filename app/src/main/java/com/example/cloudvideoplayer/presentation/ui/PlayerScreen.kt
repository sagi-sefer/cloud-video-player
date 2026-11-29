package com.example.cloudvideoplayer.presentation.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.cloudvideoplayer.presentation.PlayerUiState
import com.example.cloudvideoplayer.presentation.PlayerViewModel
import kotlinx.coroutines.delay
import org.videolan.libvlc.util.VLCVideoLayout

@Composable
fun TvPlayerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .scale(if (isFocused) 1.25f else 1.0f)
            .background(
                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .focusable(interactionSource = interactionSource)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                        AndroidKeyEvent.KEYCODE_ENTER,
                        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            onClick()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    videoId: String,
    videoPath: String,
    videoTitle: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) }
    val uiState by viewModel.uiState.collectAsState()
    val showResumePrompt by viewModel.showResumePrompt.collectAsState()
    val isPlaying by viewModel.vlcPlayerManager.isPlaying.collectAsState()
    val currentPosition by viewModel.vlcPlayerManager.currentPosition.collectAsState()
    val duration by viewModel.vlcPlayerManager.duration.collectAsState()

    var showControls by remember { mutableStateOf(true) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Focus Requesters for D-Pad navigation
    val playPauseFocusRequester = remember { FocusRequester() }
    val backFocusRequester = remember { FocusRequester() }
    val settingsFocusRequester = remember { FocusRequester() }
    val rewindFocusRequester = remember { FocusRequester() }
    val fastForwardFocusRequester = remember { FocusRequester() }

    // Load video once when videoId changes
    LaunchedEffect(videoId) {
        viewModel.loadVideo(videoId, videoPath, videoTitle)
    }

    // Force Landscape during playback and save progress on dispose
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        onDispose {
            viewModel.saveProgress()
            activity?.requestedOrientation = originalOrientation
        }
    }

    // Auto-focus play/pause button when controls become visible
    LaunchedEffect(showControls) {
        if (showControls && !showSettingsDialog) {
            delay(150L)
            try {
                playPauseFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Focus requester safe call
            }
        }
    }

    // 5-second auto-hide controls timer (paused when settings dialog is open)
    LaunchedEffect(showControls, isPlaying, showSettingsDialog) {
        if (showControls && isPlaying && !showSettingsDialog) {
            delay(5000L)
            showControls = false
        }
    }

    // Position updates poller
    LaunchedEffect(isPlaying) {
        while (true) {
            viewModel.vlcPlayerManager.updatePosition()
            delay(1000L)
        }
    }

    // Immersive mode: hide system bars when controls are hidden, show when controls are shown
    DisposableEffect(showControls) {
        val activity = context as? Activity
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (showControls) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            val activity = context as? Activity
            if (activity != null) {
                val window = activity.window
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (keyEvent.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                    AndroidKeyEvent.KEYCODE_ENTER,
                    AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (!showControls && !showSettingsDialog) {
                            showControls = true
                            true
                        } else {
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_UP,
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN,
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT,
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!showControls && !showSettingsDialog) {
                            showControls = true
                            true
                        } else {
                            showControls = true
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_BACK -> {
                        if (showSettingsDialog) {
                            showSettingsDialog = false
                            true
                        } else if (showControls) {
                            showControls = false
                            true
                        } else {
                            viewModel.saveProgress()
                            viewModel.vlcPlayerManager.stop()
                            onBack()
                            true
                        }
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY,
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        if (isPlaying) viewModel.vlcPlayerManager.pause() else viewModel.vlcPlayerManager.resume()
                        showControls = true
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> {
                        viewModel.rewind()
                        showControls = true
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        viewModel.fastForward()
                        showControls = true
                        true
                    }
                    else -> false
                }
            }
            .clickable {
                if (!showSettingsDialog) {
                    showControls = !showControls
                }
            }
    ) {
        when (val state = uiState) {
            is PlayerUiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            is PlayerUiState.Error -> {
                Text(
                    text = "Error: ${state.message}",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is PlayerUiState.Ready -> {
                // VLC Video View Layout
                AndroidView(
                    factory = { ctx ->
                        VLCVideoLayout(ctx).apply {
                            viewModel.vlcPlayerManager.mediaPlayer.attachViews(this, null, false, false)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { _ ->
                        viewModel.vlcPlayerManager.mediaPlayer.detachViews()
                    }
                )

                // Resume Prompt Dialog
                if (showResumePrompt && state.savedProgress != null) {
                    val posMinutes = state.savedProgress.positionMs / 60000
                    AlertDialog(
                        onDismissRequest = { viewModel.startPlayback(0L) },
                        title = { Text("Resume Playback?") },
                        text = { Text("Would you like to resume playback from ${posMinutes}m?") },
                        confirmButton = {
                            PopupCtaButton(text = "Resume", isPrimary = true) {
                                viewModel.startPlayback(state.savedProgress.positionMs)
                            }
                        },
                        dismissButton = {
                            PopupCtaButton(text = "Start from Beginning", isPrimary = false) {
                                viewModel.startPlayback(0L)
                            }
                        }
                    )
                }

                // Transparent Overlay Controls with Gradient Scrims
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Top Scrim & Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)
                                    )
                                )
                                .align(Alignment.TopCenter)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isTv) {
                                        TvPlayerIconButton(
                                            onClick = onBack,
                                            focusRequester = backFocusRequester,
                                            modifier = Modifier.focusProperties {
                                                down = playPauseFocusRequester
                                                right = settingsFocusRequester
                                            }
                                        ) {
                                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                    Text(text = state.videoTitle, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                }
                                TvPlayerIconButton(
                                    onClick = { showSettingsDialog = true },
                                    focusRequester = settingsFocusRequester,
                                    modifier = Modifier.focusProperties {
                                        down = playPauseFocusRequester
                                        if (!isTv) {
                                            left = backFocusRequester
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                                }
                            }
                        }

                        // Bottom Scrim & Controls Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                    )
                                )
                                .align(Alignment.BottomCenter)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .align(Alignment.BottomCenter)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatTime(currentPosition),
                                        color = Color.White
                                    )
                                    Slider(
                                        value = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f,
                                        onValueChange = { progress ->
                                            val newPos = (progress * duration).toLong()
                                            viewModel.vlcPlayerManager.seekTo(newPos)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    )
                                    Text(
                                        text = formatTime(duration),
                                        color = Color.White
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TvPlayerIconButton(
                                        onClick = { viewModel.rewind() },
                                        focusRequester = rewindFocusRequester,
                                        modifier = Modifier.focusProperties {
                                            if (!isTv) {
                                                up = backFocusRequester
                                            }
                                            right = playPauseFocusRequester
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FastRewind,
                                            contentDescription = "Rewind 10 seconds",
                                            tint = Color.White
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(32.dp))

                                    TvPlayerIconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                viewModel.vlcPlayerManager.pause()
                                            } else {
                                                viewModel.vlcPlayerManager.resume()
                                            }
                                        },
                                        focusRequester = playPauseFocusRequester,
                                        modifier = Modifier.focusProperties {
                                            if (!isTv) {
                                                up = backFocusRequester
                                            }
                                            left = rewindFocusRequester
                                            right = fastForwardFocusRequester
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(32.dp))

                                    TvPlayerIconButton(
                                        onClick = { viewModel.fastForward() },
                                        focusRequester = fastForwardFocusRequester,
                                        modifier = Modifier.focusProperties {
                                            if (!isTv) {
                                                up = settingsFocusRequester
                                            }
                                            left = playPauseFocusRequester
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FastForward,
                                            contentDescription = "Fast Forward 10 seconds",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Audio & Subtitle Settings Dialog (scoped at PlayerScreen top-level)
                if (showSettingsDialog) {
                    val audioTracks = viewModel.vlcPlayerManager.getAudioTracksInfo()
                    val subtitleTracks = viewModel.vlcPlayerManager.getSubtitleTracksInfo()
                    val scrollState = rememberScrollState()

                    AlertDialog(
                        onDismissRequest = { showSettingsDialog = false },
                        title = { Text("Audio & Subtitles") },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(scrollState)
                            ) {
                                Text("Audio Tracks:", style = MaterialTheme.typography.titleSmall)
                                if (audioTracks.isEmpty()) {
                                    Text("No audio tracks available", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    audioTracks.forEach { track ->
                                        TrackButton(
                                            text = track.name,
                                            isSelected = track.isSelected,
                                            onClick = {
                                                val success = viewModel.vlcPlayerManager.selectAudioTrack(track.id)
                                                if (!success) {
                                                    Toast.makeText(context, "Failed to select audio track '${track.name}'.", Toast.LENGTH_LONG).show()
                                                } else {
                                                    showSettingsDialog = false
                                                }
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Subtitle Tracks:", style = MaterialTheme.typography.titleSmall)
                                TrackButton(
                                    text = "Off (Disable Subtitles)",
                                    isSelected = false,
                                    onClick = {
                                        viewModel.vlcPlayerManager.disableSubtitles()
                                        showSettingsDialog = false
                                    }
                                )
                                if (subtitleTracks.isEmpty()) {
                                    Text("No subtitle tracks available", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    subtitleTracks.forEach { track ->
                                        TrackButton(
                                            text = track.name,
                                            isSelected = track.isSelected,
                                            onClick = {
                                                val success = viewModel.vlcPlayerManager.selectSubtitleTrack(track.id)
                                                if (!success) {
                                                    Toast.makeText(context, "Failed to select subtitle '${track.name}'.", Toast.LENGTH_LONG).show()
                                                } else {
                                                    showSettingsDialog = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            PopupCtaButton(text = "Close", isPrimary = true) {
                                showSettingsDialog = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val backgroundColor = when {
        isFocused -> Color(0xFFFFC107) // High-contrast Amber/Yellow when focused ("standing on it")
        isSelected -> Color(0xFF00B0FF) // Bright Cyan/Blue when selected
        else -> Color(0xFF2A2D32) // Dark muted surface color for unselected/unfocused
    }

    val contentColor = if (isFocused) Color.Black else if (isSelected) Color.Black else Color.White

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(
                width = if (isFocused) 3.dp else if (isSelected) 2.dp else 0.dp,
                color = if (isFocused) Color.White else if (isSelected) Color(0xFF00E5FF) else Color.Transparent,
                shape = MaterialTheme.shapes.small
            )
    ) {
        Text(
            text = "${if (isSelected) "✓ " else ""}$text",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun PopupCtaButton(
    text: String,
    isPrimary: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val backgroundColor = when {
        isFocused -> Color(0xFFFFC107) // High-contrast Amber/Yellow when focused ("standing on it")
        isPrimary -> Color(0xFF00B0FF) // Bright Cyan/Blue for primary CTA
        else -> Color(0xFF2A2D32) // Dark muted surface for secondary CTA
    }

    val contentColor = if (isFocused || isPrimary) Color.Black else Color.White

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .padding(4.dp)
            .border(
                width = if (isFocused) 3.dp else 0.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = MaterialTheme.shapes.small
            )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
