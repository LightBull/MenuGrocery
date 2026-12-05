package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DayOfWeekInfo
import com.example.data.model.FoodCategory
import com.example.data.model.MealType
import com.example.data.model.NutritionalSummary
import com.example.data.model.QuantityUnit
import com.example.ui.theme.CartaDaZucchero
import com.example.ui.theme.CartaDaZuccheroContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SagePrimaryContainer
import com.example.ui.theme.TerracottaAccent

@Composable
fun DaySelectorRow(
    selectedDay: Int,
    onDaySelected: (Int) -> Unit,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedDay) {
        val targetIndex = (selectedDay - 1).coerceIn(0, DayOfWeekInfo.ALL_DAYS.size - 1)
        listState.animateScrollToItem(targetIndex)
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(DayOfWeekInfo.ALL_DAYS) { dayInfo ->
            val isSelected = dayInfo.dayIndex == selectedDay

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onDaySelected(dayInfo.dayIndex) }
                    .testTag("day_chip_${dayInfo.shortName}"),
                color = if (isSelected) SagePrimary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                tonalElevation = if (isSelected) 4.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayInfo.getLocalizedShortName(lang),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dayInfo.getLocalizedFullName(lang).take(3),
                        fontSize = 11.sp,
                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
fun StickyDaySelectorBar(
    selectedDay: Int,
    onDaySelected: (Int) -> Unit,
    isPinned: Boolean = false,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onHeightMeasured: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onHeightMeasured != null) {
                    Modifier.onSizeChanged { size -> onHeightMeasured(size.height) }
                } else Modifier
            )
            .testTag("sticky_day_selector_bar"),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = if (isPinned) 2.dp else 0.dp,
        shadowElevation = if (isPinned) 4.dp else 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DaySelectorRow(
                selectedDay = selectedDay,
                onDaySelected = onDaySelected,
                lang = lang
            )
            if (isPinned) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
fun DailyNutritionalCard(
    summary: NutritionalSummary,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = if (lang == com.example.data.model.AppLanguage.IT) "Calorie" else "Calories",
                        tint = TerracottaAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${summary.calories.toInt()} kcal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = if (lang == com.example.data.model.AppLanguage.IT) "Totale stimato del giorno" else "Estimated daily total",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroPill(label = "Prot", value = "${summary.protein.toInt()}g", color = SagePrimary)
                MacroPill(label = if (lang == com.example.data.model.AppLanguage.IT) "Carb" else "Carbs", value = "${summary.carbs.toInt()}g", color = CartaDaZucchero)
                MacroPill(label = if (lang == com.example.data.model.AppLanguage.IT) "Gras" else "Fat", value = "${summary.fat.toInt()}g", color = TerracottaAccent)
            }
        }
    }
}

@Composable
fun MacroPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 4.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun PlanWeeklyMacrosStrip(
    summary: NutritionalSummary,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = com.example.ui.i18n.AppStrings.weeklyTotalLabel(lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = TerracottaAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${summary.calories.toInt()} kcal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MacroPill(
                    label = com.example.ui.i18n.AppStrings.proteinAbbrev(lang),
                    value = "${summary.protein.toInt()}g",
                    color = SagePrimary
                )
                MacroPill(
                    label = com.example.ui.i18n.AppStrings.carbsAbbrev(lang),
                    value = "${summary.carbs.toInt()}g",
                    color = CartaDaZucchero
                )
                MacroPill(
                    label = com.example.ui.i18n.AppStrings.fatAbbrev(lang),
                    value = "${summary.fat.toInt()}g",
                    color = TerracottaAccent
                )
            }
        }
    }
}

/**
 * Badge visivo per alimenti con promemoria di scongelamento attivo.
 * Di default nelle liste pasti mostra solo l'icona compatta (showText = false).
 */
@Composable
fun DefrostBadge(
    modifier: Modifier = Modifier,
    showText: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        color = CartaDaZuccheroContainer,
        contentColor = CartaDaZucchero
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (showText) 8.dp else 5.dp,
                vertical = if (showText) 4.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AcUnit,
                contentDescription = "Da scongelare alle 20:00",
                modifier = Modifier.size(13.dp),
                tint = CartaDaZucchero
            )
            if (showText) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Da scongelare (20:00)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Indicatore cromatico di provenienza dell'alimento:
 * Giallo (#FFD54F) = Locale (inserito in precedenza nei pasti)
 * Rosso (#E57373) = Database FoodDb (principal_food_tables o food_back_archive)
 */
@Composable
fun FoodSourceDot(
    source: String?,
    modifier: Modifier = Modifier
) {
    val isLocal = source == "Local"
    val dotColor = if (isLocal) Color(0xFFFFD54F) else Color(0xFFE57373)
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(dotColor)
    )
}

/**
 * Selettore a tendina Material 3 per la Categoria Alimento (assegnata a corsia spesa)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySelectorDropdown(
    selectedCategory: FoodCategory,
    onCategorySelected: (FoodCategory) -> Unit,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = "${selectedCategory.iconEmoji} ${selectedCategory.getLocalizedName(lang)}",
            onValueChange = {},
            readOnly = true,
            label = { Text(if (lang == com.example.data.model.AppLanguage.IT) "Categoria (Corsia Supermercato)" else "Category (Supermarket Aisle)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
                .testTag("dropdown_category_selector"),
            shape = RoundedCornerShape(12.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            FoodCategory.entries.forEach { category ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(category.iconEmoji, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(category.getLocalizedName(lang), fontSize = 13.sp, fontWeight = if (category == selectedCategory) FontWeight.Bold else FontWeight.Normal)
                        }
                    },
                    onClick = {
                        onCategorySelected(category)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Dialog Material 3 per la duplicazione flessibile di un alimento su più giorni e pasti.
 */
@Composable
fun CopyFoodItemDialog(
    foodName: String,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onDismiss: () -> Unit,
    onConfirmCopy: (targetDays: List<Int>, targetMealTypes: List<MealType>) -> Unit
) {
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    var selectedMealTypes by remember { mutableStateOf(setOf<MealType>()) }

    val allDays = DayOfWeekInfo.ALL_DAYS.map { it.dayIndex }
    val allSelectedDays = selectedDays.size == allDays.size
    val allMealTypes = MealType.entries
    val allSelectedMeals = selectedMealTypes.size == allMealTypes.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = SagePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = com.example.ui.i18n.AppStrings.modalCopyFoodTitle(lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = com.example.ui.i18n.AppStrings.translateFoodName(foodName, lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sezione Giorni
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.ui.i18n.AppStrings.selectTargetDaysLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                selectedDays = if (allSelectedDays) emptySet() else allDays.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (allSelectedDays) {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Deseleziona tutti" else "Deselect all"
                                } else {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Tutti i giorni" else "All days"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Griglia/Row di chip per i 7 giorni
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DayOfWeekInfo.ALL_DAYS.forEach { dayInfo ->
                            val isSelected = selectedDays.contains(dayInfo.dayIndex)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedDays = if (isSelected) {
                                        selectedDays - dayInfo.dayIndex
                                    } else {
                                        selectedDays + dayInfo.dayIndex
                                    }
                                },
                                label = { Text(dayInfo.getLocalizedShortName(lang), fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Sezione Pasti
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.ui.i18n.AppStrings.selectTargetMealsLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                selectedMealTypes = if (allSelectedMeals) emptySet() else allMealTypes.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (allSelectedMeals) {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Deseleziona tutti" else "Deselect all"
                                } else {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Tutti i pasti" else "All meals"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MealType.entries.forEach { mealType ->
                            val isSelected = selectedMealTypes.contains(mealType)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedMealTypes = if (isSelected) {
                                            selectedMealTypes - mealType
                                        } else {
                                            selectedMealTypes + mealType
                                        }
                                    },
                                color = if (isSelected) SagePrimaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedMealTypes = if (checked) selectedMealTypes + mealType else selectedMealTypes - mealType
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = mealType.getLocalizedName(lang),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                val totalCopies = selectedDays.size * selectedMealTypes.size
                if (totalCopies > 0) {
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT)
                            "Verrà copiato su $totalCopies pasti complessivi."
                        else
                            "Will be copied to $totalCopies total meals.",
                        fontSize = 11.sp,
                        color = SagePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmCopy(selectedDays.toList().sorted(), selectedMealTypes.toList())
                },
                enabled = selectedDays.isNotEmpty() && selectedMealTypes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
            ) {
                Text(com.example.ui.i18n.AppStrings.confirmCopyBtn(lang), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

/**
 * Dialog Material 3 per copiare l'intero giorno (tutti i pasti e alimenti) verso uno o più giorni selezionati.
 */
@Composable
fun CopyDayDialog(
    sourceDayIndex: Int,
    sourceDayName: String,
    totalItemsCount: Int,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onDismiss: () -> Unit,
    onConfirmCopy: (targetDays: List<Int>) -> Unit
) {
    val availableDays = DayOfWeekInfo.ALL_DAYS.filter { it.dayIndex != sourceDayIndex }
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    val allSelectedDays = selectedDays.size == availableDays.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = SagePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT) "Copia Intero Giorno" else "Copy Entire Day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT)
                            "Da $sourceDayName ($totalItemsCount alimenti configurati)"
                        else
                            "From $sourceDayName ($totalItemsCount foods configured)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.example.ui.i18n.AppStrings.selectTargetDaysLabel(lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            selectedDays = if (allSelectedDays) emptySet() else availableDays.map { it.dayIndex }.toSet()
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (allSelectedDays) {
                                if (lang == com.example.data.model.AppLanguage.IT) "Deseleziona tutti" else "Deselect all"
                            } else {
                                if (lang == com.example.data.model.AppLanguage.IT) "Tutti gli altri giorni" else "All other days"
                            },
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = if (lang == com.example.data.model.AppLanguage.IT)
                        "Tutti i pasti di $sourceDayName verranno copiati nei giorni selezionati aggiungendosi agli alimenti già configurati."
                    else
                        "All meals from $sourceDayName will be copied to selected days, added to existing configured foods.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableDays.forEach { dayInfo ->
                        val isSelected = selectedDays.contains(dayInfo.dayIndex)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        selectedDays - dayInfo.dayIndex
                                    } else {
                                        selectedDays + dayInfo.dayIndex
                                    }
                                },
                            color = if (isSelected) SagePrimaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedDays = if (checked) selectedDays + dayInfo.dayIndex else selectedDays - dayInfo.dayIndex
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = dayInfo.getLocalizedFullName(lang),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                if (selectedDays.isNotEmpty()) {
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT)
                            "Verranno copiati $totalItemsCount alimenti su ${selectedDays.size} giorno/i."
                        else
                            "$totalItemsCount foods will be copied to ${selectedDays.size} day(s).",
                        fontSize = 11.sp,
                        color = SagePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmCopy(selectedDays.toList().sorted())
                },
                enabled = selectedDays.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
            ) {
                Text(if (lang == com.example.data.model.AppLanguage.IT) "Copia Giorno" else "Copy Day", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

/**
 * Dialog Material 3 per copiare l'intero pasto verso uno o più giorni e tipi di pasto selezionati.
 */
@Composable
fun CopyMealDialog(
    mealName: String,
    dayName: String,
    totalItemsCount: Int,
    initialMealType: MealType,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onDismiss: () -> Unit,
    onConfirmCopy: (targetDays: List<Int>, targetMealTypes: List<MealType>) -> Unit
) {
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    var selectedMealTypes by remember { mutableStateOf(setOf(initialMealType)) }

    val allDays = DayOfWeekInfo.ALL_DAYS.map { it.dayIndex }
    val allSelectedDays = selectedDays.size == allDays.size
    val allMealTypes = MealType.entries
    val allSelectedMeals = selectedMealTypes.size == allMealTypes.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = SagePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT) "Copia Intero Pasto" else "Copy Entire Meal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT)
                            "$mealName di $dayName ($totalItemsCount alimenti)"
                        else
                            "$mealName of $dayName ($totalItemsCount foods)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sezione Giorni di destinazione
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.ui.i18n.AppStrings.selectTargetDaysLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                selectedDays = if (allSelectedDays) emptySet() else allDays.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (allSelectedDays) {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Deseleziona tutti" else "Deselect all"
                                } else {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Tutti i giorni" else "All days"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Griglia/Row di chip per i 7 giorni
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DayOfWeekInfo.ALL_DAYS.forEach { dayInfo ->
                            val isSelected = selectedDays.contains(dayInfo.dayIndex)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedDays = if (isSelected) {
                                        selectedDays - dayInfo.dayIndex
                                    } else {
                                        selectedDays + dayInfo.dayIndex
                                    }
                                },
                                label = { Text(dayInfo.getLocalizedShortName(lang), fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Sezione Pasti di destinazione
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = com.example.ui.i18n.AppStrings.selectTargetMealsLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                selectedMealTypes = if (allSelectedMeals) emptySet() else allMealTypes.toSet()
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (allSelectedMeals) {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Deseleziona tutti" else "Deselect all"
                                } else {
                                    if (lang == com.example.data.model.AppLanguage.IT) "Tutti i pasti" else "All meals"
                                },
                                fontSize = 11.sp
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MealType.entries.forEach { mealType ->
                            val isSelected = selectedMealTypes.contains(mealType)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedMealTypes = if (isSelected) {
                                            selectedMealTypes - mealType
                                        } else {
                                            selectedMealTypes + mealType
                                        }
                                    },
                                color = if (isSelected) SagePrimaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedMealTypes = if (checked) selectedMealTypes + mealType else selectedMealTypes - mealType
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = mealType.getLocalizedName(lang),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                val totalTargetMeals = selectedDays.size * selectedMealTypes.size
                if (totalTargetMeals > 0) {
                    Text(
                        text = if (lang == com.example.data.model.AppLanguage.IT)
                            "I $totalItemsCount alimenti verranno copiati su $totalTargetMeals pasti selezionati."
                        else
                            "$totalItemsCount foods will be copied to $totalTargetMeals selected meals.",
                        fontSize = 11.sp,
                        color = SagePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmCopy(selectedDays.toList().sorted(), selectedMealTypes.toList())
                },
                enabled = selectedDays.isNotEmpty() && selectedMealTypes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
            ) {
                Text(if (lang == com.example.data.model.AppLanguage.IT) "Copia Pasto" else "Copy Meal", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

/**
 * Toggle Switch stile M3 per alternare tra Grammi (sinistra: g) e Pezzi (destra: pz / pcs),
 * mostrando entrambe le sigle all'interno dello switch: la scelta attiva nel cursore bianco
 * e l'alternativa nella metà scoperta della traccia verde salvia.
 */
@Composable
fun QuantityUnitToggleSwitch(
    selectedUnit: QuantityUnit,
    onUnitSelected: (QuantityUnit) -> Unit,
    lang: AppLanguage = AppLanguage.IT,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isPieces = selectedUnit == QuantityUnit.PIECES
    val gramsLabel = QuantityUnit.GRAMS.getLocalizedShortName(lang)
    val piecesLabel = QuantityUnit.PIECES.getLocalizedShortName(lang)
    val activeLabel = if (isPieces) piecesLabel else gramsLabel
    val accessibilityText = "${selectedUnit.getLocalizedName(lang)} ($activeLabel)"

    val trackWidth = if (compact) 56.dp else 66.dp
    val trackHeight = if (compact) 28.dp else 34.dp
    val innerPadding = if (compact) 2.dp else 3.dp
    val thumbWidth = (trackWidth - innerPadding * 2) / 2
    val thumbHeight = trackHeight - innerPadding * 2
    val minTouchHeight = if (compact) 36.dp else 48.dp

    val thumbOffsetX by animateDpAsState(
        targetValue = if (isPieces) thumbWidth else 0.dp,
        animationSpec = spring(stiffness = 500f),
        label = "unit_switch_thumb_offset"
    )

    Box(
        modifier = modifier
            .heightIn(min = minTouchHeight)
            .clip(CircleShape)
            .toggleable(
                value = isPieces,
                role = Role.Switch,
                onValueChange = { checked ->
                    onUnitSelected(if (checked) QuantityUnit.PIECES else QuantityUnit.GRAMS)
                }
            )
            .semantics {
                contentDescription = accessibilityText
                stateDescription = activeLabel
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(width = trackWidth, height = trackHeight),
            shape = CircleShape,
            color = SagePrimaryContainer,
            border = BorderStroke(1.dp, SagePrimary)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = gramsLabel,
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.88f),
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = piecesLabel,
                            fontSize = if (compact) {
                                if (piecesLabel.length >= 3) 8.5.sp else 9.5.sp
                            } else {
                                if (piecesLabel.length >= 3) 10.sp else 11.sp
                            },
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.88f),
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffsetX.roundToPx(), 0) }
                        .size(width = thumbWidth, height = thumbHeight),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeLabel,
                            fontSize = if (compact) {
                                if (activeLabel.length >= 3) 8.5.sp else 9.5.sp
                            } else {
                                if (activeLabel.length >= 3) 10.sp else 11.sp
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = SagePrimaryContainer,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CopyMealPlanDialog(
    sourceTitle: String,
    lang: AppLanguage = AppLanguage.IT,
    onDismiss: () -> Unit,
    onConfirmCopy: (String) -> Unit
) {
    val defaultSuffix = if (lang == AppLanguage.IT) "(Copia)" else "(Copy)"
    var targetTitle by remember(sourceTitle) { mutableStateOf("$sourceTitle $defaultSuffix") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = SagePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = com.example.ui.i18n.AppStrings.copyPlanDialogTitle(lang),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = com.example.ui.i18n.AppStrings.copyPlanDialogMessage(sourceTitle, lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = targetTitle,
                    onValueChange = { targetTitle = it },
                    label = { Text(com.example.ui.i18n.AppStrings.copyPlanNameLabel(lang)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_copy_plan_name")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = targetTitle.trim()
                    if (trimmed.isNotBlank()) {
                        onConfirmCopy(trimmed)
                    }
                },
                enabled = targetTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                modifier = Modifier.testTag("btn_confirm_copy_plan")
            ) {
                Text(
                    text = if (lang == AppLanguage.IT) "Copia" else "Copy",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_copy_plan")
            ) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

