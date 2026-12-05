package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MealPlanDatabase
import com.example.data.model.FoodItemModel
import com.example.data.model.MealType
import com.example.data.model.QuantityUnit
import com.example.data.repository.MealPlanRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.example.data.model.MealWithItems
import com.example.ui.screens.ReorderableMealFoodList
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        db.clearAllTables()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MealPlan", appName)
    }

    @Test
    fun `saveFullPlan preserves day meals and does not wipe selected day`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        // Inizializza i dati dimostrativi (contiene alimenti per tutti i 7 giorni)
        repository.initializeDefaultDataIfNeeded()

        val activePlan = repository.getActivePlanSync()
        assertNotNull(activePlan)
        val planId = activePlan!!.id

        // 1. Simula visualizzazione di Mercoledì (giorno 3) nella schermata Lista Pasti
        val wednesdayMealsBefore = repository.getMealsWithItemsForDay(planId, 3)
        val wednesdayTotalFoodsBefore = wednesdayMealsBefore.sumOf { it.items.size }
        assertTrue("Mercoledì deve avere alimenti all'inizio", wednesdayTotalFoodsBefore > 0)

        // 2. Simula apertura dell'editor: carica tutti i 7 giorni
        val allDaysMeals = repository.getPlanWithAllDaysMeals(planId).toMutableMap()
        assertTrue("Tutti i 7 giorni devono essere presenti nell'editor", allDaysMeals.size == 7)

        // 3. Simula modifica a un giorno diverso (es. Martedì, giorno 2): aggiunta di un nuovo alimento a Pranzo
        val tuesdayMeals = allDaysMeals[2]!!.toMutableList()
        val lunchIdx = tuesdayMeals.indexOfFirst { it.mealType == MealType.LUNCH }
        assertTrue(lunchIdx != -1)
        val targetLunch = tuesdayMeals[lunchIdx]
        val newItem = FoodItemModel(
            id = UUID.randomUUID().toString(),
            mealId = targetLunch.mealId,
            name = "Risotto ai Funghi Porcini Test",
            brand = "Riso Scotti",
            quantity = 100.0,
            unit = QuantityUnit.GRAMS,
            calories = 340.0
        )
        tuesdayMeals[lunchIdx] = targetLunch.copy(items = targetLunch.items + newItem)
        allDaysMeals[2] = tuesdayMeals

        // 4. Salva il piano dall'editor
        repository.saveFullPlan(
            planId = planId,
            title = activePlan.title,
            notes = activePlan.notes,
            setAsActive = true,
            daysMeals = allDaysMeals
        )

        // 5. Verifica che Mercoledì (giorno 3) NON sia stato svuotato!
        val wednesdayMealsAfter = repository.getMealsWithItemsForDay(planId, 3)
        val wednesdayTotalFoodsAfter = wednesdayMealsAfter.sumOf { it.items.size }
        assertEquals(
            "La configurazione di Mercoledì non deve essere persa al salvataggio dell'editor!",
            wednesdayTotalFoodsBefore,
            wednesdayTotalFoodsAfter
        )

        // 6. Verifica che Martedì (giorno 2) contenga l'alimento aggiunto
        val tuesdayMealsAfter = repository.getMealsWithItemsForDay(planId, 2)
        val lunchAfter = tuesdayMealsAfter.first { it.mealType == MealType.LUNCH }
        assertTrue(
            "L'alimento aggiunto deve essere presente nel pranzo di Martedì",
            lunchAfter.items.any { it.name == "Risotto ai Funghi Porcini Test" }
        )
    }

    @Test
    fun `toggleItemPurchased saves to DB and preserves status across shopping list regeneration`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        repository.initializeDefaultDataIfNeeded()

        // 1. Preleva gli alimenti della lista spesa
        val initialItems = db.shoppingListDao().getAllItemsSync()
        assertTrue("La lista della spesa iniziale deve contenere alimenti", initialItems.isNotEmpty())

        val targetItem = initialItems.first { !it.isPurchased }

        // 2. Segna l'alimento come preso
        repository.toggleItemPurchased(targetItem)

        // 3. Verifica persistenza immediata a DB
        val itemsAfterToggle = db.shoppingListDao().getAllItemsSync()
        val toggledItem = itemsAfterToggle.first { it.id == targetItem.id }
        assertTrue("L'alimento deve risultare acquistato (isPurchased = true) a database!", toggledItem.isPurchased)

        // 4. Simula navigazione / rigenerazione della lista dal piano attivo
        repository.generateShoppingListFromActivePlan(
            selectedDays = listOf(1, 2, 3, 4, 5, 6, 7),
            preserveManualExtras = true
        )

        // 5. Verifica che l'alimento conservi lo stato isPurchased = true dopo la rigenerazione
        val itemsAfterRegen = db.shoppingListDao().getAllItemsSync()
        val itemAfterRegen = itemsAfterRegen.firstOrNull { it.id == targetItem.id }
        assertNotNull("L'alimento deve essere ancora presente con lo stesso ID", itemAfterRegen)
        assertTrue("Lo stato acquistato non deve essere azzerato dalla rigenerazione o navigazione!", itemAfterRegen!!.isPurchased)

        // 6. Verifica che il reset manuale esplicito riporti l'articolo a non acquistato
        repository.resetShoppingListPurchasedStatus()
        val itemsAfterReset = db.shoppingListDao().getAllItemsSync()
        val itemAfterReset = itemsAfterReset.first { it.id == targetItem.id }
        assertFalse("Il reset manuale deve riportare l'articolo a non acquistato", itemAfterReset.isPurchased)
    }

    @Test
    fun `searchFood returns local items with yellow dot and FoodDb items with red dot`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        repository.initializeDefaultDataIfNeeded()

        // Ricerca di un alimento (es. 'farro' o 'pollo')
        val results = repository.searchFood("farro", com.example.data.model.AppLanguage.IT)
        assertNotNull(results)
        assertTrue("La ricerca di alimenti deve restituire risultati", results.isNotEmpty())

        // Verifica che la sorgente sia Local o FoodDb
        results.forEach { item ->
            assertTrue("Ogni alimento deve avere sorgente 'Local' o 'FoodDb'", item.source == "Local" || item.source == "FoodDb")
        }
    }

    @Test
    fun `searchFood English search prioritizes english_name with fallback`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val results = repository.searchFood("spelt", com.example.data.model.AppLanguage.EN)
        assertNotNull(results)
        assertTrue("La ricerca in inglese di 'spelt' deve restituire alimenti", results.isNotEmpty())
        assertTrue("Deve provenire da FoodDb", results.any { it.source == "FoodDb" })
    }

    @Test
    fun `test Graduality Serialization and Deserialization`() {
        val group = com.example.data.model.GradualityGroupConfig(
            groupKey = "pane|80.0|GRAMS",
            foodName = "Pane",
            baseQuantity = 80.0,
            unit = QuantityUnit.GRAMS,
            category = "GRAINS_PASTA",
            targetMealTypes = listOf(MealType.LUNCH, MealType.DINNER),
            targetDays = listOf(1, 2, 3),
            isEnabled = true,
            minQuantity = 80.0,
            maxQuantity = 120.0,
            incrementStep = 10.0,
            cadenceDays = 7,
            startDateMillis = 1700000000000L,
            nextStepDateMillis = 1700604800000L,
            currentAppliedQuantity = 90.0
        )

        val planConfig = com.example.data.model.GradualityPlanConfig(
            items = listOf(group),
            globalStartDateMillis = 1700000000000L,
            globalCadenceDays = 7
        )
        val jsonStr = planConfig.toJsonString()

        val parsed = com.example.data.model.GradualityPlanConfig.fromJsonString(jsonStr)
        assertEquals(1, parsed.items.size)
        assertEquals(1700000000000L, parsed.globalStartDateMillis)
        assertEquals(7, parsed.globalCadenceDays)
        assertTrue(parsed.hasActiveGraduality())
        val parsedItem = parsed.items[0]
        assertEquals("pane|80.0|GRAMS", parsedItem.groupKey)
        assertEquals("Pane", parsedItem.foodName)
        assertEquals(80.0, parsedItem.baseQuantity, 0.001)
        assertEquals(90.0, parsedItem.currentAppliedQuantity, 0.001)
        assertEquals(120.0, parsedItem.maxQuantity, 0.001)
        assertEquals(10.0, parsedItem.incrementStep, 0.001)
        assertEquals(7, parsedItem.cadenceDays)
        assertEquals(true, parsedItem.isEnabled)
        assertEquals(listOf(MealType.LUNCH, MealType.DINNER), parsedItem.targetMealTypes)
        assertEquals(listOf(1, 2, 3), parsedItem.targetDays)
    }

    @Test
    fun `test Graduality Days Remaining Countdown`() {
        val now = 1700000000000L
        val sixDaysLater = now + 6 * 86_400_000L
        val group = com.example.data.model.GradualityGroupConfig(
            groupKey = "pane|80.0|GRAMS",
            foodName = "Pane",
            baseQuantity = 80.0,
            unit = QuantityUnit.GRAMS,
            category = "GRAINS_PASTA",
            targetMealTypes = listOf(MealType.LUNCH),
            targetDays = listOf(1),
            isEnabled = true,
            maxQuantity = 100.0,
            nextStepDateMillis = sixDaysLater
        )

        assertEquals(6, group.daysRemaining(fromMillis = now))

        val config = com.example.data.model.GradualityPlanConfig(listOf(group))
        assertEquals(6, config.minDaysRemaining(fromMillis = now))
    }

    @Test
    fun `saveFullPlan persists graduality config and is restored properly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val planId = UUID.randomUUID().toString()
        val group = com.example.data.model.GradualityGroupConfig(
            groupKey = "riso|100.0|GRAMS",
            foodName = "Riso",
            baseQuantity = 100.0,
            unit = QuantityUnit.GRAMS,
            category = "GRAINS_PASTA",
            targetMealTypes = listOf(MealType.LUNCH),
            targetDays = listOf(1, 2),
            isEnabled = true,
            minQuantity = 100.0,
            maxQuantity = 150.0,
            incrementStep = 10.0,
            currentAppliedQuantity = 100.0
        )
        val gradConfig = com.example.data.model.GradualityPlanConfig(
            items = listOf(group),
            globalStartDateMillis = 1700000000000L,
            globalCadenceDays = 7
        )

        repository.saveFullPlan(
            planId = planId,
            title = "Piano Test Gradualita",
            notes = null,
            setAsActive = false,
            daysMeals = emptyMap(),
            gradualityConfigJson = gradConfig.toJsonString()
        )

        val retrieved = repository.getPlanById(planId)
        assertNotNull(retrieved)
        assertNotNull(retrieved?.gradualityConfigJson)

        val parsed = com.example.data.model.GradualityPlanConfig.fromJsonString(retrieved?.gradualityConfigJson)
        assertEquals(1, parsed.items.size)
        assertEquals("riso|100.0|GRAMS", parsed.items[0].groupKey)
        assertTrue(parsed.items[0].isEnabled)
        assertEquals(100.0, parsed.items[0].minQuantity, 0.001)
        assertEquals(150.0, parsed.items[0].maxQuantity, 0.001)
        assertEquals(1700000000000L, parsed.globalStartDateMillis)
        assertEquals(7, parsed.globalCadenceDays)
    }

    @Test
    fun `deleteGradualityConfig completely wipes graduality from plan`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val planId = UUID.randomUUID().toString()
        val gradConfig = com.example.data.model.GradualityPlanConfig(
            items = listOf(
                com.example.data.model.GradualityGroupConfig(
                    groupKey = "pasta|GRAMS",
                    foodName = "Pasta",
                    unit = QuantityUnit.GRAMS,
                    category = "GRAINS_PASTA",
                    targetMealTypes = listOf(MealType.LUNCH),
                    targetDays = listOf(1),
                    isEnabled = true,
                    minQuantity = 80.0,
                    maxQuantity = 120.0,
                    incrementStep = 10.0
                )
            )
        )

        repository.saveFullPlan(
            planId = planId,
            title = "Piano Con Gradualita",
            notes = null,
            setAsActive = false,
            daysMeals = emptyMap(),
            gradualityConfigJson = gradConfig.toJsonString()
        )

        val withGrad = repository.getPlanById(planId)
        assertNotNull(withGrad?.gradualityConfigJson)

        repository.deleteGradualityConfig(planId)

        val afterDelete = repository.getPlanById(planId)
        assertNotNull(afterDelete)
        assertEquals(null, afterDelete?.gradualityConfigJson)
    }

    @Test
    fun `applyGradualityStep aligns food weight when retrodated or modified manually`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val planId = UUID.randomUUID().toString()
        val mealId = UUID.randomUUID().toString()

        // Crea pasto e alimento a 100g nel piano
        val foodItem = FoodItemModel(
            id = UUID.randomUUID().toString(),
            mealId = mealId,
            name = "Riso Integrale",
            brand = "Gallo",
            quantity = 100.0,
            unit = QuantityUnit.GRAMS,
            toDefrost = false,
            calories = 350.0,
            protein = 7.0,
            carbs = 77.0,
            fat = 2.0
        )
        val mealWithItems = com.example.data.model.MealWithItems(
            mealType = MealType.LUNCH,
            dayOfWeek = 1,
            mealId = mealId,
            items = listOf(foodItem)
        )

        val now = System.currentTimeMillis()
        // Data di inizio piano retrodatata di 28 giorni (due cicli da 14 giorni trascorsi: 100 -> 110 -> 120)
        val startDateRetrodated = now - (28 * 86_400_000L)
        val gradGroup = com.example.data.model.GradualityGroupConfig(
            groupKey = "riso integrale|GRAMS",
            foodName = "Riso Integrale",
            unit = QuantityUnit.GRAMS,
            category = "GRAINS_PASTA",
            targetMealTypes = listOf(MealType.LUNCH),
            targetDays = listOf(1),
            isEnabled = true,
            minQuantity = 100.0,
            maxQuantity = 140.0,
            incrementStep = 10.0,
            cadenceDays = 14,
            startDateMillis = startDateRetrodated
        )
        val gradConfig = com.example.data.model.GradualityPlanConfig(
            items = listOf(gradGroup),
            globalStartDateMillis = startDateRetrodated,
            globalCadenceDays = 14
        )

        repository.saveFullPlan(
            planId = planId,
            title = "Piano Retrodatato",
            notes = null,
            setAsActive = true,
            daysMeals = mapOf(1 to listOf(mealWithItems)),
            gradualityConfigJson = gradConfig.toJsonString()
        )

        // Verifica confronto iniziale: peso reale = 100, teorico = 120
        val comparisons = repository.getGradualityComparisons(planId)
        assertEquals(1, comparisons.size)
        val comp = comparisons[0]
        assertEquals(100.0, comp.realCurrentWeight, 0.001)
        assertEquals(120.0, comp.theoreticalWeight, 0.001)
        assertFalse("Deve rilevare la discrepanza tra reale e teorico", comp.isAligned)

        // Applica l'allineamento
        val success = repository.applyGradualityStep(planId, gradGroup.groupKey)
        assertTrue(success)

        // Verifica che il pasto nel piano sia stato allineato a 120g
        val updatedMeals = repository.getMealsWithItemsForDay(planId, 1)
        val updatedFood = updatedMeals.first { it.mealType == MealType.LUNCH }.items.first { it.name == "Riso Integrale" }
        assertEquals(120.0, updatedFood.quantity, 0.001)

        // Nuovo confronto: ora è allineato!
        val comparisonsAfter = repository.getGradualityComparisons(planId)
        assertTrue("Dopo l'allineamento il piano deve risultare in linea", comparisonsAfter[0].isAligned)
    }

    @Test
    fun `whats new tracking displays on new version and remembers confirmation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("meal_plan_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // 1. Al primo avvio della nuova versione, non deve ancora risultare visto
        assertFalse(
            "Al primo avvio le novita non devono risultare viste",
            com.example.util.AppUpdateHelper.hasSeenWhatsNewForCurrentVersion(context)
        )

        // 2. L'utente preme Ok
        com.example.util.AppUpdateHelper.markWhatsNewSeenForCurrentVersion(context)

        // 3. Ora deve risultare visto (True)
        assertTrue(
            "Dopo la conferma le novita devono risultare viste",
            com.example.util.AppUpdateHelper.hasSeenWhatsNewForCurrentVersion(context)
        )

        // 4. Se in futuro viene rilasciata una nuova versione (es. versionCode precedente era 12, nuova è 13)
        prefs.edit().putInt("last_seen_whats_new_version_code", 12).commit()
        val currentCode = com.example.util.AppUpdateHelper.getCurrentVersionCode(context)
        if (currentCode > 12) {
            assertFalse(
                "Con una nuova versione piu alta, il flag riparte da False",
                com.example.util.AppUpdateHelper.hasSeenWhatsNewForCurrentVersion(context)
            )
        }
    }

    @Test
    fun `per-meal graduality updates only configured meal and leaves other meals untouched`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val planId = UUID.randomUUID().toString()
        val breakfastMealId = UUID.randomUUID().toString()
        val lunchMealId = UUID.randomUUID().toString()

        val breadBreakfast = FoodItemModel(
            id = UUID.randomUUID().toString(),
            mealId = breakfastMealId,
            name = "Pane",
            brand = null,
            quantity = 60.0,
            unit = QuantityUnit.GRAMS,
            toDefrost = false,
            calories = 260.0,
            protein = 8.0,
            carbs = 50.0,
            fat = 2.0
        )
        val breadLunch = FoodItemModel(
            id = UUID.randomUUID().toString(),
            mealId = lunchMealId,
            name = "Pane",
            brand = null,
            quantity = 100.0,
            unit = QuantityUnit.GRAMS,
            toDefrost = false,
            calories = 260.0,
            protein = 8.0,
            carbs = 50.0,
            fat = 2.0
        )

        val day1Meals = listOf(
            com.example.data.model.MealWithItems(
                mealType = MealType.BREAKFAST,
                dayOfWeek = 1,
                mealId = breakfastMealId,
                items = listOf(breadBreakfast)
            ),
            com.example.data.model.MealWithItems(
                mealType = MealType.LUNCH,
                dayOfWeek = 1,
                mealId = lunchMealId,
                items = listOf(breadLunch)
            )
        )

        val now = System.currentTimeMillis()
        val retroStart = now - (14 * 86_400_000L)
        val lunchGraduality = com.example.data.model.GradualityGroupConfig(
            groupKey = "${MealType.LUNCH.name}|pane|${QuantityUnit.GRAMS.name}",
            foodName = "Pane",
            unit = QuantityUnit.GRAMS,
            category = "GRAINS_PASTA",
            targetMealTypes = listOf(MealType.LUNCH),
            targetDays = listOf(1),
            isEnabled = true,
            minQuantity = 100.0,
            maxQuantity = 140.0,
            incrementStep = 10.0,
            cadenceDays = 14,
            startDateMillis = retroStart
        )
        val config = com.example.data.model.GradualityPlanConfig(
            items = listOf(lunchGraduality),
            globalStartDateMillis = retroStart,
            globalCadenceDays = 14
        )

        repository.saveFullPlan(
            planId = planId,
            title = "Piano Per Pasto",
            notes = null,
            setAsActive = true,
            daysMeals = mapOf(1 to day1Meals),
            gradualityConfigJson = config.toJsonString()
        )

        val applied = repository.applyGradualityStep(planId, lunchGraduality.groupKey)
        assertTrue(applied)

        val updatedMeals = repository.getMealsWithItemsForDay(planId, 1)
        val updatedBreakfastBread = updatedMeals.first { it.mealType == MealType.BREAKFAST }.items.first { it.name == "Pane" }
        val updatedLunchBread = updatedMeals.first { it.mealType == MealType.LUNCH }.items.first { it.name == "Pane" }

        assertEquals(60.0, updatedBreakfastBread.quantity, 0.001)
        assertEquals(110.0, updatedLunchBread.quantity, 0.001)
    }

    @Test
    fun `duplicatePlan with custom title and duplicatePlanFromSnapshot clone entire plan safely`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)

        val sourcePlanId = UUID.randomUUID().toString()
        val mealId = UUID.randomUUID().toString()
        val food = FoodItemModel(
            id = UUID.randomUUID().toString(),
            mealId = mealId,
            name = "Avena",
            brand = null,
            quantity = 70.0,
            unit = QuantityUnit.GRAMS,
            toDefrost = false,
            calories = 380.0,
            protein = 13.0,
            carbs = 66.0,
            fat = 7.0
        )
        val daysMeals = mapOf(
            1 to listOf(
                com.example.data.model.MealWithItems(
                    mealType = MealType.BREAKFAST,
                    dayOfWeek = 1,
                    mealId = mealId,
                    items = listOf(food)
                )
            )
        )

        repository.saveFullPlan(
            planId = sourcePlanId,
            title = "Piano Base",
            notes = "Note originali",
            setAsActive = true,
            daysMeals = daysMeals,
            gradualityConfigJson = null
        )

        val copiedId = repository.duplicatePlan(sourcePlanId, "Piano Estivo")
        assertTrue(copiedId.isNotBlank())
        val copiedPlan = repository.getPlanById(copiedId)
        assertNotNull(copiedPlan)
        assertEquals("Piano Estivo", copiedPlan?.title)
        assertFalse(copiedPlan?.isActive ?: true)
        assertEquals("Note originali", copiedPlan?.notes)
        val copiedMeals = repository.getMealsWithItemsForDay(copiedId, 1)
        assertEquals(70.0, copiedMeals.first { it.mealType == MealType.BREAKFAST }.items.first().quantity, 0.001)

        val snapshotCopyId = repository.duplicatePlanFromSnapshot(
            title = "Piano Snapshot",
            notes = "Modifica al volo",
            daysMeals = daysMeals,
            gradualityConfigJson = null
        )
        assertTrue(snapshotCopyId.isNotBlank())
        val snapshotPlan = repository.getPlanById(snapshotCopyId)
        assertEquals("Piano Snapshot", snapshotPlan?.title)
        assertFalse(snapshotPlan?.isActive ?: true)
        val snapshotMeals = repository.getMealsWithItemsForDay(snapshotCopyId, 1)
        assertEquals("Avena", snapshotMeals.first { it.mealType == MealType.BREAKFAST }.items.first().name)
    }

    @Test
    fun `showNutritionalData preference defaults true and persists toggle state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(com.example.ui.viewmodel.MealPlanPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        assertTrue(
            "Di default i dati nutrizionali devono essere visibili",
            com.example.ui.viewmodel.MealPlanPrefs.isShowNutritionalDataEnabled(context)
        )

        com.example.ui.viewmodel.MealPlanPrefs.setShowNutritionalDataEnabled(context, false)
        assertFalse(com.example.ui.viewmodel.MealPlanPrefs.isShowNutritionalDataEnabled(context))

        com.example.ui.viewmodel.MealPlanPrefs.setShowNutritionalDataEnabled(context, true)
        assertTrue(com.example.ui.viewmodel.MealPlanPrefs.isShowNutritionalDataEnabled(context))
    }

    @Test
    fun `plan editor swipe delete targets exact row after day switch and reorder`() {
        val day1FoodA = FoodItemModel(id = "d1-a", mealId = "m1", name = "Pollo", quantity = 150.0, unit = QuantityUnit.GRAMS)
        val day1FoodB = FoodItemModel(id = "d1-b", mealId = "m1", name = "Riso", quantity = 80.0, unit = QuantityUnit.GRAMS)
        val day2FoodX = FoodItemModel(id = "d2-x", mealId = "m2", name = "Salmone", quantity = 140.0, unit = QuantityUnit.GRAMS)
        val day2FoodY = FoodItemModel(id = "d2-y", mealId = "m2", name = "Patate", quantity = 200.0, unit = QuantityUnit.GRAMS)

        var activeDay by mutableIntStateOf(1)
        val daysMeals = mutableStateMapOf(
            1 to listOf(MealWithItems(MealType.LUNCH, 1, "m1", listOf(day1FoodA, day1FoodB))),
            2 to listOf(MealWithItems(MealType.LUNCH, 2, "m2", listOf(day2FoodX, day2FoodY)))
        )
        var lastDeleted: Triple<Int, MealType, FoodItemModel>? = null

        composeTestRule.setContent {
            val currentMeals = daysMeals[activeDay] ?: emptyList()
            LazyColumn {
                items(
                    items = currentMeals,
                    key = { meal -> "${activeDay}_${meal.mealType.name}" }
                ) { meal ->
                    ReorderableMealFoodList(
                        items = meal.items,
                        onReorder = { fromIdx, toIdx ->
                            val daySnapshot = daysMeals[activeDay] ?: emptyList()
                            val targetMeal = daySnapshot.first { it.mealType == meal.mealType }
                            val list = targetMeal.items.toMutableList()
                            val moved = list.removeAt(fromIdx)
                            list.add(toIdx, moved)
                            daysMeals[activeDay] = daySnapshot.map {
                                if (it.mealType == meal.mealType) it.copy(items = list) else it
                            }
                        },
                        onEdit = {},
                        onCopy = {},
                        onDelete = { foodItem ->
                            lastDeleted = Triple(activeDay, meal.mealType, foodItem)
                        }
                    )
                }
            }
        }

        // 1. Cambia al giorno 2 (Martedì) dopo che il giorno 1 è stato composto
        composeTestRule.runOnUiThread { activeDay = 2 }
        composeTestRule.waitForIdle()

        // 2. Riordina Salmone e Patate nel giorno 2 (sposta Patate in prima posizione)
        composeTestRule.onNodeWithTag("btn_move_up_d2-y").performClick()
        composeTestRule.waitForIdle()

        // 3. Swipe a sinistra su Patate (d2-y, ora prima riga del giorno 2) -> deve segnalare (2, LUNCH, d2-y)
        composeTestRule.onNodeWithTag("food_item_d2-y").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        assertNotNull("Lo swipe deve attivare la richiesta di eliminazione", lastDeleted)
        assertEquals(2, lastDeleted!!.first)
        assertEquals(MealType.LUNCH, lastDeleted!!.second)
        assertEquals("d2-y", lastDeleted!!.third.id)
        assertEquals("Patate", lastDeleted!!.third.name)
    }

    @Test
    fun `share shopping list excludes purchased items by default in text and json and allows toggling`() {
        val items = listOf(
            com.example.data.local.ShoppingListItemEntity(
                id = "s1",
                planId = "plan-1",
                name = "Petto di Pollo",
                quantity = 400.0,
                originalQuantity = 400.0,
                unit = QuantityUnit.GRAMS,
                isPurchased = true,
                category = "Carne e Pollo"
            ),
            com.example.data.local.ShoppingListItemEntity(
                id = "s2",
                planId = "plan-1",
                name = "Riso Basmati",
                quantity = 300.0,
                originalQuantity = 300.0,
                unit = QuantityUnit.GRAMS,
                isPurchased = false,
                category = "Pasta e Riso"
            ),
            com.example.data.local.ShoppingListItemEntity(
                id = "s3",
                planId = "plan-1",
                name = "Carta da forno",
                quantity = 1.0,
                originalQuantity = 1.0,
                unit = QuantityUnit.PIECES,
                isPurchased = true,
                isImportedSeparate = true
            )
        )

        // Verifica helper Testo e JSON con excludePurchased = true
        val excludedText = com.example.ui.screens.formatShoppingListForSharing(
            items = items,
            lang = com.example.data.model.AppLanguage.IT,
            excludePurchased = true
        )
        assertFalse(excludedText.contains("Petto di Pollo"))
        assertFalse(excludedText.contains("Carta da forno"))
        assertTrue(excludedText.contains("Riso Basmati"))

        val excludedJson = com.example.ui.viewmodel.formatShoppingListAsJson(items, excludePurchased = true)
        assertFalse(excludedJson.contains("Petto di Pollo"))
        assertFalse(excludedJson.contains("Carta da forno"))
        assertTrue(excludedJson.contains("Riso Basmati"))

        // Verifica messaggio quando tutti gli articoli risultano già presi
        val allPurchasedText = com.example.ui.screens.formatShoppingListForSharing(
            items = items.map { it.copy(isPurchased = true) },
            lang = com.example.data.model.AppLanguage.IT,
            excludePurchased = true
        )
        assertTrue(allPurchasedText.contains("già presi"))

        // Verifica UI del ShareShoppingListDialog: switch attivo di default, disattivabile per includere i presi
        var sharedPayload: String? = null
        composeTestRule.setContent {
            com.example.ui.screens.ShareShoppingListDialog(
                items = items,
                lang = com.example.data.model.AppLanguage.IT,
                buildJsonText = { exclude -> com.example.ui.viewmodel.formatShoppingListAsJson(items, exclude) },
                onShareSystem = { sharedPayload = it },
                onCopy = { sharedPayload = it },
                onDismiss = {}
            )
        }

        // Con switch ON (default) + formato JSON -> condivide solo Riso Basmati
        composeTestRule.onNodeWithTag("chip_share_json").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_copy_share_list").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(sharedPayload)
        assertTrue(sharedPayload!!.contains("Riso Basmati"))
        assertFalse(sharedPayload!!.contains("Petto di Pollo"))

        // Spegne lo switch -> include anche gli articoli già presi in JSON
        sharedPayload = null
        composeTestRule.onNodeWithTag("switch_share_exclude_purchased").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_confirm_share_list").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(sharedPayload)
        assertTrue(sharedPayload!!.contains("Riso Basmati"))
        assertTrue(sharedPayload!!.contains("Petto di Pollo"))
        assertTrue(sharedPayload!!.contains("Carta da forno"))
    }

    @Test
    fun `release notes match current BuildConfig versionCode with unique entries and valid AppUpdateHelper version`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val releases = com.example.data.model.AppReleaseNotesProvider.RELEASES

        assertTrue("RELEASES deve contenere almeno una versione", releases.isNotEmpty())
        assertEquals(
            "Ogni versione in AppReleaseNotesProvider deve avere un versionCode univoco",
            releases.size,
            releases.map { it.versionCode }.distinct().size
        )
        assertTrue(
            "AppReleaseNotesProvider deve includere le note per BuildConfig.VERSION_CODE (${BuildConfig.VERSION_CODE})",
            releases.any { it.versionCode == BuildConfig.VERSION_CODE }
        )

        val currentRelease = com.example.data.model.AppReleaseNotesProvider.getReleaseInfo(BuildConfig.VERSION_CODE)
        assertEquals(BuildConfig.VERSION_CODE, currentRelease.versionCode)
        assertEquals(BuildConfig.VERSION_NAME, currentRelease.versionName)
        assertTrue("Le novità IT della versione corrente non devono essere vuote", currentRelease.highlightsIt.isNotEmpty())
        assertTrue("Le novità EN della versione corrente non devono essere vuote", currentRelease.highlightsEn.isNotEmpty())

        assertTrue(com.example.util.AppUpdateHelper.getCurrentVersionCode(context) >= BuildConfig.VERSION_CODE)
        assertTrue(com.example.util.AppUpdateHelper.getCurrentVersionName(context).isNotBlank())
    }
}




