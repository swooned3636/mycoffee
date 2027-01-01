package com.mycoffee.app.ui.brews

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand
import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.abs

/** Form state: numbers are kept as typed text and parsed on save. */
@Serializable
data class BrewDraft(
    val dateTime: Long = System.currentTimeMillis(),
    val beanId: Long? = null,
    val methodId: Long? = null,
    val grinderId: Long? = null,
    val brewerId: Long? = null,
    val basketId: Long? = null,
    val waterId: Long? = null,
    val grindSetting: String = "",
    val dose: String = "",
    /** Kept only for older filter brews. */
    val water: String = "",
    val beverage: String = "",
    val temp: String = "",
    val pressure: String = "",
    val time: String = "",
    val preinfusion: String = "",
    val pressureProfile: String = "",
    val tds: String = "",
    val aroma: Int = 0,
    val sweetness: Int = 0,
    val acidity: Int = 0,
    val bitterness: Int = 0,
    val body: Int = 0,
    val crema: Int = 0,
    val rating: Int = 0,
    val notes: String = "",
    val photos: List<String> = emptyList(),
) {
    fun toBrew(id: Long) = Brew(
        id = id,
        dateTime = dateTime,
        beanId = beanId,
        methodId = methodId,
        grinderId = grinderId,
        brewerId = brewerId,
        basketId = basketId,
        waterId = waterId,
        grindSetting = grindSetting.trim(),
        doseG = dose.toDoubleLenient(),
        waterG = water.toDoubleLenient(),
        yieldG = beverage.toDoubleLenient(),
        tempC = temp.toDoubleLenient(),
        pressureBar = pressure.toDoubleLenient(),
        timeSec = time.parseTime(),
        preinfusionSec = preinfusion.parseTime(),
        pressureProfile = pressureProfile,
        tds = tds.toDoubleLenient(),
        aroma = aroma,
        sweetness = sweetness,
        acidity = acidity,
        bitterness = bitterness,
        body = body,
        crema = crema,
        rating = rating,
        notes = notes.trim(),
        photos = photos,
    )

    /** Keeps the setup and recipe, clears what is measured on the new shot (and filter-only water). */
    fun asNewAttempt() = copy(
        dateTime = System.currentTimeMillis(),
        water = "",
        time = "", tds = "", aroma = 0, sweetness = 0, acidity = 0, bitterness = 0, body = 0, crema = 0,
        rating = 0, notes = "", photos = emptyList(),
    )

    /** Preselects the default equipment of each slot; the grind setting only survives on the same grinder. */
    fun withDefaults(defaults: List<Equipment>): BrewDraft {
        val grinder = defaults.find { it.slot == EquipmentSlot.GRINDER }
        val basket = defaults.find { it.slot == EquipmentSlot.BASKET }
        val water = defaults.find { it.slot == EquipmentSlot.WATER }
        val machine = defaults.find { it.slot == EquipmentSlot.MACHINE }
        val withGrinder = copy(
            grinderId = grinder?.id ?: grinderId,
            grindSetting = if (grinder == null || grinder.id == grinderId) grindSetting else "",
            basketId = basket?.id ?: basketId,
            waterId = water?.id ?: waterId,
        )
        return if (machine != null) withGrinder.withBrewer(machine) else withGrinder
    }

    /** Selects [brewer] and fills in its default temperature / pressure, keeping current values otherwise. */
    fun withBrewer(brewer: Equipment?) = copy(
        brewerId = brewer?.id,
        temp = brewer?.defaultTempC?.fmt() ?: temp,
        pressure = brewer?.defaultPressureBar?.fmt() ?: pressure,
    )

    /** Selects [bean] and applies its target recipe (dose, yield, temperature) when it has one. */
    fun withBean(bean: Bean?) = copy(
        beanId = bean?.id,
        dose = bean?.targetDoseG?.fmt() ?: dose,
        beverage = bean?.targetYieldG?.fmt() ?: beverage,
        temp = bean?.targetTempC?.fmt() ?: temp,
    )

    companion object {
        fun from(b: Brew) = BrewDraft(
            dateTime = b.dateTime,
            beanId = b.beanId,
            methodId = b.methodId,
            grinderId = b.grinderId,
            brewerId = b.brewerId,
            basketId = b.basketId,
            waterId = b.waterId,
            grindSetting = b.grindSetting,
            dose = b.doseG.fmtOrEmpty(),
            water = b.waterG.fmtOrEmpty(),
            beverage = b.yieldG.fmtOrEmpty(),
            temp = b.tempC.fmtOrEmpty(),
            pressure = b.pressureBar.fmtOrEmpty(),
            time = b.timeSec?.toString() ?: "",
            preinfusion = b.preinfusionSec?.toString() ?: "",
            pressureProfile = b.pressureProfile,
            tds = b.tds.fmtOrEmpty(2),
            aroma = b.aroma,
            sweetness = b.sweetness,
            acidity = b.acidity,
            bitterness = b.bitterness,
            body = b.body,
            crema = b.crema,
            rating = b.rating,
            notes = b.notes,
            photos = b.photos,
        )
    }
}

@Composable
fun BrewEditScreen(id: Long?, copyFrom: Long?, beanId: Long?, onDone: () -> Unit) {
    val db = appDb()
    val vm = viewModel {
        EditViewModel(
            initial = BrewDraft(beanId = beanId),
            savedStateHandle = createSavedStateHandle(),
            serializer = BrewDraft.serializer(),
            load = {
                val dao = db.brewDao()
                val methods = db.methodDao().getAll()
                val espresso = methods.firstOrNull { it.name == "Espresso" }
                    ?: methods.firstOrNull { it.category == MethodCategory.ESPRESSO }
                when {
                    id != null -> dao.get(id)?.let(BrewDraft::from)
                    copyFrom != null -> dao.get(copyFrom)?.let { BrewDraft.from(it).asNewAttempt() }
                    else -> {
                        val base = dao.latest()?.let { BrewDraft.from(it).asNewAttempt() } ?: BrewDraft()
                        val withDefaults = base.copy(methodId = espresso?.id).withDefaults(db.equipmentDao().defaults())
                        val bean = (beanId ?: withDefaults.beanId)?.let { db.beanDao().get(it) }
                        if (bean != null) withDefaults.withBean(bean) else withDefaults
                    }
                }
            },
            persist = { draft -> db.brewDao().upsert(draft.toBrew(id ?: 0)) },
        )
    }
    val d = vm.draft

    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val equipment by rememberFlowState(emptyList()) { db.equipmentDao().observeAll() }
    val grinders = equipment.filter { it.slot == EquipmentSlot.GRINDER }
    val baskets = equipment.filter { it.slot == EquipmentSlot.BASKET }
    val waters = equipment.filter { it.slot == EquipmentSlot.WATER }
    val machines = equipment.filter { it.slot == EquipmentSlot.MACHINE }
    val bean = beans.find { it.id == d.beanId }
    val shots by rememberFlowState(emptyList()) { db.brewDao().observeAll() }

    var timerOpen by rememberSaveable { mutableStateOf(false) }
    val onBack = rememberDiscardGuard(dirty = vm.isDirty, onLeave = onDone, backEnabled = !timerOpen)

    Box {
        FormScaffold(
            title = if (id == null) "Nouveau shot" else "Modifier le shot",
            onBack = onBack,
            actions = { IconButton(onClick = { vm.save(onDone) }) { Icon(Icons.Filled.Check, "Enregistrer") } },
        ) {
            SectionTitle("Café")
            TilePicker(
                label = "Café",
                options = beans.filter { (!it.archived && !it.wishlist) || it.id == d.beanId },
                selected = bean,
                optionLabel = { if (it.roaster.isBlank()) it.name else "${it.name} — ${it.roaster}" },
                onSelect = { b -> vm.update { it.withBean(b) } },
            )

            SectionTitle("Matériel")
            TileRow {
                TilePicker(
                    label = "Moulin",
                    options = grinders,
                    selected = grinders.find { it.id == d.grinderId },
                    optionLabel = { it.displayName },
                    onSelect = { g -> vm.update { it.copy(grinderId = g?.id) } },
                    modifier = Modifier.weight(1.4f),
                )
                TileField("Réglage", d.grindSetting, { v -> vm.update { it.copy(grindSetting = v) } }, Modifier.weight(1f))
            }
            TileRow {
                TilePicker(
                    label = "Machine",
                    options = machines,
                    selected = machines.find { it.id == d.brewerId },
                    optionLabel = { it.displayName },
                    onSelect = { e -> vm.update { it.withBrewer(e) } },
                    modifier = Modifier.weight(1f),
                )
                TilePicker(
                    label = "Panier",
                    options = baskets,
                    selected = baskets.find { it.id == d.basketId },
                    optionLabel = { it.displayName },
                    onSelect = { b -> vm.update { it.copy(basketId = b?.id) } },
                    modifier = Modifier.weight(1f),
                )
            }

            if (waters.isNotEmpty()) {
                TilePicker(
                    label = "Eau",
                    options = waters,
                    selected = waters.find { it.id == d.waterId },
                    optionLabel = { it.displayName },
                    onSelect = { w -> vm.update { it.copy(waterId = w?.id) } },
                )
            }

            SectionTitle("Shot")
            TileRow {
                NumberTile("Dose (in)", d.dose, { v -> vm.update { it.copy(dose = v) } }, Modifier.weight(1f), "g")
                NumberTile("Rendement (out)", d.beverage, { v -> vm.update { it.copy(beverage = v) } }, Modifier.weight(1f), "g")
            }
            TileRow {
                NumberTile("Temps", d.time, { v -> vm.update { it.copy(time = v) } }, Modifier.weight(1f), "s")
                ChronoButton(Modifier.weight(1f)) { timerOpen = true }
            }
            val preview = d.toBrew(0)
            bean?.let { TargetComparison(it, preview) }
            if (id == null && preview.timeSec == null) {
                // Nothing measured yet: carry over what the last shot of this coffee taught.
                val last = shots.firstOrNull { bean != null && it.brew.beanId == bean.id }?.brew
                last?.dialInAdvice(bean)?.let { advice ->
                    val setting = last.grindSetting.ifBlank { null }?.let { " (réglage $it)" }.orEmpty()
                    AdviceCard("D'après ton dernier shot$setting", advice)
                }
            } else {
                preview.dialInAdvice(bean)?.let { AdviceCard("Prochain shot", it) }
            }
            TileRow {
                ValueTile("Ratio", preview.ratio()?.let { "1:${it.fmt(2)}" }, Modifier.weight(1f))
                NumberTile("Préinfusion", d.preinfusion, { v -> vm.update { it.copy(preinfusion = v) } }, Modifier.weight(1f), "s")
            }
            TileRow {
                NumberTile("Température", d.temp, { v -> vm.update { it.copy(temp = v) } }, Modifier.weight(1f), "°C")
                NumberTile("Pression", d.pressure, { v -> vm.update { it.copy(pressure = v) } }, Modifier.weight(1f), "bar")
            }
            TilePicker(
                label = "Profil de pression",
                options = PressureProfiles,
                selected = d.pressureProfile.ifBlank { null },
                optionLabel = { it },
                onSelect = { p -> vm.update { it.copy(pressureProfile = p.orEmpty()) } },
            )
            TileRow {
                NumberTile("TDS", d.tds, { v -> vm.update { it.copy(tds = v) } }, Modifier.weight(1f), "%")
                ValueTile("Extraction", preview.extractionYield()?.let { "${it.fmt()} %" }, Modifier.weight(1f))
            }

            SectionTitle("Dégustation")
            WhiteCard {
                RadarChart(
                    preview.tasting(),
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    labels = TastingLabels,
                )
                LabeledSlider("Arôme", d.aroma, 5) { v -> vm.update { it.copy(aroma = v) } }
                LabeledSlider("Douceur", d.sweetness, 5) { v -> vm.update { it.copy(sweetness = v) } }
                LabeledSlider("Acidité", d.acidity, 5) { v -> vm.update { it.copy(acidity = v) } }
                LabeledSlider("Amertume", d.bitterness, 5) { v -> vm.update { it.copy(bitterness = v) } }
                LabeledSlider("Corps", d.body, 5) { v -> vm.update { it.copy(body = v) } }
                LabeledSlider("Crema", d.crema, 5) { v -> vm.update { it.copy(crema = v) } }
            }

            SectionTitle("Note")
            WhiteCard {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { RatingBadge(d.rating, 24.dp, big = true) }
                LabeledSlider("Note globale", d.rating, 10) { v -> vm.update { it.copy(rating = v) } }
            }
            TileField("Notes", d.notes, { v -> vm.update { it.copy(notes = v) } }, singleLine = false)

            SectionTitle("Date")
            TileRow {
                val at = d.dateTime.toLocalDateTime()
                DateTile(
                    label = "Jour",
                    date = at.toLocalDate(),
                    onChange = { day -> day?.let { vm.update { it.copy(dateTime = it.dateTime.toLocalDateTime().with(day).toEpochMillis()) } } },
                    modifier = Modifier.weight(1f),
                    required = true,
                    max = LocalDate.now(),
                )
                TimeTile(
                    label = "Heure",
                    time = at.toLocalTime(),
                    onChange = { time -> vm.update { it.copy(dateTime = it.dateTime.toLocalDateTime().with(time).toEpochMillis()) } },
                    modifier = Modifier.weight(1f),
                )
            }

            SectionTitle("Photos")
            PhotoEditor(
                photos = d.photos,
                onAdd = { name -> vm.update { it.copy(photos = it.photos + name) } },
                onRemove = { name -> vm.update { it.copy(photos = it.photos - name) } },
            )

            BrandButton("Enregistrer", onClick = { vm.save(onDone) })
        }
        if (timerOpen) {
            ShotTimer(
                target = bean,
                onCancel = { timerOpen = false },
                onStop = { preinfusion, total ->
                    timerOpen = false
                    vm.update { it.copy(time = "$total", preinfusion = preinfusion?.toString() ?: it.preinfusion) }
                },
            )
        }
    }
}

private val OnTarget = Color(0xFF3FA66B)
private val OffTarget = Color(0xFFE08A2E)

@Composable
internal fun AdviceCard(title: String, advice: String) {
    WhiteCard {
        Column {
            Text(title, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            Text(advice, style = MaterialTheme.typography.titleSmall, color = Brand.Text)
        }
    }
}

/** Target recipe of the coffee next to the shot's values, green when on target, orange otherwise. */
@Composable
private fun TargetComparison(bean: Bean, shot: Brew) {
    val label = bean.targetLabel() ?: return
    WhiteCard {
        Text("Cible : $label", style = MaterialTheme.typography.bodyMedium, color = Brand.Label)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            bean.targetDoseG?.let { target ->
                Delta("Dose", shot.doseG, target, tolerance = DOSE_TOLERANCE_G, unit = "g", Modifier.weight(1f))
            }
            bean.targetYieldG?.let { target ->
                Delta("Rendement", shot.yieldG, target, tolerance = YIELD_TOLERANCE_G, unit = "g", Modifier.weight(1f))
            }
            if (bean.targetTimeMinSec != null || bean.targetTimeMaxSec != null) {
                TimeDelta(shot.timeSec, bean.targetTimeMinSec, bean.targetTimeMaxSec, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Delta(label: String, value: Double?, target: Double, tolerance: Double, unit: String, modifier: Modifier) {
    val text = when {
        value == null -> "–"
        abs(value - target) <= tolerance -> "✓ ${value.fmt()} $unit"
        value > target -> "▲ +${(value - target).fmt()} $unit"
        else -> "▼ −${(target - value).fmt()} $unit"
    }
    DeltaChip(label, text, value != null && abs(value - target) <= tolerance, value == null, modifier)
}

@Composable
private fun TimeDelta(value: Int?, min: Int?, max: Int?, modifier: Modifier) {
    val text = when {
        value == null -> "–"
        min != null && value < min -> "▼ $value s"
        max != null && value > max -> "▲ $value s"
        else -> "✓ $value s"
    }
    val ok = value != null && (min == null || value >= min) && (max == null || value <= max)
    DeltaChip("Temps", text, ok, value == null, modifier)
}

@Composable
private fun DeltaChip(label: String, text: String, ok: Boolean, empty: Boolean, modifier: Modifier) {
    val color = when {
        empty -> Brand.Label
        ok -> OnTarget
        else -> OffTarget
    }
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
        Text(text, style = MaterialTheme.typography.labelLarge, color = Brand.Text, maxLines = 1)
    }
}

@Composable
private fun ChronoButton(modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brand.Card)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Timer, null, tint = Brand.Terracotta)
        Spacer(Modifier.width(6.dp))
        Text("Chrono", style = MaterialTheme.typography.labelLarge, color = Brand.Terracotta)
    }
}
