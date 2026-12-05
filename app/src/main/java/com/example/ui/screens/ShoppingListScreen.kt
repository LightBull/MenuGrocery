package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import com.example.data.model.GradualityPlanConfig
import com.example.data.model.GradualityGroupConfig
import com.example.data.model.GradualityItemComparison
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ShoppingListItemEntity
import com.example.data.model.DayOfWeekInfo
import com.example.data.model.FoodCategory
import com.example.data.model.QuantityUnit
import com.example.ui.theme.CartaDaZucchero
import com.example.ui.theme.CartaDaZuccheroContainer
import com.example.ui.theme.ImportedOrangeAccent
import com.example.ui.theme.ImportedOrangeContainer
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SagePrimaryContainer
import com.example.ui.theme.TerracottaAccent
import com.example.ui.viewmodel.MealPlanViewModel
import com.example.util.ExternalShoppingListParser
import com.example.util.ParseErrorCode
import com.example.util.ParsedShoppingImportItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    viewModel: MealPlanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val items by viewModel.shoppingList.collectAsState()
    val selectedDays by viewModel.selectedShoppingDays.collectAsState()
    val activePlan by viewModel.activePlan.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    var showAddExtraDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showDeleteImportedConfirm by remember { mutableStateOf(false) }
    var itemToAdjust by remember { mutableStateOf<ShoppingListItemEntity?>(null) }

    val purchasedCount = items.count { it.isPurchased }
    val totalCount = items.size
    val progress = if (totalCount > 0) purchasedCount.toFloat() / totalCount else 0f

    var showGradualityDialog by remember { mutableStateOf(false) }

    val gradualityComparisons by viewModel.gradualityComparisons.collectAsState()
    LaunchedEffect(activePlan?.id, activePlan?.gradualityConfigJson) {
        viewModel.loadGradualityComparisons()
    }

    val gradualityConfig = remember(activePlan?.gradualityConfigJson) {
        GradualityPlanConfig.fromJsonString(activePlan?.gradualityConfigJson)
    }
    val minDaysRemaining = remember(gradualityConfig) {
        gradualityConfig.minDaysRemaining()
    }
    val pendingIncrements = remember(gradualityConfig) {
        gradualityConfig.getPendingIncrements()
    }

    val unpurchasedItems = remember(items) { items.filter { !it.isPurchased } }
    val purchasedItems = remember(items) { items.filter { it.isPurchased } }
    val totalImportedSeparateCount = remember(items) { items.count { it.isImportedSeparate } }

    var searchQuery by remember { mutableStateOf("") }
    // Accordion: Tutte le categorie aperte per impostazione predefinita (set vuoto di categorie compresse)
    var collapsedCategories by remember { mutableStateOf(setOf<FoodCategory>()) }
    var isImportedSectionCollapsed by remember { mutableStateOf(false) }
    var isPurchasedSectionCollapsed by remember { mutableStateOf(false) }

    val filteredUnpurchasedItems = remember(unpurchasedItems, searchQuery, currentLanguage) {
        if (searchQuery.isBlank()) unpurchasedItems
        else {
            val q = searchQuery.trim().lowercase()
            unpurchasedItems.filter {
                it.name.lowercase().contains(q) ||
                com.example.ui.i18n.AppStrings.translateFoodName(it.name, currentLanguage).lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                (!it.isImportedSeparate && FoodCategory.categorize(it.name, it.isManualExtra, it.category).getLocalizedName(currentLanguage).lowercase().contains(q)) ||
                (it.isImportedSeparate && com.example.ui.i18n.AppStrings.importedSectionTitle(currentLanguage).lowercase().contains(q)) ||
                it.sourceDays.lowercase().contains(q)
            }
        }
    }

    val filteredPurchasedItems = remember(purchasedItems, searchQuery, currentLanguage) {
        if (searchQuery.isBlank()) purchasedItems
        else {
            val q = searchQuery.trim().lowercase()
            purchasedItems.filter {
                it.name.lowercase().contains(q) ||
                com.example.ui.i18n.AppStrings.translateFoodName(it.name, currentLanguage).lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                (!it.isImportedSeparate && FoodCategory.categorize(it.name, it.isManualExtra, it.category).getLocalizedName(currentLanguage).lowercase().contains(q)) ||
                (it.isImportedSeparate && com.example.ui.i18n.AppStrings.importedSectionTitle(currentLanguage).lowercase().contains(q)) ||
                it.sourceDays.lowercase().contains(q)
            }
        }
    }

    // Raggruppa gli alimenti da comprare (esclusa la lista separata importata) per corsie del supermercato
    val categorizedItems = remember(filteredUnpurchasedItems) {
        val map = mutableMapOf<FoodCategory, MutableList<ShoppingListItemEntity>>()
        for (item in filteredUnpurchasedItems) {
            if (!item.isImportedSeparate) {
                val cat = FoodCategory.categorize(item.name, item.isManualExtra, item.category)
                map.getOrPut(cat) { mutableListOf() }.add(item)
            }
        }
        map
    }

    val filteredUnpurchasedImportedItems = remember(filteredUnpurchasedItems) {
        filteredUnpurchasedItems.filter { it.isImportedSeparate }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Intestazione & Azioni Rapide (Genera, Condividi, Importa, Ripristina)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.ui.i18n.AppStrings.shoppingListTitle(currentLanguage),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = com.example.ui.i18n.AppStrings.purchasedCountLabel(purchasedCount, totalCount, currentLanguage),
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.8f),
                                    maxLines = 1
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val activeComparisons = gradualityComparisons.filter { !it.isCompleted }
                                val daysLeft = activeComparisons.minOfOrNull { it.daysRemaining() }
                                val hasDiscrepancy = activeComparisons.any { !it.isAligned }
                                if (activeComparisons.isNotEmpty() || (minDaysRemaining != null && pendingIncrements.isNotEmpty())) {
                                    Surface(
                                        onClick = { showGradualityDialog = true },
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White.copy(alpha = 0.22f),
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .testTag("btn_shopping_graduality")
                                            .padding(end = 2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                                contentDescription = if (currentLanguage == com.example.data.model.AppLanguage.IT) "Gradualità" else "Graduality",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (hasDiscrepancy || (daysLeft != null && daysLeft <= 0)) TerracottaAccent else SagePrimaryContainer,
                                                modifier = Modifier.padding(1.dp)
                                            ) {
                                                val badgeText = if (hasDiscrepancy) "!" else if (daysLeft != null && daysLeft <= 0) "Oggi" else "-${daysLeft ?: minDaysRemaining ?: 0}"
                                                Text(
                                                    text = badgeText,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hasDiscrepancy || (daysLeft != null && daysLeft <= 0)) Color.White else SagePrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.resetShoppingList() },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("btn_reset_shopping_list")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = com.example.ui.i18n.AppStrings.btnResetList(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showShareDialog = true },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("btn_share_shopping_list")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = com.example.ui.i18n.AppStrings.btnShareList(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showImportDialog = true },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("btn_import_shopping_list")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = com.example.ui.i18n.AppStrings.dialogImportTitle(currentLanguage),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (purchasedCount > 0) {
                                    IconButton(
                                        onClick = { viewModel.clearPurchasedShoppingItems() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("btn_clear_purchased")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = com.example.ui.i18n.AppStrings.btnClearChecked(currentLanguage),
                                            tint = TerracottaAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (totalCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = SagePrimary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }

            // Barra di Ricerca Lista della Spesa
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("input_search_shopping_list"),
                    placeholder = { Text(com.example.ui.i18n.AppStrings.shoppingListSearchPlaceholder(currentLanguage), fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = com.example.ui.i18n.AppStrings.searchFoodPlaceholder(currentLanguage), tint = SagePrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = com.example.ui.i18n.AppStrings.close(currentLanguage))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Selezione Range di Giorni per Generazione Automatica Aggregata
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.example.ui.i18n.AppStrings.generationRangeTitle(currentLanguage),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            val planTitle = com.example.ui.i18n.AppStrings.translatePlanTitle(
                                activePlan?.title ?: com.example.ui.i18n.AppStrings.noActivePlan(currentLanguage),
                                currentLanguage
                            )
                            Text(
                                text = "${com.example.ui.i18n.AppStrings.activePlanBadge(currentLanguage)}: $planTitle",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Chip rapidi: Tutta la settimana, Lun-Gio, Ven-Dom
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedDays.size == 7,
                                onClick = { viewModel.setQuickShoppingRange(listOf(1, 2, 3, 4, 5, 6, 7)) },
                                label = { Text(com.example.ui.i18n.AppStrings.daysFilterAll(currentLanguage), fontSize = 11.sp) },
                                modifier = Modifier.testTag("chip_range_full_week")
                            )
                            FilterChip(
                                selected = selectedDays == setOf(1, 2, 3, 4),
                                onClick = { viewModel.setQuickShoppingRange(listOf(1, 2, 3, 4)) },
                                label = { Text(com.example.ui.i18n.AppStrings.daysFilterStartWeek(currentLanguage), fontSize = 11.sp) },
                                modifier = Modifier.testTag("chip_range_mon_thu")
                            )
                            FilterChip(
                                selected = selectedDays == setOf(5, 6, 7),
                                onClick = { viewModel.setQuickShoppingRange(listOf(5, 6, 7)) },
                                label = { Text(com.example.ui.i18n.AppStrings.daysFilterWeekend(currentLanguage), fontSize = 11.sp) },
                                modifier = Modifier.testTag("chip_range_fri_sun")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Chip singoli per ciascun giorno
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DayOfWeekInfo.ALL_DAYS.forEach { dayInfo ->
                                val isSelected = selectedDays.contains(dayInfo.dayIndex)
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.toggleShoppingDay(dayInfo.dayIndex) }
                                        .padding(2.dp),
                                    color = if (isSelected) SagePrimary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ) {
                                    Text(
                                        text = dayInfo.getLocalizedShortName(currentLanguage),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.generateShoppingList() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_generate_shopping_list"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
                            ) {
                                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(com.example.ui.i18n.AppStrings.btnGenerateAggregate(currentLanguage), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            FilledTonalButton(
                                onClick = { viewModel.resetShoppingList() },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("btn_quick_reset_list"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.RestartAlt, contentDescription = com.example.ui.i18n.AppStrings.btnResetList(currentLanguage), modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(com.example.ui.i18n.AppStrings.btnResetList(currentLanguage), fontSize = 12.sp, color = Color.White)
                            }

                            FilledTonalButton(
                                onClick = { showAddExtraDialog = true },
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("btn_add_extra"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(com.example.ui.i18n.AppStrings.btnAddExtra(currentLanguage), fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Sezioni Categorie Corsie del Supermercato (con Accordion richiudibile)
            FoodCategory.entries.forEach { category ->
                val categoryItems = categorizedItems[category]
                if (!categoryItems.isNullOrEmpty()) {
                    val isCollapsed = collapsedCategories.contains(category)
                    item(key = "category_header_${category.name}") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    collapsedCategories = if (isCollapsed) {
                                        collapsedCategories - category
                                    } else {
                                        collapsedCategories + category
                                    }
                                }
                                .testTag("header_category_${category.name.lowercase()}"),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(category.iconEmoji, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = category.getLocalizedName(currentLanguage),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = com.example.ui.i18n.AppStrings.itemsToBuy(categoryItems.size, currentLanguage),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!isCollapsed) {
                        items(categoryItems, key = { it.id }) { item ->
                            ShoppingItemRow(
                                item = item,
                                lang = currentLanguage,
                                onToggle = { viewModel.toggleShoppingItem(item) },
                                onAdjustQuantity = { itemToAdjust = item },
                                onDelete = { viewModel.deleteShoppingItem(item.id) }
                            )
                        }
                    }
                }
            }

            // Sezione Accordion "Importazione" (sotto al gruppo Extra) per lista importata separatamente
            val showImportedAccordion = filteredUnpurchasedImportedItems.isNotEmpty() ||
                (totalImportedSeparateCount > 0 && searchQuery.isBlank())
            if (showImportedAccordion) {
                item(key = "imported_section_header") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { isImportedSectionCollapsed = !isImportedSectionCollapsed }
                            .testTag("header_imported_section"),
                        color = ImportedOrangeContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ImportedOrangeAccent.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("📥", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = com.example.ui.i18n.AppStrings.importedSectionTitle(currentLanguage),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = com.example.ui.i18n.AppStrings.itemsToBuy(filteredUnpurchasedImportedItems.size, currentLanguage),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { showDeleteImportedConfirm = true },
                                    modifier = Modifier.testTag("btn_delete_imported_list")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = com.example.ui.i18n.AppStrings.deleteImportedListTitle(currentLanguage),
                                        tint = ImportedOrangeAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (isImportedSectionCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                        }
                    }
                }

                if (!isImportedSectionCollapsed) {
                    items(filteredUnpurchasedImportedItems, key = { it.id }) { item ->
                        ShoppingItemRow(
                            item = item,
                            lang = currentLanguage,
                            onToggle = { viewModel.toggleShoppingItem(item) },
                            onAdjustQuantity = { itemToAdjust = item },
                            onDelete = { viewModel.deleteShoppingItem(item.id) }
                        )
                    }
                }
            }

            // Sezione dedicata agli articoli già presi / acquistati (richiudibile)
            if (filteredPurchasedItems.isNotEmpty()) {
                item(key = "purchased_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { isPurchasedSectionCollapsed = !isPurchasedSectionCollapsed }
                            .testTag("header_purchased_section"),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SagePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = com.example.ui.i18n.AppStrings.purchasedSectionTitle(filteredPurchasedItems.size, currentLanguage),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isPurchasedSectionCollapsed) com.example.ui.i18n.AppStrings.showLabel(currentLanguage) else com.example.ui.i18n.AppStrings.hideLabel(currentLanguage),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isPurchasedSectionCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (!isPurchasedSectionCollapsed) {
                    items(filteredPurchasedItems, key = { it.id }) { item ->
                        ShoppingItemRow(
                            item = item,
                            lang = currentLanguage,
                            onToggle = { viewModel.toggleShoppingItem(item) },
                            onAdjustQuantity = { itemToAdjust = item },
                            onDelete = { viewModel.deleteShoppingItem(item.id) }
                        )
                    }
                }
            }

            // Empty state per ricerca senza risultati
            if (searchQuery.isNotBlank() && filteredUnpurchasedItems.isEmpty() && filteredPurchasedItems.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = com.example.ui.i18n.AppStrings.noFoodFoundTitle(currentLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = com.example.ui.i18n.AppStrings.noFoodFoundSubtitle(searchQuery, currentLanguage),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = { searchQuery = "" }) {
                            Text(com.example.ui.i18n.AppStrings.showAllItems(currentLanguage))
                        }
                    }
                }
            }

            // Empty State se la lista è vuota
            if (items.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(54.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = com.example.ui.i18n.AppStrings.emptyShoppingListTitle(currentLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = com.example.ui.i18n.AppStrings.emptyShoppingListSubtitle(currentLanguage),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 32.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        // Dialog: Variazione Graduale Pesi Spesa
        if (showGradualityDialog && (gradualityComparisons.isNotEmpty() || pendingIncrements.isNotEmpty())) {
            GradualityShoppingDialog(
                lang = currentLanguage,
                comparisons = gradualityComparisons,
                pendingFallback = pendingIncrements,
                onApplySingle = { item ->
                    viewModel.applyGradualityIncrement(item.groupConfig.groupKey)
                },
                onApplySingleConfig = { config ->
                    viewModel.applyGradualityIncrement(config.groupKey)
                },
                onApplyAll = {
                    viewModel.applyAllPendingGradualityIncrements()
                    showGradualityDialog = false
                },
                onDismiss = { showGradualityDialog = false }
            )
        }

        // Dialog: Inserimento Extra Manuale
        if (showAddExtraDialog) {
            AddManualExtraDialog(
                lang = currentLanguage,
                onConfirm = { name, qty, unit ->
                    viewModel.addManualShoppingExtra(name, qty, unit)
                    showAddExtraDialog = false
                },
                onDismiss = { showAddExtraDialog = false }
            )
        }

        // Dialog: Condivisione Lista Spesa con testo categorizzato e opzione esclusione presi
        if (showShareDialog) {
            ShareShoppingListDialog(
                items = items,
                lang = currentLanguage,
                buildJsonText = { excludePurchased ->
                    viewModel.exportShoppingListAsJson(excludePurchased = excludePurchased)
                },
                onShareSystem = { textToShare ->
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, textToShare)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, com.example.ui.i18n.AppStrings.dialogShareListTitle(currentLanguage))
                    context.startActivity(shareIntent)
                },
                onCopy = { textToCopy ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Lista Spesa", textToCopy)
                    clipboard.setPrimaryClip(clip)
                },
                onDismiss = { showShareDialog = false }
            )
        }

        // Dialog: Importazione Lista Esterna (File Excel/CSV/TXT/JSON o Testo Note/Keep)
        if (showImportDialog) {
            ImportShoppingListDialog(
                lang = currentLanguage,
                onConfirmImport = { parsedItems, mergeWithExisting ->
                    viewModel.importExternalShoppingList(parsedItems, mergeWithExisting)
                    showImportDialog = false
                },
                onDismiss = { showImportDialog = false }
            )
        }

        // Dialog: Conferma eliminazione intera lista importata separatamente
        if (showDeleteImportedConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteImportedConfirm = false },
                title = {
                    Text(
                        text = com.example.ui.i18n.AppStrings.deleteImportedListTitle(currentLanguage),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(com.example.ui.i18n.AppStrings.deleteImportedListConfirmMsg(currentLanguage))
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.clearImportedShoppingList()
                            showDeleteImportedConfirm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("btn_confirm_delete_imported_list")
                    ) {
                        Text(com.example.ui.i18n.AppStrings.btnDelete(currentLanguage), color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteImportedConfirm = false }) {
                        Text(com.example.ui.i18n.AppStrings.cancel(currentLanguage))
                    }
                }
            )
        }

        // Dialog: Modifica Quantità Reale & Avanzi in Dispensa
        if (itemToAdjust != null) {
            val item = itemToAdjust!!
            AdjustQuantityDialog(
                item = item,
                lang = currentLanguage,
                onSave = { actualQty, pantryQty ->
                    viewModel.updateShoppingItemQuantities(item.id, actualQty, pantryQty)
                    itemToAdjust = null
                },
                onDismiss = { itemToAdjust = null }
            )
        }
    }
}

/**
 * Badge compatti per mostrare chiaramente i giorni in cui l'alimento viene consumato.
 * Per gli articoli Extra aggiunti manualmente non viene mostrato nulla (dato che non sono nel piano).
 * Per gli alimenti del piano vengono usate sigle a massimo due caratteri (L, Ma, Me, G, V, S, D).
 */
@Composable
fun ConsumedDaysBadges(
    sourceDays: String,
    isManualExtra: Boolean,
    modifier: Modifier = Modifier
) {
    // Per gli alimenti e articoli aggiunti manualmente Extra, non servono i giorni dato che non sono nel piano alimentare
    if (isManualExtra) return

    if (sourceDays.isBlank()) return

    val tokens = remember(sourceDays) {
        sourceDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tokens.forEach { dayToken ->
            val shortDay = when (dayToken.trim().lowercase()) {
                "lun", "lunedì", "lunedi", "1", "l", "mon" -> "L"
                "mar", "martedì", "martedi", "2", "ma", "tue" -> "Ma"
                "mer", "mercoledì", "mercoledi", "3", "me", "wed" -> "Me"
                "gio", "giovedì", "giovedi", "4", "g", "thu" -> "G"
                "ven", "venerdì", "venerdi", "5", "v", "fri" -> "V"
                "sab", "sabato", "6", "s", "sat" -> "S"
                "dom", "domenica", "7", "d", "sun" -> "D"
                else -> dayToken.take(2)
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = SagePrimary.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SagePrimary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = shortDay,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SagePrimary,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingItemRow(
    item: ShoppingListItemEntity,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onToggle: () -> Unit,
    onAdjustQuantity: () -> Unit,
    onDelete: () -> Unit
) {
    val hasPantryAdjustment = item.pantryQuantity > 0.0 || item.quantity != item.originalQuantity
    val hasImportedMerge = item.importedQuantity > 0.0
    val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format("%.1f", item.quantity)
    val origStr = if (item.originalQuantity % 1.0 == 0.0) item.originalQuantity.toInt().toString() else String.format("%.1f", item.originalQuantity)
    val pantryStr = if (item.pantryQuantity % 1.0 == 0.0) item.pantryQuantity.toInt().toString() else String.format("%.1f", item.pantryQuantity)
    val unitStr = item.unit.getLocalizedShortName(lang)
    val importedQtyStr = if (item.importedQuantity % 1.0 == 0.0) item.importedQuantity.toInt().toString() else String.format("%.1f", item.importedQuantity)
    val importedUnitStr = item.getImportedQuantityUnit().getLocalizedShortName(lang)

    val containerColor = when {
        item.isImportedMergedExtra && item.isPurchased -> ImportedOrangeContainer.copy(alpha = 0.25f)
        item.isImportedMergedExtra -> ImportedOrangeContainer.copy(alpha = 0.55f)
        item.isPurchased -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surface
    }
    val containerBorder = if (item.isImportedMergedExtra) {
        BorderStroke(1.dp, ImportedOrangeAccent.copy(alpha = if (item.isPurchased) 0.3f else 0.5f))
    } else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .then(if (item.isImportedMergedExtra) Modifier.testTag("row_imported_merged_${item.id.take(4)}") else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = containerBorder,
        tonalElevation = if (item.isPurchased || item.isImportedMergedExtra) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.isPurchased,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                        checkedColor = SagePrimary
                    ),
                    modifier = Modifier.testTag("checkbox_${item.id.take(4)}")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = com.example.ui.i18n.AppStrings.translateFoodName(item.name, lang),
                        fontWeight = if (item.isPurchased) FontWeight.Normal else FontWeight.SemiBold,
                        fontSize = 14.sp,
                        textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (item.isPurchased) Color.White.copy(alpha = 0.5f) else Color.White
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // 2ª RIGA: Chip Quantità originale + eventuale casella arancione importata + badge giorni di consumo
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAdjustQuantity() }
                                .testTag("btn_adjust_qty_${item.id.take(4)}"),
                            color = if (hasPantryAdjustment) CartaDaZuccheroContainer else SagePrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$qtyStr $unitStr",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = com.example.ui.i18n.AppStrings.dialogAdjustPantryTitle(lang),
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        // Casella di tonalità arancione con la quantità della lista importata (modalità Unire)
                        if (hasImportedMerge) {
                            Surface(
                                modifier = Modifier.testTag("badge_imported_qty_${item.id.take(4)}"),
                                shape = RoundedCornerShape(8.dp),
                                color = ImportedOrangeContainer,
                                border = BorderStroke(1.dp, ImportedOrangeAccent)
                            ) {
                                Text(
                                    text = "+ $importedQtyStr $importedUnitStr",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Badge dei giorni di consumo (L, Ma, Me, G, V, S, D) affiancato alla quantità (escluso Extra e Importazione)
                        if (!item.isManualExtra && !item.isImportedSeparate && item.sourceDays.isNotBlank()) {
                            ConsumedDaysBadges(
                                sourceDays = item.sourceDays,
                                isManualExtra = false
                            )
                        }
                    }

                    // Se è presente una regolazione per dispensa, mostra il dettaglio pianificati vs in dispensa
                    if (hasPantryAdjustment) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = com.example.ui.i18n.AppStrings.plannedVsPantryLabel(origStr, pantryStr, unitStr, lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = com.example.ui.i18n.AppStrings.deleteFood(lang),
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Dialog per regolare la reale quantità necessaria in base agli avanzi in dispensa/frigo.
 */
@Composable
fun AdjustQuantityDialog(
    item: ShoppingListItemEntity,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onSave: (actualQuantity: Double, pantryQuantity: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val origQty = item.originalQuantity
    val unit = item.unit.getLocalizedShortName(lang)

    var pantryInput by remember {
        mutableStateOf(if (item.pantryQuantity > 0.0) {
            if (item.pantryQuantity % 1.0 == 0.0) item.pantryQuantity.toInt().toString() else item.pantryQuantity.toString()
        } else "")
    }

    var actualInput by remember {
        mutableStateOf(
            if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
        )
    }

    val origStr = if (origQty % 1.0 == 0.0) origQty.toInt().toString() else String.format("%.1f", origQty)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(com.example.ui.i18n.AppStrings.dialogAdjustPantryTitle(lang), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    text = com.example.ui.i18n.AppStrings.translateFoodName(item.name, lang),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Card riepilogo quantità pianificata
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(com.example.ui.i18n.AppStrings.foodNeedFromMeals(lang), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$origStr $unit", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Text(
                    text = com.example.ui.i18n.AppStrings.adjustPantryExplanation(lang),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Campo Avanzi in Frigo / Dispensa
                OutlinedTextField(
                    value = pantryInput,
                    onValueChange = { input ->
                        pantryInput = input
                        val pVal = input.toDoubleOrNull() ?: 0.0
                        val toBuy = kotlin.math.max(0.0, origQty - pVal)
                        actualInput = if (toBuy % 1.0 == 0.0) toBuy.toInt().toString() else String.format("%.1f", toBuy)
                    },
                    label = { Text(com.example.ui.i18n.AppStrings.inPantryLabel(unit, lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_pantry_qty"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Campo Quantità Effettiva da Comprare (modificabile anche a mano libera)
                OutlinedTextField(
                    value = actualInput,
                    onValueChange = { actualInput = it },
                    label = { Text(com.example.ui.i18n.AppStrings.quantityLabel(lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_actual_qty"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Tasto rapido per ripristinare il valore originale
                TextButton(
                    onClick = {
                        pantryInput = ""
                        actualInput = if (origQty % 1.0 == 0.0) origQty.toInt().toString() else origQty.toString()
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(com.example.ui.i18n.AppStrings.restoreOriginalQty(origStr, unit, lang), fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val actualQty = actualInput.toDoubleOrNull() ?: origQty
                    val pantryQty = pantryInput.toDoubleOrNull() ?: 0.0
                    onSave(actualQty, pantryQty)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                modifier = Modifier.testTag("btn_save_adjusted_qty")
            ) {
                Text(com.example.ui.i18n.AppStrings.saveQuantity(lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

@Composable
fun AddManualExtraDialog(
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onConfirm: (name: String, quantity: Double, unit: QuantityUnit) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var quantityInput by remember { mutableStateOf("1") }
    var selectedUnit by remember { mutableStateOf(QuantityUnit.PIECES) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.ui.i18n.AppStrings.dialogAddExtraTitle(lang)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = com.example.ui.i18n.AppStrings.extraFoodDialogExplanation(lang),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(com.example.ui.i18n.AppStrings.extraFoodNameLabel(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_extra_name")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quantityInput,
                        onValueChange = { quantityInput = it },
                        label = { Text(com.example.ui.i18n.AppStrings.quantityLabel(lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("input_extra_qty"),
                        singleLine = true
                    )
                    com.example.ui.components.QuantityUnitToggleSwitch(
                        selectedUnit = selectedUnit,
                        onUnitSelected = { selectedUnit = it },
                        lang = lang,
                        modifier = Modifier.testTag("switch_extra_unit")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val qty = quantityInput.toDoubleOrNull() ?: 1.0
                        onConfirm(name.trim(), qty, selectedUnit)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
            ) {
                Text(com.example.ui.i18n.AppStrings.addExtraConfirm(lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

fun formatShoppingListForSharing(
    items: List<ShoppingListItemEntity>,
    lang: com.example.data.model.AppLanguage,
    excludePurchased: Boolean
): String {
    if (items.isEmpty()) {
        return if (lang == com.example.data.model.AppLanguage.IT) "Lista della spesa vuota." else "Shopping list is empty."
    }
    val targetItems = if (excludePurchased) items.filter { !it.isPurchased } else items
    if (targetItems.isEmpty()) {
        return com.example.ui.i18n.AppStrings.shareAllItemsPurchasedMessage(lang)
    }

    val headerTitle = if (lang == com.example.data.model.AppLanguage.IT) {
        "🛒 Lista della Spesa - MealPlan\n\n"
    } else {
        "🛒 Shopping List - MealPlan\n\n"
    }
    val sb = StringBuilder(headerTitle)
    FoodCategory.entries.forEach { cat ->
        val catItems = targetItems.filter {
            !it.isImportedSeparate && FoodCategory.categorize(it.name, it.isManualExtra, it.category) == cat
        }
        if (catItems.isNotEmpty()) {
            sb.append("${cat.iconEmoji} ${cat.getLocalizedName(lang)}:\n")
            catItems.forEach {
                val check = if (it.isPurchased) "✓" else "□"
                val qtyStr = if (it.quantity % 1.0 == 0.0) it.quantity.toInt().toString() else String.format("%.1f", it.quantity)
                val foodName = com.example.ui.i18n.AppStrings.translateFoodName(it.name, lang)
                val importedNote = if (it.importedQuantity > 0.0) {
                    val impQtyStr = if (it.importedQuantity % 1.0 == 0.0) it.importedQuantity.toInt().toString() else String.format("%.1f", it.importedQuantity)
                    " (+ $impQtyStr ${it.getImportedQuantityUnit().getLocalizedShortName(lang)})"
                } else ""
                sb.append("$check $foodName: $qtyStr ${it.unit.getLocalizedShortName(lang)}$importedNote\n")
            }
            sb.append("\n")
        }
    }
    val importedSeparate = targetItems.filter { it.isImportedSeparate }
    if (importedSeparate.isNotEmpty()) {
        sb.append("📥 ${com.example.ui.i18n.AppStrings.importedSectionTitle(lang)}:\n")
        importedSeparate.forEach {
            val check = if (it.isPurchased) "✓" else "□"
            val qtyStr = if (it.quantity % 1.0 == 0.0) it.quantity.toInt().toString() else String.format("%.1f", it.quantity)
            val foodName = com.example.ui.i18n.AppStrings.translateFoodName(it.name, lang)
            sb.append("$check $foodName: $qtyStr ${it.unit.getLocalizedShortName(lang)}\n")
        }
        sb.append("\n")
    }
    return sb.toString()
}

@Composable
fun ShareShoppingListDialog(
    items: List<ShoppingListItemEntity>,
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    buildJsonText: (excludePurchased: Boolean) -> String,
    onShareSystem: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var shareAsJson by remember { mutableStateOf(false) }
    var excludePurchased by remember { mutableStateOf(true) }

    val targetItems = remember(items, excludePurchased) {
        if (excludePurchased) items.filter { !it.isPurchased } else items
    }
    val excludedCount = remember(items, targetItems) {
        (items.size - targetItems.size).coerceAtLeast(0)
    }
    val hasShareableItems = targetItems.isNotEmpty()
    val formattedText = remember(items, lang, excludePurchased) {
        formatShoppingListForSharing(items = items, lang = lang, excludePurchased = excludePurchased)
    }
    val jsonText = remember(items, excludePurchased) {
        buildJsonText(excludePurchased)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.ui.i18n.AppStrings.dialogShareListTitle(lang)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = com.example.ui.i18n.AppStrings.shareListExplanation(lang),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = com.example.ui.i18n.AppStrings.excludePurchasedShareLabel(lang),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = com.example.ui.i18n.AppStrings.shareItemsIncludedSummary(targetItems.size, excludedCount, lang),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = excludePurchased,
                            onCheckedChange = { excludePurchased = it },
                            modifier = Modifier.testTag("switch_share_exclude_purchased"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SagePrimary,
                                checkedTrackColor = SagePrimaryContainer
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !shareAsJson,
                        onClick = { shareAsJson = false },
                        label = { Text(com.example.ui.i18n.AppStrings.tabOrganizedText(lang)) },
                        modifier = Modifier.testTag("chip_share_text")
                    )
                    FilterChip(
                        selected = shareAsJson,
                        onClick = { shareAsJson = true },
                        label = { Text(com.example.ui.i18n.AppStrings.tabJsonFormat(lang)) },
                        modifier = Modifier.testTag("chip_share_json")
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = if (shareAsJson) jsonText else formattedText,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                            .testTag("txt_share_preview"),
                        fontSize = 11.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onShareSystem(if (shareAsJson) jsonText else formattedText)
                    onDismiss()
                },
                enabled = hasShareableItems,
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                modifier = Modifier.testTag("btn_confirm_share_list")
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(com.example.ui.i18n.AppStrings.btnShareList(lang))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    onCopy(if (shareAsJson) jsonText else formattedText)
                    onDismiss()
                },
                enabled = hasShareableItems,
                modifier = Modifier.testTag("btn_copy_share_list")
            ) {
                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(com.example.ui.i18n.AppStrings.copy(lang))
            }
        }
    )
}

@Composable
fun ImportShoppingListDialog(
    lang: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.IT,
    onConfirmImport: (items: List<ParsedShoppingImportItem>, mergeWithExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var parsedItems by remember { mutableStateOf<List<ParsedShoppingImportItem>>(emptyList()) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var showPasteInput by remember { mutableStateOf(false) }
    var rawTextInput by remember { mutableStateOf("") }
    // Default a true = "Unire" (oppure false = "Aggiungi lista separata")
    var mergeWithExisting by remember { mutableStateOf(true) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = ExternalShoppingListParser.parseFromUri(context, uri)
            selectedFileName = result.fileName
            parsedItems = result.items
            parseError = when (result.errorCode) {
                ParseErrorCode.UNSUPPORTED_BINARY_XLS ->
                    if (lang == com.example.data.model.AppLanguage.IT)
                        "Formato .xls binario non supportato: salva o esporta come .xlsx o .csv."
                    else
                        "Legacy binary .xls not supported: please save/export as .xlsx or .csv."
                ParseErrorCode.EMPTY_CONTENT ->
                    if (lang == com.example.data.model.AppLanguage.IT)
                        "Nessun alimento riconosciuto nel file selezionato."
                    else
                        "No food items recognized in the selected file."
                ParseErrorCode.READ_FAILED ->
                    if (lang == com.example.data.model.AppLanguage.IT)
                        "Impossibile leggere il file selezionato."
                    else
                        "Unable to read the selected file."
                null -> null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.ui.i18n.AppStrings.dialogImportTitle(lang), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = com.example.ui.i18n.AppStrings.importExplanation(lang),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Selezione File Esterno (Excel, Google Fogli CSV/TSV, TXT, JSON)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/tab-separated-values",
                                    "text/plain",
                                    "application/json",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_pick_import_file"),
                        colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(com.example.ui.i18n.AppStrings.importSelectFileBtn(lang), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showPasteInput = !showPasteInput },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_toggle_paste_import")
                    ) {
                        Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                // File selezionato
                if (!selectedFileName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SagePrimaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, tint = SagePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedFileName!!,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Sezione opzionale Incolla Testo (Keep / Note)
                if (showPasteInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = com.example.ui.i18n.AppStrings.importPasteNotesToggle(lang),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = rawTextInput,
                            onValueChange = { rawTextInput = it },
                            placeholder = {
                                Text(
                                    if (lang == com.example.data.model.AppLanguage.IT)
                                        "Es.\nPollo 500 g\nUova x6\nBanane 4 pz"
                                    else
                                        "E.g.\nChicken 500 g\nEggs x6\nBananas 4 pcs",
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                                .testTag("input_import_raw_text")
                        )
                        FilledTonalButton(
                            onClick = {
                                val parsed = ExternalShoppingListParser.parseRawText(rawTextInput)
                                parsedItems = parsed
                                selectedFileName = null
                                parseError = if (parsed.isEmpty()) {
                                    if (lang == com.example.data.model.AppLanguage.IT)
                                        "Nessun alimento riconosciuto nel testo."
                                    else
                                        "No food items recognized in pasted text."
                                } else null
                            },
                            enabled = rawTextInput.isNotBlank(),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("btn_parse_pasted_text"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (lang == com.example.data.model.AppLanguage.IT) "Analizza elenco" else "Parse list", fontSize = 12.sp)
                        }
                    }
                }

                if (!parseError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TerracottaAccent.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = parseError!!,
                            fontSize = 11.sp,
                            color = TerracottaAccent,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // Tabella di anteprima degli alimenti parsati (Nome | Quantità | Unità)
                if (parsedItems.isNotEmpty()) {
                    Text(
                        text = com.example.ui.i18n.AppStrings.importPreviewTableTitle(parsedItems.size, lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = SagePrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Intestazione tabella
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (lang == com.example.data.model.AppLanguage.IT) "Alimento" else "Food",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (lang == com.example.data.model.AppLanguage.IT) "Qtà" else "Qty",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(42.dp)
                                )
                                Text(
                                    text = if (lang == com.example.data.model.AppLanguage.IT) "Unità" else "Unit",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(58.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.width(24.dp))
                            }

                            parsedItems.forEachIndexed { idx, rowItem ->
                                val qStr = if (rowItem.quantity % 1.0 == 0.0) rowItem.quantity.toInt().toString() else String.format("%.1f", rowItem.quantity)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rowItem.name,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f),
                                        color = Color.White
                                    )
                                    Text(
                                        text = qStr,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.width(42.dp),
                                        color = Color.White
                                    )
                                    Box(
                                        modifier = Modifier.width(58.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        com.example.ui.components.QuantityUnitToggleSwitch(
                                            selectedUnit = rowItem.unit,
                                            onUnitSelected = { newUnit ->
                                                parsedItems = parsedItems.toMutableList().apply {
                                                    set(idx, rowItem.copy(unit = newUnit))
                                                }
                                            },
                                            lang = lang,
                                            compact = true,
                                            modifier = Modifier.testTag("switch_import_unit_$idx")
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            parsedItems = parsedItems.filterNot { it.id == rowItem.id }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = com.example.ui.i18n.AppStrings.deleteFood(lang),
                                            modifier = Modifier.size(14.dp),
                                            tint = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Scelta modalità PRIMA di avviare l'importazione
                Text(
                    text = com.example.ui.i18n.AppStrings.importModeTitle(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { mergeWithExisting = true }
                        .padding(vertical = 2.dp)
                ) {
                    RadioButton(
                        selected = mergeWithExisting,
                        onClick = { mergeWithExisting = true }
                    )
                    Text(com.example.ui.i18n.AppStrings.importModeMerge(lang), fontSize = 12.sp)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { mergeWithExisting = false }
                        .padding(vertical = 2.dp)
                ) {
                    RadioButton(
                        selected = !mergeWithExisting,
                        onClick = { mergeWithExisting = false }
                    )
                    Text(com.example.ui.i18n.AppStrings.importModeSeparate(lang), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedItems.isNotEmpty()) {
                        onConfirmImport(parsedItems, mergeWithExisting)
                    }
                },
                enabled = parsedItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                modifier = Modifier.testTag("btn_confirm_import")
            ) {
                Text(com.example.ui.i18n.AppStrings.importAction(lang), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.example.ui.i18n.AppStrings.cancel(lang))
            }
        }
    )
}

@Composable
fun GradualityShoppingDialog(
    lang: com.example.data.model.AppLanguage,
    comparisons: List<GradualityItemComparison>,
    pendingFallback: List<GradualityGroupConfig>,
    onApplySingle: (GradualityItemComparison) -> Unit,
    onApplySingleConfig: (GradualityGroupConfig) -> Unit,
    onApplyAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = SagePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (lang == com.example.data.model.AppLanguage.IT) "Variazione Graduale Pesi" else "Graduality Weight Update",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (lang == com.example.data.model.AppLanguage.IT)
                        "Confronto tra i pesi reali attualmente presenti nel piano alimentare e quelli teorici pianificati ad oggi:"
                    else
                        "Comparison between actual weights in your meal plan and planned weights scheduled for today:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (comparisons.isNotEmpty()) {
                    comparisons.forEach { item ->
                        val config = item.groupConfig
                        val days = item.daysRemaining()
                        val daysText = if (days <= 0) {
                            if (lang == com.example.data.model.AppLanguage.IT) "Oggi o scaduto" else "Today / Due"
                        } else {
                            if (lang == com.example.data.model.AppLanguage.IT) "Tra $days giorni" else "In $days days"
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (!item.isAligned)
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                else
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            border = if (!item.isAligned) BorderStroke(1.dp, TerracottaAccent.copy(alpha = 0.5f)) else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = config.foodName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = config.getFormattedTargetMeals(lang),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SagePrimary
                                        )
                                    }

                                    if (item.isCompleted) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SagePrimaryContainer
                                        ) {
                                            Text(
                                                text = if (lang == com.example.data.model.AppLanguage.IT) "Completato" else "Completed",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = SagePrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else if (!item.isAligned) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = TerracottaAccent.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = if (lang == com.example.data.model.AppLanguage.IT) "Da allineare" else "Out of sync",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = TerracottaAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SagePrimaryContainer
                                        ) {
                                            Text(
                                                text = if (lang == com.example.data.model.AppLanguage.IT) "In linea" else "Aligned",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = SagePrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Riga confronto: Peso reale vs Peso teorico pianificato
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = if (lang == com.example.data.model.AppLanguage.IT) "Peso reale nel piano" else "Actual meal weight",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${item.realCurrentWeight.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!item.isAligned) TerracottaAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SagePrimaryContainer.copy(alpha = 0.4f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = if (lang == com.example.data.model.AppLanguage.IT) "Pianificato ad oggi" else "Planned for today",
                                                fontSize = 10.sp,
                                                color = SagePrimary
                                            )
                                            Text(
                                                text = "${item.theoreticalWeight.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SagePrimary
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${config.getFormattedTargetMeals(lang)} • ${config.getFormattedTargetDays(lang)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!item.isCompleted) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (item.nextStep != null) {
                                        Text(
                                            text = if (lang == com.example.data.model.AppLanguage.IT)
                                                "Prossimo step: ${item.nextStep.fromQuantity.toIntIfWhole()} → ${item.nextStep.toQuantity.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)} ($daysText)"
                                            else
                                                "Next step: ${item.nextStep.fromQuantity.toIntIfWhole()} → ${item.nextStep.toQuantity.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)} ($daysText)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (days <= 0) TerracottaAccent else SagePrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    val buttonText = if (!item.isAligned) {
                                        if (lang == com.example.data.model.AppLanguage.IT)
                                            "Allinea a ${item.theoreticalWeight.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)}"
                                        else
                                            "Align to ${item.theoreticalWeight.toIntIfWhole()} ${config.unit.getLocalizedShortName(lang)}"
                                    } else {
                                        val stepTarget = item.nextStep?.toQuantity ?: config.nextQuantity()
                                        if (lang == com.example.data.model.AppLanguage.IT)
                                            "Applica incremento (+${config.incrementStep.toIntIfWhole()} → ${stepTarget.toIntIfWhole()})"
                                        else
                                            "Apply step (+${config.incrementStep.toIntIfWhole()} → ${stepTarget.toIntIfWhole()})"
                                    }

                                    FilledTonalButton(
                                        onClick = { onApplySingle(item) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .testTag("btn_apply_single_${config.groupKey}")
                                    ) {
                                        Text(
                                            text = buttonText,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    pendingFallback.forEach { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = item.foodName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${item.minQuantity.toIntIfWhole()} → ${item.nextQuantity().toIntIfWhole()} ${item.unit.getLocalizedShortName(lang)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SagePrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { onApplySingleConfig(item) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(if (lang == com.example.data.model.AppLanguage.IT) "Applica variazione" else "Apply update", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApplyAll,
                colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("btn_apply_all_graduality")
            ) {
                Text(
                    text = if (lang == com.example.data.model.AppLanguage.IT) "Allinea e applica variazioni" else "Align & apply all updates",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_dismiss_graduality_dialog")
            ) {
                Text(if (lang == com.example.data.model.AppLanguage.IT) "Chiudi" else "Close")
            }
        }
    )
}

private fun Double.toIntIfWhole(): String {
    return if (this % 1.0 == 0.0) {
        this.toInt().toString()
    } else {
        String.format(java.util.Locale.getDefault(), "%.1f", this)
    }
}
