package com.mycoffee.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.brews.ActionItem
import com.mycoffee.app.ui.brews.BrewCard
import com.mycoffee.app.ui.brews.CardAction
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenBean: (Long) -> Unit,
    onEditBean: (Long) -> Unit,
    onNewBean: (wishlist: Boolean) -> Unit,
    onOpenBrew: (Long) -> Unit,
    onNewBrew: (beanId: Long?) -> Unit,
    onCopyBrew: (Long) -> Unit,
    onCompareProfiles: () -> Unit,
    onStats: () -> Unit,
) {
    val db = appDb()
    val scope = rememberCoroutineScope()
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val brews by rememberFlowState(emptyList()) { db.brewDao().observeAll() }
    val usage by rememberFlowState(emptyList()) { db.brewDao().observeUsage() }
    val methods by rememberFlowState(emptyList()) { db.methodDao().observeAll() }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var beanToDelete by remember { mutableStateOf<Bean?>(null) }
    var brewToDelete by remember { mutableStateOf<Brew?>(null) }

    val methodsById = remember(methods) { methods.associateBy { it.id } }
    val usedByBean = remember(usage) { usage.associate { it.beanId to it.used } }
    val ratingByBean = remember(brews) {
        brews.mapNotNull { b -> b.brew.beanId?.takeIf { b.brew.rating > 0 }?.let { it to b.brew.rating } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, ratings) -> ratings.average() }
    }
    val q = query.trim()

    BrandScaffold(
        header = {
            BrandHeader(
                title = "Accueil",
                large = true,
                titleContent = if (searching) { { SearchField(query) { query = it } } } else null,
                actions = {
                    if (tab == 0) {
                        IconButton(onClick = { showArchived = !showArchived }) {
                            Icon(
                                if (showArchived) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2,
                                "Afficher les sacs archivés",
                            )
                        }
                    } else if (tab == 1 && !searching) {
                        IconButton(onClick = onStats) { Icon(Icons.Outlined.Insights, "Statistiques") }
                        IconButton(onClick = onCompareProfiles) {
                            Icon(Icons.AutoMirrored.Outlined.CompareArrows, "Comparer les profils de pression")
                        }
                    }
                    IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                        Icon(
                            if (searching) Icons.Filled.Close else Icons.Filled.Search,
                            if (searching) "Fermer la recherche" else "Rechercher",
                        )
                    }
                },
                bottom = { SegmentedTabs(listOf("Grains", "Shots", "À essayer"), tab) { tab = it } },
            )
        },
        fab = { BrandFab(onClick = { if (tab == 1) onNewBrew(null) else onNewBean(tab == 2) }, "Ajouter") },
    ) { padding ->
        if (tab != 1) {
            val wishlist = tab == 2
            val visible = remember(beans, wishlist, showArchived, q) {
                beans.filter {
                    it.wishlist == wishlist && (wishlist || showArchived || !it.archived) && (q.isEmpty() || it.matches(q))
                }
            }
            val alerts = remember(beans, usedByBean, wishlist, q) {
                if (wishlist || q.isNotEmpty()) emptyList() else {
                    beans.map { it to it.alerts(usedByBean[it.id] ?: 0.0) }.filter { it.second.isNotEmpty() }
                }
            }
            val groups = remember(visible) {
                visible.groupBy { it.roaster.ifBlank { "Torréfacteur inconnu" } }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
            }
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            ) {
                if (visible.isEmpty()) {
                    item {
                        EmptyState(
                            when {
                                q.isNotEmpty() -> "Aucun résultat."
                                wishlist -> "Aucun café à essayer. Note le prochain avec +."
                                else -> "Aucun grain. Ajoute un sac avec +."
                            },
                        )
                    }
                }
                if (alerts.isNotEmpty()) {
                    item(key = "alerts", contentType = "alerts") {
                        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                            WhiteCard {
                                alerts.forEach { (bean, messages) ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenBean(bean.id) }
                                            .heightIn(min = 48.dp),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(bean.name, style = MaterialTheme.typography.titleSmall)
                                        Text(messages.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = Brand.Terracotta)
                                    }
                                }
                            }
                        }
                    }
                }
                groups.forEach { (roaster, list) ->
                    item(key = "h_$roaster", contentType = "header") {
                        Text(
                            roaster,
                            Modifier
                                .padding(start = 20.dp, top = 16.dp, bottom = 10.dp)
                                .semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    item(key = "r_$roaster", contentType = "row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(list, key = { it.id }, contentType = { "bean" }) { bean ->
                                BeanCard(
                                    bean = bean,
                                    usedG = usedByBean[bean.id] ?: 0.0,
                                    avgRating = ratingByBean[bean.id],
                                    onClick = { onOpenBean(bean.id) },
                                    actions = listOfNotNull(
                                        CardAction("Acheté", Icons.Outlined.ShoppingBag) {
                                            scope.launch { db.beanDao().upsert(bean.copy(wishlist = false)) }
                                        }.takeIf { bean.wishlist },
                                        CardAction("Nouveau shot", Icons.Filled.Add) { onNewBrew(bean.id) },
                                        CardAction("Modifier", Icons.Outlined.Edit) { onEditBean(bean.id) },
                                        CardAction(if (bean.archived) "Désarchiver" else "Archiver", Icons.Outlined.Inventory2) {
                                            scope.launch { db.beanDao().upsert(bean.copy(archived = !bean.archived)) }
                                        },
                                        CardAction("Supprimer", Icons.Outlined.Delete, danger = true) { beanToDelete = bean },
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val visible = remember(brews, q) { if (q.isEmpty()) brews else brews.filter { it.matches(q) } }
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (visible.isEmpty()) {
                    item { EmptyState(if (brews.isEmpty()) "Aucun shot pour l'instant. Appuie sur + pour commencer." else "Aucun résultat.") }
                }
                items(visible, key = { it.brew.id }, contentType = { "brew" }) { item ->
                    BrewCard(
                        item = item,
                        method = item.brew.methodId?.let(methodsById::get),
                        onClick = { onOpenBrew(item.brew.id) },
                        actions = listOf(
                            CardAction("Refaire ce shot", Icons.Outlined.Replay) { onCopyBrew(item.brew.id) },
                            CardAction("Supprimer", Icons.Outlined.Delete, danger = true) { brewToDelete = item.brew },
                        ),
                    )
                }
            }
        }
    }

    beanToDelete?.let { bean ->
        ConfirmDeleteDialog(
            what = "« ${bean.name} »",
            onConfirm = { beanToDelete = null; scope.launch { db.beanDao().delete(bean) } },
            onDismiss = { beanToDelete = null },
        )
    }
    brewToDelete?.let { brew ->
        ConfirmDeleteDialog(
            what = "ce shot",
            onConfirm = { brewToDelete = null; scope.launch { db.brewDao().delete(brew) } },
            onDismiss = { brewToDelete = null },
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text("Rechercher grains et shots", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    }
                    innerTextField()
                }
            },
        )
    }
}

/** Bean card for the horizontal roaster rows, styled like a product sheet. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BeanCard(bean: Bean, usedG: Double, avgRating: Double?, onClick: () -> Unit, actions: List<CardAction>) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .width(272.dp)
                .clip(CardShape)
                .background(Brand.Card)
                .combinedClickable(onClick = onClick, onLongClickLabel = "Actions", onLongClick = { menu = true })
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        bean.name + if (bean.archived) " (archivé)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LabeledValue("Pays d'origine", bean.origin())
                }
                bean.photos.firstOrNull()?.let { PhotoThumb(it, 52.dp, Modifier.padding(start = 8.dp)) }
            }
            LabeledValue("Variétés", bean.varietal)
            LabeledValue("Process", bean.process + if (bean.decaf) " · décaféiné" else "")
            LabeledValue("Profil aromatique", bean.flavorNotes)
            Row {
                LabeledValue("Torréfaction", bean.roastLevel?.label, Modifier.weight(1f))
                LabeledValue("Prix", bean.pricePerGram(), Modifier.weight(1f))
            }
            Row {
                LabeledValue("Torréfié", bean.roastDate?.let { "il y a ${it.daysAgo()} j" }, Modifier.weight(1f))
                LabeledValue(
                    "Restant",
                    bean.weightG?.let { "${(it - usedG).coerceAtLeast(0.0).fmt(0)} g" },
                    Modifier.weight(1f),
                )
            }
            bean.targetLabel()?.let { LabeledValue("Recette cible", it) }
            LabeledValue("Note moyenne", avgRating?.let { "${it.fmt()}/10" })
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Brand.Card) {
            actions.forEach { action -> ActionItem(action) { menu = false } }
        }
    }
}
