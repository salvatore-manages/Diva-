package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiTaskState
import com.example.data.StyleSuggestion
import com.example.data.UiState
import com.example.ui.components.BevelButton
import com.example.ui.components.EmptyScrapState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlitchTitleText
import com.example.ui.components.RetroOsWindow
import com.example.ui.components.StickerBadge
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HotPink
import com.example.ui.theme.LimeSparkle
import com.example.ui.theme.MutedInk
import com.example.ui.theme.TulipRed
import com.example.ui.theme.Win95Ink

@Composable
fun StyleScreen(
    styleAiState: AiTaskState<List<StyleSuggestion>>,
    styleSavesState: UiState<List<StyleSuggestion>>,
    wallpaperPreset: String,
    onAnalyzeStyle: (description: String, photo: Bitmap?) -> Unit,
    onSaveStyleCard: (StyleSuggestion) -> Unit,
    onDeleteStyleSave: (String) -> Unit
) {
    val context = LocalContext.current
    var description by remember { mutableStateOf("") }
    // Photo lives strictly in Compose memory — never saved to disk or Firestore!
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewSaved by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedBitmap = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            } catch (_: Exception) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
        }
    }

    val savedCards = (styleSavesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlitchTitleText(
                text = "STYLE LAB",
                fontSize = 26.sp,
                mainColor = if (wallpaperPreset == "cream_scrap") ElectricBlue else CreamPaper
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip(label = "ANALYZE", selected = !viewSaved, onClick = { viewSaved = false }, sticker = "lips")
                GlassChip(label = "SAVED (${savedCards.size})", selected = viewSaved, onClick = { viewSaved = true }, sticker = "heart")
            }
        }

        if (!viewSaved) {
            item {
                RetroOsWindow(title = "FASHION.EXE — GEMINI LAB", sticker = "lips") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Upload a fit/selfie OR describe your vibe. Photos stay on your device & are never saved anywhere!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedInk
                        )

                        if (selectedBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(2.dp, Win95Ink, RoundedCornerShape(14.dp))
                            ) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Selected photo (stays on device)",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { selectedBitmap = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CreamPaper)
                                        .border(1.5.dp, Win95Ink, RoundedCornerShape(10.dp))
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = Win95Ink)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BevelButton(
                                text = if (selectedBitmap == null) "ADD PHOTO" else "SWAP PHOTO",
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("style_pick_photo_button")
                            )
                            if (selectedBitmap != null) {
                                IconButton(
                                    onClick = { selectedBitmap = null },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CreamPaper)
                                        .border(1.5.dp, Win95Ink, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Clear selected photo", tint = TulipRed)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = { if (it.length <= 400) description = it },
                            label = { Text("Describe your style, mood, or colors...") },
                            placeholder = { Text("e.g. baggy denim, wavy hair, electric blue & silver") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("style_description_input")
                        )

                        BevelButton(
                            text = "FaSHioN CHECK!!",
                            containerColor = LimeSparkle,
                            showCursor = true,
                            enabled = styleAiState !is AiTaskState.Loading,
                            onClick = { onAnalyzeStyle(description, selectedBitmap) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("style_analyze_button")
                        )
                    }
                }
            }

            when (styleAiState) {
                is AiTaskState.Loading -> {
                    item {
                        RetroOsWindow(title = "READING_VIBE.EXE", sticker = "sparkle") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = ElectricBlue)
                                Text(
                                    "Gemini is curating your outfits, hair, music & basics...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Win95Ink
                                )
                            }
                        }
                    }
                }
                is AiTaskState.Error -> {
                    item {
                        RetroOsWindow(title = "GLITCH.SYS", sticker = "bang") {
                            Text(styleAiState.message, color = TulipRed, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiTaskState.Success -> {
                    items(styleAiState.data) { card ->
                        StyleStickerCard(
                            card = card,
                            isSavedView = false,
                            onAction = { onSaveStyleCard(card) }
                        )
                    }
                }
                AiTaskState.Idle -> {
                    item {
                        RetroOsWindow(title = "STYLE_GUIDE.TXT", sticker = "tulip") {
                            EmptyScrapState(
                                title = "ready for a glow-up??",
                                subtitle = "hit FaSHioN CHECK and get 5 sticker cards: Outfit, Hair, Vibe, Music & Basics!",
                                sticker = "lips"
                            )
                        }
                    }
                }
            }
        } else {
            if (savedCards.isEmpty()) {
                item {
                    RetroOsWindow(title = "CLOSET_EMPTY.TXT", sticker = "bear") {
                        EmptyScrapState(
                            title = "no saved vibes yet",
                            subtitle = "tap SAVE on any Style Lab suggestion card to keep it forever!",
                            sticker = "sparkle"
                        )
                    }
                }
            } else {
                items(savedCards, key = { it.id }) { card ->
                    StyleStickerCard(
                        card = card,
                        isSavedView = true,
                        onAction = { onDeleteStyleSave(card.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleStickerCard(
    card: StyleSuggestion,
    isSavedView: Boolean,
    onAction: () -> Unit
) {
    RetroOsWindow(
        title = card.category.uppercase(),
        sticker = card.sticker
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            StickerBadge(sticker = card.sticker, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ElectricBlue
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = card.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Win95Ink
                )
                if (card.paletteNote.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "VIBE: ${card.paletteNote}",
                        style = MaterialTheme.typography.labelMedium,
                        color = HotPink
                    )
                }
            }
            IconButton(
                onClick = onAction,
                modifier = Modifier.testTag(if (isSavedView) "delete_style_button" else "save_style_button")
            ) {
                Icon(
                    imageVector = if (isSavedView) Icons.Filled.Delete else Icons.Filled.Bookmark,
                    contentDescription = if (isSavedView) "Delete saved style" else "Save style card",
                    tint = if (isSavedView) TulipRed else ElectricBlue
                )
            }
        }
    }
}
