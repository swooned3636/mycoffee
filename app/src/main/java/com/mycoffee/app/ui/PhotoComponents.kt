package com.mycoffee.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mycoffee.app.data.Photos
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch

private val PhotoShape = RoundedCornerShape(12.dp)

@Composable
fun PhotoThumb(name: String, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    AsyncImage(
        model = Photos.file(context, name),
        contentDescription = if (onClick != null) "Agrandir la photo" else null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(PhotoShape)
            .background(Brand.Background)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    )
}

/** Editable photo strip: existing photos with a remove button, then "camera" and "gallery" tiles. */
@Composable
fun PhotoEditor(photos: List<String>, onAdd: (String) -> Unit, onRemove: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var viewing by remember { mutableStateOf<Int?>(null) }

    fun importAll(uris: List<Uri>) = scope.launch {
        uris.forEach { uri ->
            runCatching { Photos.import(context, uri) }
                .onSuccess(onAdd)
                .onFailure { Toast.makeText(context, "Impossible d'importer la photo", Toast.LENGTH_SHORT).show() }
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { importAll(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) importAll(listOf(uri))
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(photos, key = { _, name -> name }, contentType = { _, _ -> "photo" }) { i, name ->
            Box {
                PhotoThumb(name, 96.dp, onClick = { viewing = i })
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clickable(role = Role.Button) { onRemove(name) }
                        .padding(4.dp),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Icon(
                        Icons.Filled.Close,
                        "Retirer la photo",
                        Modifier
                            .size(24.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .padding(4.dp),
                        tint = Color.White,
                    )
                }
            }
        }
        item {
            AddPhotoTile(Icons.Outlined.PhotoCamera, "Appareil") {
                val uri = Photos.newCameraUri(context)
                cameraUri = uri
                camera.launch(uri)
            }
        }
        item {
            AddPhotoTile(Icons.Outlined.PhotoLibrary, "Galerie") {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
    viewing?.let { PhotoViewer(photos, it) { viewing = null } }
}

@Composable
private fun AddPhotoTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .size(96.dp)
            .clip(PhotoShape)
            .background(Brand.Card)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = Brand.Terracotta)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Terracotta)
    }
}

/** Read-only photo strip; tapping opens the full-screen viewer. */
@Composable
fun PhotoGallery(photos: List<String>, size: Dp = 140.dp) {
    if (photos.isEmpty()) return
    var viewing by remember { mutableStateOf<Int?>(null) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(photos, key = { _, name -> name }) { i, name -> PhotoThumb(name, size, onClick = { viewing = i }) }
    }
    viewing?.let { PhotoViewer(photos, it) { viewing = null } }
}

@Composable
fun PhotoViewer(photos: List<String>, start: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(initialPage = start) { photos.size }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                AsyncImage(
                    model = Photos.file(context, photos[page]),
                    contentDescription = "Photo ${page + 1} sur ${photos.size}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            ) { Icon(Icons.Filled.Close, "Fermer", tint = Color.White) }
            if (photos.size > 1) {
                Text(
                    "${pager.currentPage + 1} / ${photos.size}",
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(24.dp),
                    color = Color.White,
                )
            }
        }
    }
}
