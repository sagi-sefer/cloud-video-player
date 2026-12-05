package com.example.cloudvideoplayer.presentation.tv

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.example.cloudvideoplayer.domain.model.MediaItem
import com.example.cloudvideoplayer.presentation.LibraryUiState
import com.example.cloudvideoplayer.presentation.LibraryViewModel
import com.example.cloudvideoplayer.presentation.TvItem
import com.example.cloudvideoplayer.presentation.TvSection

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvLibraryScreen(
    viewModel: LibraryViewModel,
    onItemClick: (MediaItem) -> Unit,
    onLoginRequired: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val homeFolder = viewModel.getHomeFolder()

    BackHandler {
        viewModel.navigateBack()
    }

    var showSettingsDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            // Top Header with Title and Top-Right Settings Gear Icon Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cloud Video Player - TV",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (homeFolder.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Root: $homeFolder",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.LightGray
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState is LibraryUiState.Success && (uiState as LibraryUiState.Success).isCataloging) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color(0xFFFFC107),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Syncing index...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFC107),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Gear Settings Button (never selected by default)
                    Button(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Text(
                            text = "⚙️ Settings",
                            color = if (homeFolder.isNotEmpty()) Color(0xFF4CAF50) else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Content Body
            val sections = viewModel.getTvSections()

            when (val state = uiState) {
                is LibraryUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(color = Color(0xFFFFC107))
                            Text("Loading library index...", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        }
                    }
                }
                is LibraryUiState.Unauthenticated -> {
                    onLoginRequired()
                }
                is LibraryUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error: ${state.message}", color = Color.Red)
                    }
                }
                is LibraryUiState.Success -> {
                    if (homeFolder.isEmpty() || (sections.isEmpty() && !state.isCataloging)) {
                        // Image 01: Welcome Screen (First-time / No Root Folder)
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .background(Color(0xFF1E1E24), RoundedCornerShape(16.dp))
                                    .padding(32.dp)
                            ) {
                                Text(
                                    text = "Welcome to Cloud Video Player",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "To start working, please select your root video folder from Settings (⚙️).",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.LightGray
                                )
                            }
                        }
                    } else {
                        // Image 02 & 03: Categorized Navigation Grid
                        val focusRequester = remember { FocusRequester() }

                        LaunchedEffect(sections.size) {
                            if (sections.isNotEmpty()) {
                                try {
                                    focusRequester.requestFocus()
                                } catch (_: Exception) {}
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(sections) { rowIndex, section ->
                                Column {
                                    Text(
                                        text = section.level1Name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFC107),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                    ) {
                                        itemsIndexed(section.items) { colIndex, item ->
                                            val isTargetCard = (rowIndex == viewModel.tvLastFocusedRow && colIndex == viewModel.tvLastFocusedCol)
                                            val cardModifier = if (isTargetCard) Modifier.focusRequester(focusRequester) else Modifier

                                            TvItemCard(
                                                item = item,
                                                modifier = cardModifier,
                                                onFocus = {
                                                    viewModel.updateTvFocus(rowIndex, colIndex)
                                                },
                                                onClick = {
                                                    viewModel.updateTvFocus(rowIndex, colIndex)
                                                    onItemClick(item.videoItem)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Settings Menu Dialog (Contains the 3 menu options)
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("⚙️ Settings Menu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PopupCtaButton(text = "🔑 1. Dropbox login page", isPrimary = true) {
                        showSettingsDialog = false
                        onLoginRequired()
                    }
                    PopupCtaButton(text = "📁 2. Root folder selection", isPrimary = true) {
                        showSettingsDialog = false
                        viewModel.openRootFolderDialog()
                    }
                    PopupCtaButton(text = "🔄 3. Index sync", isPrimary = true) {
                        showSettingsDialog = false
                        viewModel.triggerFolderScan()
                        Toast.makeText(context, "Folder scan process started...", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                PopupCtaButton(text = "Close", isPrimary = false) {
                    showSettingsDialog = false
                }
            }
        )
    }

    // Root Folder Picker Dialog
    val dialogState by viewModel.rootFolderDialogState.collectAsState()

    if (dialogState.isVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.closeRootFolderDialog() },
            containerColor = Color(0xFF1E1E24),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Column {
                    Text("Select Root Folder", color = Color.White)
                    Text(
                        text = "Path: ${if (dialogState.currentPath.isEmpty()) "/" else dialogState.currentPath}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.LightGray
                    )
                }
            },
            text = {
                Column(modifier = Modifier.height(350.dp).fillMaxWidth()) {
                    if (dialogState.pathStack.size > 1) {
                        TextButton(onClick = { viewModel.dialogNavigateBack() }) {
                            Text("⬅️ Back to Parent", color = Color(0xFF90CAF9))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (dialogState.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(color = Color(0xFFFFC107))
                                Text("Fetching folder list...", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else if (dialogState.folders.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No folders found.", color = Color.White)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF2D2D35), RoundedCornerShape(8.dp))
                        ) {
                            items(dialogState.folders) { folder ->
                                ListItem(
                                    headlineContent = { Text(folder.name, color = Color.White) },
                                    colors = ListItemDefaults.colors(containerColor = Color(0xFF2D2D35)),
                                    modifier = Modifier.clickable {
                                        viewModel.navigateDialogFolder(folder)
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                PopupCtaButton(text = "Save", isPrimary = true) {
                    viewModel.saveSelectedRootFolder()
                    Toast.makeText(context, "Root folder saved successfully!", Toast.LENGTH_SHORT).show()
                }
            },
            dismissButton = {
                PopupCtaButton(text = "Cancel", isPrimary = false) {
                    viewModel.closeRootFolderDialog()
                }
            }
        )
    }
}

@Composable
private fun TvItemCard(
    item: TvItem,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val animatedScale by animateFloatAsState(targetValue = if (isFocused) 1.15f else 1.0f)

    Box(
        modifier = modifier
            .scale(animatedScale)
            .width(220.dp)
            .height(140.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                    onFocus()
                }
            }
            .clickable { onClick() }
            .background(Color(0xFF1C1F2B), RoundedCornerShape(12.dp))
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color(0xFFFFC107) else Color.White.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        if (item.thumbnailUrl != null) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .padding(12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isFocused) Color(0xFFFFC107) else Color.White
            )
        }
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
        isFocused -> Color(0xFFFFC107)
        isPrimary -> Color(0xFF00B0FF)
        else -> Color(0xFF2A2D32)
    }

    val contentColor = if (isFocused || isPrimary) Color.Black else Color.White

    androidx.compose.material3.Button(
        onClick = onClick,
        interactionSource = interactionSource,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .padding(4.dp)
            .border(
                width = if (isFocused) 3.dp else 0.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        androidx.compose.material3.Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
