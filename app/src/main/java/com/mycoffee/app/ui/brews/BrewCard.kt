package com.mycoffee.app.ui.brews

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.BrewMethod
import com.mycoffee.app.data.BrewWithNames
import com.mycoffee.app.data.fmt
import com.mycoffee.app.data.fmtShot
import com.mycoffee.app.data.ratio
import com.mycoffee.app.data.relativeDay
import com.mycoffee.app.ui.CardShape
import com.mycoffee.app.ui.MethodIcon
import com.mycoffee.app.ui.RadarChart
import com.mycoffee.app.ui.RatingBadge
import com.mycoffee.app.ui.tasting
import com.mycoffee.app.ui.theme.Brand

data class CardAction(val label: String, val icon: ImageVector, val danger: Boolean = false, val run: () -> Unit)

/** Brew summary card: method icon + rating, key metrics, tasting radar. Long-press opens [actions]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrewCard(
    item: BrewWithNames,
    method: BrewMethod?,
    onClick: () -> Unit,
    showBean: Boolean = true,
    actions: List<CardAction> = emptyList(),
) {
    val brew = item.brew
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(Brand.Card)
                .combinedClickable(onClick = onClick, onLongClickLabel = "Actions", onLongClick = { if (actions.isNotEmpty()) menu = true })
                .padding(16.dp),
        ) {
            if (showBean) {
                Text(
                    item.beanName ?: "Grain non renseigné",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(item.roaster?.takeIf { it.isNotBlank() }, item.methodName).joinToString(" · ")
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
                Spacer(Modifier.height(10.dp))
            }
            Row {
                Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MethodIcon(method, 62.dp)
                    Spacer(Modifier.height(8.dp))
                    RatingBadge(brew.rating, size = 16.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Metric(Icons.Outlined.Scale, "Dose", brew.doseG?.let { "${it.fmt()} g" })
                    Metric(Icons.Outlined.LocalCafe, "Rendement", (brew.yieldG ?: brew.waterG)?.let { "${it.fmt()} g" })
                    Metric(Icons.Outlined.Percent, "Ratio", brew.ratio()?.let { "1:${it.fmt()}" })
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Metric(Icons.Outlined.Timer, "Temps", brew.timeSec?.fmtShot())
                    Metric(Icons.Outlined.Thermostat, "Température", brew.tempC?.let { "${it.fmt()} °C" })
                    Metric(Icons.Outlined.Speed, "Pression", brew.pressureBar?.let { "${it.fmt()} bar" })
                }
                RadarChart(brew.tasting(), Modifier.size(86.dp))
            }
            if (brew.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.StickyNote2, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(brew.notes, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                brew.dateTime.relativeDay(),
                Modifier.align(Alignment.End),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Brand.Card) {
            actions.forEach { action -> ActionItem(action) { menu = false } }
        }
    }
}

@Composable
fun ActionItem(action: CardAction, close: () -> Unit) {
    val color = if (action.danger) Brand.Danger else Brand.Text
    DropdownMenuItem(
        text = { Text(action.label, color = color) },
        leadingIcon = { Icon(action.icon, null, tint = color) },
        onClick = { close(); action.run() },
    )
}

@Composable
private fun Metric(icon: ImageVector, label: String, value: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, label, Modifier.size(17.dp), tint = Brand.Text)
        Spacer(Modifier.width(5.dp))
        Text(value ?: "-", style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}
