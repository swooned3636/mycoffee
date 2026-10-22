package com.mycoffee.app.ui.beans

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.LabelInfo
import com.mycoffee.app.data.LabelScanner
import com.mycoffee.app.data.Photos
import com.mycoffee.app.data.fmt
import com.mycoffee.app.ui.WhiteCard
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch

/** Fills blank fields from a scanned label; returns the new draft and how many fields were filled. */
fun BeanDraft.withLabel(info: LabelInfo): Pair<BeanDraft, Int> {
    var filled = 0
    fun pick(current: String, found: String?): String =
        if (current.isBlank() && !found.isNullOrBlank()) found.also { filled++ } else current
    val draft = copy(
        name = pick(name, info.name),
        roaster = pick(roaster, info.roaster),
        country = pick(country, info.country),
        region = pick(region, info.region),
        producer = pick(producer, info.producer),
        altitude = pick(altitude, info.altitudeM?.toString()),
        varietal = pick(varietal, info.varietal),
        process = pick(process, info.process),
        flavorNotes = pick(flavorNotes, info.flavorNotes),
        weight = pick(weight, info.weightG?.fmt(0)),
        roastLevel = roastLevel ?: info.roastLevel?.also { filled++ },
        roastDate = roastDate ?: info.roastDate?.also { filled++ },
        decaf = decaf || info.decaf,
    )
    return draft to filled
}

/**
 * "Scan the label" card: takes or picks a photo of the bag, keeps it as a bean photo,
 * runs OCR and reports the result through [onScanned].
 */
@Composable
fun LabelScanCard(onScanned: (photo: String, info: LabelInfo, rawText: String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    fun scan(uri: Uri) {
        busy = true
        scope.launch {
            runCatching {
                val photo = Photos.import(context, uri)
                val (info, raw) = LabelScanner.read(context, Photos.file(context, photo))
                onScanned(photo, info, raw)
            }.onFailure {
                Toast.makeText(context, "Impossible de lire l'étiquette", Toast.LENGTH_SHORT).show()
            }
            busy = false
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let(::scan)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::scan)
    }

    WhiteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DocumentScanner, null, Modifier.size(32.dp), tint = Brand.Terracotta)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Scanner l'étiquette", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Photographie le sachet : la fiche se remplit toute seule.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.Label,
                )
            }
            if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = Brand.Terracotta, strokeWidth = 2.5.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScanButton(Icons.Outlined.PhotoCamera, "Photo", filled = true, enabled = !busy, modifier = Modifier.weight(1f)) {
                val uri = Photos.newCameraUri(context)
                cameraUri = uri
                camera.launch(uri)
            }
            ScanButton(Icons.Outlined.PhotoLibrary, "Galerie", filled = false, enabled = !busy, modifier = Modifier.weight(1f)) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }
}

@Composable
private fun ScanButton(icon: ImageVector, label: String, filled: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val content: @Composable RowScope.() -> Unit = {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = shape,
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Terracotta),
            content = content,
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = shape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Brand.Terracotta),
            content = content,
        )
    }
}

/** Shows how many fields the scan filled, with the raw text to copy anything it missed. */
@Composable
fun ScanResultCard(filled: Int, rawText: String, onDismiss: () -> Unit) {
    var showText by remember { mutableStateOf(false) }
    WhiteCard {
        Text(
            if (filled > 0) "Étiquette lue : $filled champ${if (filled > 1) "s" else ""} rempli${if (filled > 1) "s" else ""}. Vérifie avant d'enregistrer."
            else "Aucun champ reconnu. Le texte lu est disponible ci-dessous.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Row {
            TextButton(onClick = { showText = !showText }) {
                Text(if (showText) "Masquer le texte lu" else "Voir le texte lu", color = Brand.Terracotta)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("OK", color = Brand.Terracotta) }
        }
        if (showText) {
            SelectionContainer {
                Text(rawText.ifBlank { "(aucun texte)" }, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            }
        }
    }
}
