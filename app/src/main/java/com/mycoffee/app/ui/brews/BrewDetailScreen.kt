package com.mycoffee.app.ui.brews

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.CoffeeMaker
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.platform.LocalContext
import com.mycoffee.app.export.loadSheets
import com.mycoffee.app.export.renderSheetPng
import com.mycoffee.app.export.shareImage
import com.mycoffee.app.export.writePdf
import com.mycoffee.app.ui.data.rememberFileExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch

@Composable
fun BrewDetailScreen(
    id: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onCompare: () -> Unit,
    onOpenBean: (Long) -> Unit,
) {
    val db = appDb()
    val scope = rememberCoroutineScope()
    val item by rememberFlowState<BrewWithNames?>(null, id) { db.brewDao().observeWithNames(id) }
    val methods by rememberFlowState(emptyList()) { db.methodDao().observeAll() }
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exportPdf = rememberFileExport("application/pdf") { out -> writePdf(context, loadSheets(db, setOf(id)), out) }
    val share: () -> Unit = {
        scope.launch {
            val uri = withContext(Dispatchers.IO) { loadSheets(db, setOf(id)).firstOrNull()?.let { renderSheetPng(context, it) } }
            if (uri != null) shareImage(context, uri)
        }
    }

    FormScaffold(
        title = "Shot",
        onBack = onBack,
        actions = {
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Modifier") }
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Plus") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Brand.Card) {
                listOf(
                    CardAction("Refaire ce shot", Icons.Outlined.Replay, run = onCopy),
                    CardAction("Comparer à un autre shot", Icons.AutoMirrored.Outlined.CompareArrows, run = onCompare),
                    CardAction("Partager (image)", Icons.Outlined.Share, run = share),
                    CardAction("Exporter en PDF", Icons.Outlined.PictureAsPdf) {
                        val date = item?.brew?.dateTime?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }
                        exportPdf("brew-${date ?: id}.pdf")
                    },
                    CardAction("Supprimer", Icons.Outlined.Delete, danger = true) { confirmDelete = true },
                ).forEach { ActionItem(it) { menu = false } }
            }
        },
    ) {
        val current = item ?: return@FormScaffold
        val brew = current.brew
        val method = methods.find { it.id == brew.methodId }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            MethodIcon(method, 96.dp)
            Spacer(Modifier.height(10.dp))
            Text(current.methodName ?: "Espresso", style = MaterialTheme.typography.titleMedium)
            Text(brew.dateTime.formatDateTime(), style = MaterialTheme.typography.bodySmall, color = Brand.Label)
        }

        SectionTitle("Café")
        WhiteCard(onClick = brew.beanId?.let { beanId -> { onOpenBean(beanId) } }) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(current.beanName ?: "Non renseigné", style = MaterialTheme.typography.titleSmall)
                if (!current.roaster.isNullOrBlank()) {
                    Text(current.roaster, style = MaterialTheme.typography.bodyMedium, color = Brand.Label)
                }
            }
        }

        if (current.grinderName != null || current.brewerName != null || current.basketName != null || current.waterName != null) {
            SectionTitle("Matériel")
            WhiteCard {
                current.grinderName?.let { EquipmentLine(EquipmentType.GRINDER.icon(), it, brew.grindSetting) }
                current.brewerName?.let { EquipmentLine(Icons.Outlined.CoffeeMaker, it, null) }
                current.basketName?.let { EquipmentLine(EquipmentType.PORTAFILTER.icon(), it, null) }
                current.waterName?.let { EquipmentLine(EquipmentType.WATER.icon(), it, null) }
            }
        }

        SectionTitle("Shot")
        TileRow {
            ValueTile("Dose (in)", brew.doseG?.let { "${it.fmt()} g" }, Modifier.weight(1f))
            ValueTile("Rendement (out)", brew.yieldG?.let { "${it.fmt()} g" }, Modifier.weight(1f))
        }
        TileRow {
            ValueTile("Temps", brew.timeSec?.fmtShot(), Modifier.weight(1f))
            ValueTile("Ratio", brew.ratio()?.let { "1:${it.fmt(2)}" }, Modifier.weight(1f))
        }
        TileRow {
            ValueTile("Préinfusion", brew.preinfusionSec?.fmtShot(), Modifier.weight(1f))
            ValueTile("Température", brew.tempC?.let { "${it.fmt()} °C" }, Modifier.weight(1f))
        }
        TileRow {
            ValueTile("Pression", brew.pressureBar?.let { "${it.fmt()} bar" }, Modifier.weight(1f))
            ValueTile("Profil", brew.pressureProfile.ifBlank { null }, Modifier.weight(1f))
        }
        TileRow {
            ValueTile("TDS", brew.tds?.let { "${it.fmt(2)} %" }, Modifier.weight(1f))
            ValueTile("Extraction", brew.extractionYield()?.let { "${it.fmt()} %" }, Modifier.weight(1f))
        }
        brew.dialInAdvice(beans.find { it.id == brew.beanId })?.let { AdviceCard("Prochain shot", it) }
        brew.waterG?.let { ValueTile("Eau (ancien brew filtre)", "${it.fmt()} g", Modifier.fillMaxWidth()) }

        SectionTitle("Dégustation")
        WhiteCard {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { RatingBadge(brew.rating, 24.dp, big = true) }
            RadarChart(
                brew.tasting(),
                Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                labels = TastingLabels,
            )
        }

        if (brew.notes.isNotBlank()) {
            SectionTitle("Notes")
            WhiteCard { Text(brew.notes, style = MaterialTheme.typography.bodyLarge) }
        }

        if (brew.photos.isNotEmpty()) {
            SectionTitle("Photos")
            PhotoGallery(brew.photos)
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            what = "ce shot",
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    item?.brew?.let { db.brewDao().delete(it) }
                    onBack()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun EquipmentLine(icon: ImageVector, name: String, detail: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(34.dp), tint = Brand.Text)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(name, style = MaterialTheme.typography.titleSmall)
            if (!detail.isNullOrBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
