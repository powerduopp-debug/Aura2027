package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.VisionBoardMeta
import com.example.data.VisionTemplate
import com.example.ui.components.LockedFullScreenOverlay
import com.example.vision.VisionCollageRenderer
import com.example.vision.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VisionBoardScreen(
    savedBoards: List<VisionBoardMeta>,
    onSaveBoardMeta: (title: String, template: VisionTemplate, affirmations: List<String>, photoCount: Int, localPath: String) -> Unit,
    onDeleteBoardMeta: (String) -> Unit,
    onNotify: (String) -> Unit,
    isLocked: Boolean = false,
    priceLabel: String = "$4.99",
    onUnlockClick: () -> Unit = {},
    onBackToTimer: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var boardTitle by remember { mutableStateOf("2027 Dream Life") }
    var selectedTemplate by remember { mutableStateOf(VisionTemplate.COQUETTE_PASTEL) }
    val selectedPhotos = remember { mutableStateListOf<Uri>() }
    val affirmations = remember {
        mutableStateListOf<String>().apply { addAll(VisionTemplate.COQUETTE_PASTEL.defaultAffirmations) }
    }
    var newStickerText by remember { mutableStateOf("") }
    var shuffleSeed by remember { mutableIntStateOf(0) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isWorkingAction by remember { mutableStateOf(false) }

    var showWallpaperSheet by remember { mutableStateOf(false) }
    var activeWallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showStickerDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (multiple photos)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    uris.mapNotNull { VisionCollageRenderer.copyPhotoUriToInternal(context, it) }
                }
                selectedPhotos.addAll(copied.take((15 - selectedPhotos.size).coerceAtLeast(0)))
                onNotify("Added ${copied.size} photos to your board ✨")
            }
        }
    }

    // Re-render collage whenever user photos, template, title, stickers, or shuffle changes
    LaunchedEffect(
        selectedPhotos.toList(),
        selectedTemplate,
        boardTitle,
        affirmations.toList(),
        shuffleSeed
    ) {
        isRendering = true
        val rendered = VisionCollageRenderer.renderCollage(
            context = context,
            photoUris = selectedPhotos.toList(),
            title = boardTitle.ifBlank { "2027 Vision" },
            template = selectedTemplate,
            affirmations = affirmations.toList(),
            shuffleSeed = shuffleSeed
        )
        previewBitmap = rendered
        isRendering = false
    }

    LockedFullScreenOverlay(
        locked = isLocked,
        title = "Vision Board Studio Locked",
        description = "Upload your photos to build custom Pinterest-style 2027 collages and set them as your phone wallpaper.",
        priceLabel = priceLabel,
        onUnlockClick = onUnlockClick,
        onBackToTimer = onBackToTimer
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal clean header strictly for Pinterest Vision Board Creator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Vision Board Studio", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Upload your photos into an aesthetic Pinterest collage & set as wallpaper.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Aesthetic collage template selector (matching the 3 uploaded reference styles)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VisionTemplate.entries.forEach { tpl ->
                    FilterChip(
                        selected = selectedTemplate == tpl,
                        onClick = {
                            selectedTemplate = tpl
                            affirmations.clear()
                            affirmations.addAll(tpl.defaultAffirmations)
                        },
                        label = { Text(tpl.label) },
                        modifier = Modifier.testTag("vision_tpl_${tpl.name.lowercase()}")
                    )
                }
            }
        }

        // Live 9:16 Wallpaper-Ready Vision Board Collage Preview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Custom Pinterest Vision Board Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isRendering) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(12.dp)
                                .size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    }
                }
                if (selectedPhotos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(18.dp)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color.White)
                            Text(
                                "Tap to upload your photos",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Upload + Shuffle Primary Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("vision_upload_photos_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (selectedPhotos.isEmpty()) "Upload Photos" else "Add (${selectedPhotos.size}/15)"
                    )
                }
                OutlinedButton(
                    onClick = { shuffleSeed += 1 },
                    enabled = selectedPhotos.size > 1,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("vision_shuffle_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle layout", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        // Uploaded photos strip with quick remove
        if (selectedPhotos.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(selectedPhotos.toList()) { uri ->
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Uploaded vision photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                IconButton(
                                    onClick = { selectedPhotos.remove(uri) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Board title & affirmation sticker customizer
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = boardTitle,
                        onValueChange = { boardTitle = it.take(30) },
                        label = { Text("Board Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vision_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Affirmation Stickers", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { showStickerDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Sticker")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        affirmations.toList().forEach { label ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    IconButton(
                                        onClick = { affirmations.remove(label) }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove sticker",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wallpaper / Save to Gallery / Save Board actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        activeWallpaperBitmap = previewBitmap
                        if (activeWallpaperBitmap != null) showWallpaperSheet = true
                    },
                    enabled = previewBitmap != null && !isWorkingAction,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("vision_set_wallpaper_button")
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set as Phone Wallpaper", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                isWorkingAction = true
                                VisionCollageRenderer.saveBoardToGallery(context, bmp, boardTitle)
                                    .onSuccess { onNotify("Saved to Pictures/Aura2027 📸") }
                                    .onFailure { onNotify(it.localizedMessage ?: "Could not save image.") }
                                isWorkingAction = false
                            }
                        },
                        enabled = previewBitmap != null && !isWorkingAction,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vision_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }

                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                isWorkingAction = true
                                val path = VisionCollageRenderer.saveBoardToAppStorage(context, bmp, boardTitle)
                                onSaveBoardMeta(
                                    boardTitle.ifBlank { "2027 Vision Board" },
                                    selectedTemplate,
                                    affirmations.toList(),
                                    selectedPhotos.size,
                                    path
                                )
                                isWorkingAction = false
                            }
                        },
                        enabled = previewBitmap != null && !isWorkingAction,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vision_save_board_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Board")
                    }
                }
            }
        }

        // Saved Boards Strip
        if (savedBoards.isNotEmpty()) {
            item {
                Text("Saved Boards", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(savedBoards, key = { it.id }) { board ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(148.dp)
                        ) {
                            Column {
                                val fileExists = board.localImagePath.isNotBlank() && File(board.localImagePath).exists()
                                if (fileExists) {
                                    AsyncImage(
                                        model = File(board.localImagePath),
                                        contentDescription = board.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clickable {
                                                scope.launch {
                                                    val loaded = withContext(Dispatchers.IO) {
                                                        BitmapFactory.decodeFile(board.localImagePath)
                                                    }
                                                    if (loaded != null) {
                                                        activeWallpaperBitmap = loaded
                                                        showWallpaperSheet = true
                                                    }
                                                }
                                            }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(board.templateEnum.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(board.title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        Text(
                                            "${board.photoCount} photos",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBoardMeta(board.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete board", modifier = Modifier.size(18.dp))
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

    if (showWallpaperSheet && activeWallpaperBitmap != null) {
        ModalBottomSheet(onDismissRequest = { showWallpaperSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Set Vision Board as Wallpaper", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Choose where to apply your 1080×1920 aesthetic collage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                WallpaperTarget.entries.forEach { target ->
                    Button(
                        onClick = {
                            val bmp = activeWallpaperBitmap ?: return@Button
                            showWallpaperSheet = false
                            scope.launch {
                                VisionCollageRenderer.setAsWallpaper(context, bmp, target)
                                    .onSuccess { onNotify("Wallpaper set on ${target.label} ✨") }
                                    .onFailure { onNotify(it.localizedMessage ?: "Could not set wallpaper.") }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(target.label)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showStickerDialog) {
        AlertDialog(
            onDismissRequest = { showStickerDialog = false },
            title = { Text("Add Affirmation Sticker") },
            text = {
                OutlinedTextField(
                    value = newStickerText,
                    onValueChange = { newStickerText = it.take(26) },
                    placeholder = { Text("e.g., Discipline. or 11:11") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newStickerText.trim()
                        if (clean.isNotEmpty() && affirmations.size < 10) {
                            affirmations.add(clean)
                            newStickerText = ""
                            showStickerDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStickerDialog = false }) { Text("Cancel") }
            }
        )
    }
}
