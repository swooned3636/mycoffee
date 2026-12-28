package com.mycoffee.app.ui.data

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mycoffee.app.export.AutoBackup
import com.mycoffee.app.export.Sheet
import com.mycoffee.app.export.exportBackup
import com.mycoffee.app.export.exportCsv
import com.mycoffee.app.export.loadSheets
import com.mycoffee.app.export.restoreBackup
import com.mycoffee.app.export.writePdf
import com.mycoffee.app.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.mycoffee.app.ui.theme.AppSettings
import com.mycoffee.app.ui.theme.Brand
import com.mycoffee.app.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.LocalDate

/** Returns a function that asks for a destination file (suggested name) and writes it with [write]. */
@Composable
fun rememberFileExport(mime: String, write: suspend (OutputStream) -> Unit): (String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentWrite by rememberUpdatedState(write)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)!!.use { currentWrite(it) }
                }
            }
            context.toast(if (result.isSuccess) "Fichier enregistré" else "Échec : ${result.exceptionOrNull()?.message}")
        }
    }
    return { name -> launcher.launch(name) }
}

fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

@Composable
fun DataScreen() {
    val db = appDb()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val brews by rememberFlowState(emptyList()) { db.brewDao().observeAll() }
    val equipment by rememberFlowState(emptyList()) { db.equipmentDao().observeAll() }
    val today = LocalDate.now()

    val exportJournal = rememberFileExport("application/pdf") { writePdf(context, loadSheets(db), it) }
    val exportBlank = rememberFileExport("application/pdf") { writePdf(context, listOf(Sheet.Blank), it) }
    val exportTable = rememberFileExport("text/csv") { exportCsv(db, it) }
    val exportZip = rememberFileExport("application/zip") { exportBackup(context, db, it) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pendingRestore = it }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if (folder != null) AutoBackup.enable(context, folder)
    }

    BrandScaffold(header = { BrandHeader("Données", large = true) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WhiteCard {
                Row {
                    LabeledValue("Grains", beans.count { !it.wishlist }.toString(), Modifier.weight(1f))
                    LabeledValue("Shots", brews.size.toString(), Modifier.weight(1f))
                    LabeledValue("Matériel", equipment.size.toString(), Modifier.weight(1f))
                }
            }

            SectionTitle("Apparence")
            WhiteCard {
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = AppSettings.themeMode == mode
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Brand.Terracotta else Brand.Background)
                                .selectable(selected, role = Role.RadioButton) { AppSettings.updateTheme(mode) }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Brand.OnTerracotta else Brand.Text,
                            )
                        }
                    }
                }
            }

            SectionTitle("Coffee Journal")
            ActionRow(Icons.Outlined.PictureAsPdf, "Journal PDF", "Une page par shot, prête à imprimer") {
                if (brews.isEmpty()) context.toast("Aucun shot à exporter") else exportJournal("mycoffee-journal-$today.pdf")
            }
            ActionRow(Icons.Outlined.Description, "Fiche espresso vierge", "PDF à remplir à la main") {
                exportBlank("fiche-espresso.pdf")
            }

            SectionTitle("Export")
            ActionRow(Icons.Outlined.TableChart, "Tableau CSV", "Tous les shots, s'ouvre dans Excel") {
                exportTable("mycoffee-shots-$today.csv")
            }

            SectionTitle("Sauvegarde")
            ActionRow(Icons.Outlined.Save, "Sauvegarder", "Cafés, matériel, shots et photos (.zip)") {
                exportZip("mycoffee-sauvegarde-$today.zip")
            }
            ActionRow(Icons.Outlined.Restore, "Restaurer une sauvegarde", "Remplace toutes les données actuelles") {
                pickBackup.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "*/*"))
            }
            SwitchTile("Sauvegarde automatique", AutoBackup.enabled) { on ->
                if (on) pickFolder.launch(null) else AutoBackup.disable(context)
            }
            Text(
                if (AutoBackup.enabled) AutoBackup.status ?: "Première sauvegarde en cours…"
                else "Chaque semaine dans un dossier de ton choix ; les 5 dernières sont gardées.",
                Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Label,
            )
            Text(
                "Astuce : choisis Google Drive dans le sélecteur de fichiers pour garder ta sauvegarde en sécurité.",
                Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Label,
            )
        }
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = Brand.Card,
            title = { Text("Restaurer cette sauvegarde ?") },
            text = { Text("Toutes les données actuelles seront remplacées par celles du fichier.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    scope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)!!.use { restoreBackup(context, db, it) }
                            }
                        }
                        context.toast(
                            result.fold(
                                { "Restauré : ${it.beans.size} cafés, ${it.brews.size} shots" },
                                { "Fichier de sauvegarde invalide" },
                            ),
                        )
                    }
                }) { Text("Restaurer", color = Brand.Danger) }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    WhiteCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(28.dp), tint = Brand.Terracotta)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Brand.Label)
        }
    }
}
