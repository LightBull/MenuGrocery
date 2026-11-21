package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MealPlanDatabase
import com.example.data.model.QuantityUnit
import com.example.data.repository.MealPlanRepository
import com.example.util.ExternalShoppingListParser
import com.example.util.ParsedShoppingImportItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExternalImportAndMacrosTest {

    @Before
    fun setUp() = runBlocking(kotlinx.coroutines.Dispatchers.IO) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        db.clearAllTables()
    }

    @Test
    fun `parser separates food name quantity and unit from Keep text and CSV`() {
        val keepText = """
            - [ ] Petto di pollo 500 g
            - [x] Uova x6
            • Olio extravergine 1,5 kg
            Banane (4 pz)
            Sale marino
        """.trimIndent()

        val textItems = ExternalShoppingListParser.parseRawText(keepText)
        assertEquals(5, textItems.size)

        assertEquals("Petto di pollo", textItems[0].name)
        assertEquals(500.0, textItems[0].quantity, 0.01)
        assertEquals(QuantityUnit.GRAMS, textItems[0].unit)

        assertEquals("Uova", textItems[1].name)
        assertEquals(6.0, textItems[1].quantity, 0.01)
        assertEquals(QuantityUnit.PIECES, textItems[1].unit)

        assertEquals("Olio extravergine", textItems[2].name)
        assertEquals(1500.0, textItems[2].quantity, 0.01)
        assertEquals(QuantityUnit.GRAMS, textItems[2].unit)

        assertEquals("Banane", textItems[3].name)
        assertEquals(4.0, textItems[3].quantity, 0.01)
        assertEquals(QuantityUnit.PIECES, textItems[3].unit)

        assertEquals("Sale marino", textItems[4].name)
        assertEquals(1.0, textItems[4].quantity, 0.01)
        assertEquals(QuantityUnit.PIECES, textItems[4].unit)

        val csvText = """
            Alimento;Quantità;Unità
            Riso Basmati;350;g
            Yogurt Greco;2;pz
        """.trimIndent()
        val csvItems = ExternalShoppingListParser.parseRawText(csvText, "csv")
        assertEquals(2, csvItems.size)
        assertEquals("Riso Basmati", csvItems[0].name)
        assertEquals(350.0, csvItems[0].quantity, 0.01)
        assertEquals(QuantityUnit.GRAMS, csvItems[0].unit)
        assertEquals("Yogurt Greco", csvItems[1].name)
        assertEquals(2.0, csvItems[1].quantity, 0.01)
        assertEquals(QuantityUnit.PIECES, csvItems[1].unit)
    }

    @Test
    fun `parser reads xlsx archive with sharedStrings and sheet1`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val xlsxFile = File(context.cacheDir, "test_spesa.xlsx")
        ZipOutputStream(FileOutputStream(xlsxFile)).use { zos ->
            zos.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zos.write(
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="5" uniqueCount="5">
                  <si><t>Alimento</t></si>
                  <si><t>Quantità</t></si>
                  <si><t>Unità</t></si>
                  <si><t>Salmone</t></si>
                  <si><t>g</t></si>
                </sst>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zos.write(
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                    <row r="1">
                      <c r="A1" t="s"><v>0</v></c>
                      <c r="B1" t="s"><v>1</v></c>
                      <c r="C1" t="s"><v>2</v></c>
                    </row>
                    <row r="2">
                      <c r="A2" t="s"><v>3</v></c>
                      <c r="B2"><v>400</v></c>
                      <c r="C2" t="s"><v>4</v></c>
                    </row>
                    <row r="3">
                      <c r="A3" t="inlineStr"><is><t>Mele</t></is></c>
                      <c r="B3"><v>5</v></c>
                      <c r="C3" t="inlineStr"><is><t>pz</t></is></c>
                    </row>
                  </sheetData>
                </worksheet>
                """.trimIndent().toByteArray(Charsets.UTF_8)
            )
            zos.closeEntry()
        }

        val result = ExternalShoppingListParser.parseFromUri(context, Uri.fromFile(xlsxFile))
        assertNull(result.errorCode)
        assertEquals(2, result.items.size)
        assertEquals("Salmone", result.items[0].name)
        assertEquals(400.0, result.items[0].quantity, 0.01)
        assertEquals(QuantityUnit.GRAMS, result.items[0].unit)
        assertEquals("Mele", result.items[1].name)
        assertEquals(5.0, result.items[1].quantity, 0.01)
        assertEquals(QuantityUnit.PIECES, result.items[1].unit)
    }

    @Test
    fun `merge mode keeps original quantity, flags new Extra items in orange, and Reset removes merged Extra items`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)
        repository.initializeDefaultDataIfNeeded()

        // Aggiungi prima un Extra manuale dell'utente che deve sopravvivere al Ripristina
        repository.addManualExtra("Carta Igienica Manuale", 4.0, QuantityUnit.PIECES)

        val initialItems = db.shoppingListDao().getAllItemsSync()
        val commonItem = initialItems.first { !it.isManualExtra }
        val originalQtyBefore = commonItem.quantity

        val imported = listOf(
            ParsedShoppingImportItem(name = commonItem.name.lowercase(), quantity = 250.0, unit = QuantityUnit.GRAMS),
            ParsedShoppingImportItem(name = "Detersivo Lavatrice Test", quantity = 2.0, unit = QuantityUnit.PIECES)
        )

        val (matched, added) = repository.importExternalShoppingList(imported, mergeWithExisting = true)
        assertEquals(1, matched)
        assertEquals(1, added)

        val afterItems = db.shoppingListDao().getAllItemsSync()
        val updatedCommon = afterItems.first { it.id == commonItem.id }
        assertEquals(originalQtyBefore, updatedCommon.quantity, 0.01)
        assertEquals(250.0, updatedCommon.importedQuantity, 0.01)
        assertEquals(QuantityUnit.GRAMS.name, updatedCommon.importedUnit)
        assertFalse(updatedCommon.isImportedMergedExtra)

        val addedExtra = afterItems.firstOrNull { it.name == "Detersivo Lavatrice Test" }
        assertNotNull(addedExtra)
        assertTrue(addedExtra!!.isManualExtra)
        assertFalse(addedExtra.isImportedSeparate)
        assertTrue(addedExtra.isImportedMergedExtra)
        assertEquals(2.0, addedExtra.quantity, 0.01)

        // Seconda unione sullo stesso articolo Extra da importazione: aggrega quantità mantenendo isImportedMergedExtra
        val secondImported = listOf(
            ParsedShoppingImportItem(name = "Detersivo Lavatrice Test", quantity = 3.0, unit = QuantityUnit.PIECES)
        )
        repository.importExternalShoppingList(secondImported, mergeWithExisting = true)
        val aggregatedExtra = db.shoppingListDao().getItemByIdSync(addedExtra.id)
        assertNotNull(aggregatedExtra)
        assertTrue(aggregatedExtra!!.isImportedMergedExtra)
        assertEquals(0.0, aggregatedExtra.importedQuantity, 0.01)
        assertEquals(5.0, aggregatedExtra.quantity, 0.01)

        // Ripristina deve eliminare del tutto gli Extra aggiunti dall'unione, azzerare importedQuantity sui comuni
        // e mantenere intatto l'Extra manuale dell'utente
        repository.resetShoppingListPurchasedStatus()
        val afterResetItems = db.shoppingListDao().getAllItemsSync()
        assertNull(afterResetItems.firstOrNull { it.name == "Detersivo Lavatrice Test" })
        val commonAfterReset = afterResetItems.first { it.id == commonItem.id }
        assertEquals(0.0, commonAfterReset.importedQuantity, 0.01)
        assertEquals("", commonAfterReset.importedUnit)
        val manualExtraAfterReset = afterResetItems.firstOrNull { it.name == "Carta Igienica Manuale" }
        assertNotNull(manualExtraAfterReset)
        assertFalse(manualExtraAfterReset!!.isImportedMergedExtra)
    }

    @Test
    fun `separate mode puts items in Importazione without days and supports full delete and full quantity reset`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MealPlanDatabase.getDatabase(context)
        val repository = MealPlanRepository(db, context)
        repository.initializeDefaultDataIfNeeded()

        val imported = listOf(
            ParsedShoppingImportItem(name = "Caffè Macinato", quantity = 500.0, unit = QuantityUnit.GRAMS),
            ParsedShoppingImportItem(name = "Carta Forno", quantity = 1.0, unit = QuantityUnit.PIECES)
        )
        val (_, added) = repository.importExternalShoppingList(imported, mergeWithExisting = false)
        assertEquals(2, added)

        val itemsAfterSeparate = db.shoppingListDao().getAllItemsSync()
        val separateItems = itemsAfterSeparate.filter { it.isImportedSeparate }
        assertEquals(2, separateItems.size)
        assertTrue(separateItems.all { it.sourceDays.isEmpty() && !it.isManualExtra })

        // Modifica quantità di un articolo interno e di dispensa + acquista
        val planItem = itemsAfterSeparate.first { !it.isManualExtra && !it.isImportedSeparate }
        repository.updateShoppingItemQuantities(planItem.id, actualQuantity = 10.0, pantryQuantity = 40.0)
        repository.toggleItemPurchased(planItem.copy(quantity = 10.0, pantryQuantity = 40.0))

        // Verifica che Ripristina riporti quantità originali, dispensa a 0 e isPurchased = false
        repository.resetShoppingListPurchasedStatus()
        val resetItem = db.shoppingListDao().getItemByIdSync(planItem.id)!!
        assertFalse(resetItem.isPurchased)
        assertEquals(resetItem.originalQuantity, resetItem.quantity, 0.01)
        assertEquals(0.0, resetItem.pantryQuantity, 0.01)
        assertEquals(0.0, resetItem.importedQuantity, 0.01)

        // Verifica che la rigenerazione della lista dal piano attivo preservi la sezione separata
        repository.generateShoppingListFromActivePlan(listOf(1, 2, 3, 4, 5, 6, 7), preserveManualExtras = true)
        assertEquals(2, db.shoppingListDao().getAllItemsSync().count { it.isImportedSeparate })

        // Elimina l'intera lista importata separatamente
        repository.clearImportedSeparateItems()
        assertEquals(0, db.shoppingListDao().getAllItemsSync().count { it.isImportedSeparate })
    }
}
