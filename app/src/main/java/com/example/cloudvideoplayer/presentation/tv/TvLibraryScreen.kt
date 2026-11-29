package com.example.cloudvideoplayer.presentation.tv

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.cloudvideoplayer.domain.model.MediaItem
import com.example.cloudvideoplayer.presentation.LibraryUiState
import com.example.cloudvideoplayer.presentation.LibraryViewModel

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvLibraryScreen(
    viewModel: LibraryViewModel,
    onItemClick: (MediaItem) -> Unit,
    onLoginRequired: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val currentPath = viewModel.currentPath

    BackHandler {
        viewModel.navigateBack()
    }

    Surface(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cloud Video Player - TV Library",
                        style = androidx.tv.material3.MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Path: ${if (currentPath.isEmpty()) "/" else currentPath}",
                        style = androidx.tv.material3.MaterialTheme.typography.bodyMedium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val hasRoot = viewModel.getHomeFolder().isNotEmpty()
                    Button(
                        onClick = {
                            android.util.Log.d("TvLibraryScreen", "Select Root Folder clicked")
                            viewModel.openRootFolderDialog()
                        }
                    ) {
                        Text(
                            text = "📁 Select Root",
                            color = if (hasRoot) Color(0xFF4CAF50) else androidx.tv.material3.MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.setAsRootFolder(currentPath)
                            Toast.makeText(context, "Root folder saved: $currentPath", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("💾 Save Root")
                    }
                    if (currentPath != viewModel.getHomeFolder() && currentPath.isNotEmpty()) {
                        Button(
                            onClick = { viewModel.navigateBack() }
                        ) {
                            Text("⬅️ Back")
                        }
                    }
                    Button(
                        onClick = { viewModel.goToHomeFolder() }
                    ) {
                        Text("🏠 Home")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when (val state = uiState) {
                is LibraryUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Loading library...")
                    }
                }
                is LibraryUiState.Unauthenticated -> {
                    onLoginRequired()
                }
                is LibraryUiState.Success -> {
                    val gridState = rememberLazyGridState()
                    val selectedIndex by viewModel.selectedIndex.collectAsState()
                    val displayItems = state.items

                    LaunchedEffect(selectedIndex, currentPath, displayItems.size) {
                        if (selectedIndex >= 0 && selectedIndex < displayItems.size) {
                            try {
                                gridState.scrollToItem(selectedIndex)
                            } catch (_: Exception) {}
                        }
                    }

                    if (currentPath.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Please click the 📁 Select Root button above to choose your root folder.")
                        }
                    } else if (displayItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No items found in this folder.")
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(displayItems) { index, item ->
                                val isMovieFolder = viewModel.isAtMovieLevel
                                androidx.tv.material3.Card(
                                    onClick = {
                                        when (item) {
                                            is MediaItem.Folder -> {
                                                if (isMovieFolder) {
                                                    viewModel.handleFolderClick(item, index) { video ->
                                                        onItemClick(video)
                                                    }
                                                } else {
                                                    viewModel.navigateToFolder(item, index)
                                                }
                                            }
                                            is MediaItem.VideoItem -> onItemClick(item)
                                        }
                                    },
                                    modifier = Modifier
                                        .height(180.dp)
                                        .width(260.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val thumbnailUrl = when (item) {
                                            is MediaItem.VideoItem -> item.thumbnailUrl
                                            is MediaItem.Folder -> item.thumbnailUrl
                                        }
                                        if (thumbnailUrl != null) {
                                            coil.compose.AsyncImage(
                                                model = thumbnailUrl,
                                                contentDescription = item.name,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = if (thumbnailUrl != null) 0.4f else 0.0f))
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = when (item) {
                                                    is MediaItem.Folder -> if (isMovieFolder) "🎬 ${item.name}" else "📁 ${item.name}"
                                                    is MediaItem.VideoItem -> item.name
                                                },
                                                style = androidx.tv.material3.MaterialTheme.typography.titleMedium,
                                                color = androidx.compose.ui.graphics.Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is LibraryUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Error: ${state.message}")
                    }
                }
            }
        }
    }

    val dialogState by viewModel.rootFolderDialogState.collectAsState()

    if (dialogState.isVisible) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.closeRootFolderDialog() },
            containerColor = androidx.compose.ui.graphics.Color(0xFF1E1E24),
            titleContentColor = androidx.compose.ui.graphics.Color.White,
            textContentColor = androidx.compose.ui.graphics.Color.White,
            title = {
                Column {
                    Text("Select Root Folder", color = androidx.compose.ui.graphics.Color.White)
                    Text("Path: ${if (dialogState.currentPath.isEmpty()) "/" else dialogState.currentPath}", style = androidx.tv.material3.MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.LightGray)
                }
            },
            text = {
                Column(modifier = Modifier.height(350.dp).fillMaxWidth()) {
                    if (dialogState.pathStack.size > 1) {
                        androidx.compose.material3.TextButton(onClick = { viewModel.dialogNavigateBack() }) {
                            Text("⬅️ Back to Parent", color = androidx.compose.ui.graphics.Color(0xFF90CAF9))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (dialogState.folders.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No folders found.", color = androidx.compose.ui.graphics.Color.White)
                        }
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(androidx.compose.ui.graphics.Color(0xFF2D2D35), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        ) {
                            items(dialogState.folders) { folder ->
                                androidx.compose.material3.ListItem(
                                    headlineContent = { Text(folder.name, color = androidx.compose.ui.graphics.Color.White) },
                                    colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color(0xFF2D2D35)),
                                    modifier = Modifier.clickable {
                                        android.util.Log.d("TvLibraryScreen", "Clicked dialog folder: ${folder.name}")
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
                    android.util.Log.d("TvLibraryScreen", "Clicked Save button in root folder dialog")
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
private fun PopupCtaButton(
    text: String,
    isPrimary: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val backgroundColor = when {
        isFocused -> androidx.compose.ui.graphics.Color(0xFFFFC107) // High-contrast Amber/Yellow when focused ("standing on it")
        isPrimary -> androidx.compose.ui.graphics.Color(0xFF00B0FF) // Bright Cyan/Blue for primary CTA
        else -> androidx.compose.ui.graphics.Color(0xFF2A2D32) // Dark muted surface for secondary CTA
    }

    val contentColor = if (isFocused || isPrimary) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White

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
                color = if (isFocused) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Transparent,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
    ) {
        Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
