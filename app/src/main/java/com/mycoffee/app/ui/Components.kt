@file:OptIn(ExperimentalMaterial3Api::class)

package com.mycoffee.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mycoffee.app.MyCoffeeApplication
import com.mycoffee.app.data.AppDatabase
import com.mycoffee.app.data.format
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

private const val DAY_MS = 86_400_000L
val CardShape = RoundedCornerShape(16.dp)
private val TileShape = RoundedCornerShape(14.dp)

@Composable
fun appDb(): AppDatabase = (LocalContext.current.applicationContext as MyCoffeeApplication).db

/** Collects a flow created once per [keys] (re-creating it on each recomposition would loop). */
@Composable
fun <T> rememberFlowState(initial: T, vararg keys: Any?, producer: () -> Flow<T>): State<T> {
    val flow = remember(*keys) { producer() }
    return flow.collectAsStateWithLifecycle(initial)
}

private const val KEY_DRAFT = "draft"
private const val KEY_BASELINE = "baseline"

private val draftJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun <D> encodeDraft(serializer: KSerializer<D>, value: D): String =
    draftJson.encodeToString(serializer, value)

internal fun <D> decodeDraft(serializer: KSerializer<D>, raw: String?): D? =
    raw?.let { runCatching { draftJson.decodeFromString(serializer, it) }.getOrNull() }

/**
 * Holds an editable draft, loaded once, persisted on save.
 * Keeps the edited draft and its baseline in [savedStateHandle] so edits and
 * the unsaved-changes check survive Android killing the process.
 */
class EditViewModel<D : Any>(
    initial: D,
    private val savedStateHandle: SavedStateHandle,
    private val serializer: KSerializer<D>,
    load: suspend () -> D?,
    private val persist: suspend (D) -> Unit,
) : ViewModel() {
    private var baseline by mutableStateOf(initial)
    var draft by mutableStateOf(initial)
        private set
    private var touched = false

    val isDirty: Boolean get() = draft != baseline

    init {
        val savedDraft = decodeDraft(serializer, savedStateHandle.get<String>(KEY_DRAFT))
        val savedBaseline = decodeDraft(serializer, savedStateHandle.get<String>(KEY_BASELINE))
        if (savedDraft != null) {
            baseline = savedBaseline ?: savedDraft
            draft = savedDraft
            touched = true
        } else {
            viewModelScope.launch {
                val loaded = load()
                if (!touched) {
                    val base = loaded ?: initial
                    baseline = base
                    draft = base
                }
            }
        }
    }

    fun update(change: (D) -> D) {
        val next = change(draft)
        if (!touched) {
            touched = true
            savedStateHandle[KEY_BASELINE] = encodeDraft(serializer, baseline)
        }
        if (next != draft) {
            draft = next
            savedStateHandle[KEY_DRAFT] = encodeDraft(serializer, next)
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            persist(draft)
            savedStateHandle.remove<String>(KEY_DRAFT)
            savedStateHandle.remove<String>(KEY_BASELINE)
            onDone()
        }
    }
}

// ---------- Header ----------

/** Terracotta header: large left title on top-level screens, centered title with back arrow elsewhere. */
@Composable
fun BrandHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
    bottom: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brand.Header)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(bottom = 10.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (large) 68.dp else 56.dp),
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour")
                    }
                }
                when {
                    titleContent != null -> Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp, end = 56.dp),
                    ) { titleContent() }
                    large -> Text(
                        title,
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 20.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    else -> Text(
                        title,
                        Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 104.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
            bottom()
        }
    }
}

/** Pill-shaped segmented tabs used inside [BrandHeader]. */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .selectableGroup(),
    ) {
        options.forEachIndexed { i, label ->
            val isSelected = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Brand.Pill else Color.Transparent)
                    .selectable(isSelected, role = Role.Tab) { onSelect(i) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Brand.Terracotta else Brand.TabUnselected,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun BrandFab(onClick: () -> Unit, description: String) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = Brand.Terracotta,
        contentColor = Brand.OnTerracotta,
    ) { Icon(Icons.Filled.Add, description) }
}

@Composable
fun BrandScaffold(
    header: @Composable () -> Unit,
    fab: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = header,
        floatingActionButton = fab,
        containerColor = Brand.Background,
        // Includes the keyboard: edge-to-edge windows are not resized for it.
        contentWindowInsets = WindowInsets.safeDrawing,
        content = content,
    )
}

@Composable
fun FormScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    BrandScaffold(header = { BrandHeader(title, onBack = onBack, actions = actions) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

// ---------- Cards & read-only values ----------

@Composable
fun WhiteCard(
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val m = modifier
        .clip(CardShape)
        .background(Brand.Card)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(16.dp)
    Column(m, verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier
            .padding(top = 10.dp, start = 2.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = Brand.Text,
    )
}

@Composable
fun LabeledValue(label: String, value: String?, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
        Text(value?.takeIf { it.isNotBlank() } ?: "–", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp), color = Brand.Text)
    }
}

/** Read-only tile: small grey label + value, or a grey placeholder when empty. */
@Composable
fun ValueTile(label: String, value: String?, modifier: Modifier = Modifier) {
    Tile(modifier) {
        if (value.isNullOrBlank()) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
        } else {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = Brand.Text)
        }
    }
}

@Composable
fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun Tile(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(TileShape)
            .background(Brand.Card)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

// ---------- Inputs ----------

@Composable
fun TileField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Brand.Text),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        cursorBrush = SolidColor(Brand.Terracotta),
        // The whole tile is the field: tapping the label focuses it and TalkBack reads the label with the value.
        decorationBox = { innerTextField ->
            Tile(Modifier.fillMaxWidth()) {
                if (value.isNotEmpty()) Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), propagateMinConstraints = true) {
                        if (value.isEmpty()) Text(label, style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
                        innerTextField()
                    }
                    if (suffix != null && value.isNotEmpty()) {
                        Text(suffix, style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
                    }
                }
            }
        },
    )
}

@Composable
fun NumberTile(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    suffix: String? = null,
) = TileField(label, value, onValueChange, modifier, suffix, KeyboardType.Decimal)

@Composable
fun <T> TilePicker(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    allowNone: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        ValueTileClickable(label, selected?.let(optionLabel), Modifier.fillMaxWidth()) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Brand.Card) {
            if (allowNone) {
                DropdownMenuItem(text = { Text("—") }, onClick = { onSelect(null); expanded = false })
            }
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                )
            }
            if (options.isEmpty() && !allowNone) {
                DropdownMenuItem(text = { Text("Aucun élément", color = Brand.Label) }, onClick = { expanded = false })
            }
        }
    }
}

@Composable
private fun ValueTileClickable(label: String, value: String?, modifier: Modifier, onClick: () -> Unit) {
    Tile(modifier, onClick = onClick) {
        if (value.isNullOrBlank()) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
        } else {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = Brand.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Date picker tile. A [required] date cannot be cleared; days after [max] cannot be picked. */
@Composable
fun DateTile(
    label: String,
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    required: Boolean = false,
    max: LocalDate = LocalDate.MAX,
) {
    var open by remember { mutableStateOf(false) }
    ValueTileClickable(label, date?.format(), modifier) { open = true }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.let { it.toEpochDay() * DAY_MS },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS <= max.toEpochDay()
                override fun isSelectableYear(year: Int) = year <= max.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(LocalDate.ofEpochDay(it / DAY_MS)) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = {
                if (required) {
                    TextButton(onClick = { open = false }) { Text("Annuler") }
                } else {
                    TextButton(onClick = { onChange(null); open = false }) { Text("Effacer") }
                }
            },
        ) { DatePicker(state) }
    }
}

@Composable
fun TimeTile(label: String, time: LocalTime, onChange: (LocalTime) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    var open by remember { mutableStateOf(false) }
    ValueTileClickable(label, time.format(), modifier) { open = true }
    if (open) {
        val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = Brand.Card,
            text = {
                TimePicker(
                    state,
                    // The default dial has the dialog's own color and would not show.
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Brand.Background,
                        timeSelectorUnselectedContainerColor = Brand.Background,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onChange(LocalTime.of(state.hour, state.minute)); open = false }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Annuler") } },
        )
    }
}

@Composable
fun SwitchTile(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .background(Brand.Card)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = Brand.Terracotta),
        )
    }
}

@Composable
fun BrandButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(52.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = Brand.Terracotta),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

// ---------- Rating & tasting ----------

/** "8/10 ★" — empty star when unrated. */
@Composable
fun RatingBadge(rating: Int, size: Dp = 18.dp, big: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (rating > 0) "$rating/10" else "–/10",
            style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
            color = Brand.Text,
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            if (rating > 0) Icons.Filled.Star else Icons.Outlined.StarBorder,
            null,
            Modifier.size(size),
            tint = Brand.Text,
        )
    }
}

@Composable
fun LabeledSlider(label: String, value: Int, max: Int, onChange: (Int) -> Unit) {
    Column {
        Row {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("$value / $max", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = "$value sur $max"
            },
            valueRange = 0f..max.toFloat(),
            steps = max - 1,
            colors = SliderDefaults.colors(
                thumbColor = Brand.Terracotta,
                activeTrackColor = Brand.Terracotta,
                inactiveTrackColor = Brand.Background,
                activeTickColor = Brand.OnTerracotta.copy(alpha = 0.6f),
                inactiveTickColor = Brand.Label.copy(alpha = 0.5f),
            ),
        )
    }
}

// ---------- Misc ----------

@Composable
fun EmptyState(text: String) {
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        color = Brand.Label,
    )
}

@Composable
fun ConfirmDeleteDialog(what: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Brand.Card,
        title = { Text("Supprimer $what ?") },
        text = { Text("Cette action est définitive.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Supprimer", color = Brand.Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

/**
 * Intercepts back navigation while [dirty] is true and asks before discarding changes.
 * Returns the action to pass to the header back button.
 */
@Composable
fun rememberDiscardGuard(dirty: Boolean, onLeave: () -> Unit, backEnabled: Boolean = true): () -> Unit {
    var confirm by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = dirty && backEnabled) { confirm = true }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = Brand.Card,
            title = { Text("Quitter sans enregistrer ?") },
            text = { Text("Tes modifications seront perdues.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; onLeave() }) {
                    Text("Quitter", color = Brand.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Rester") } },
        )
    }
    return { if (dirty) confirm = true else onLeave() }
}
