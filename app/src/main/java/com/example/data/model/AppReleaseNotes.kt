package com.example.data.model

data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseDate: String,
    val highlightsIt: List<String>,
    val highlightsEn: List<String>
) {
    fun getLocalizedHighlights(lang: AppLanguage): List<String> {
        return if (lang == AppLanguage.IT) highlightsIt else highlightsEn
    }
}

object AppReleaseNotesProvider {

    val RELEASES: List<ReleaseInfo> = listOf(
        ReleaseInfo(
            versionCode = 17,
            versionName = "17.0",
            releaseDate = "Dicembre 2026",
            highlightsIt = listOf(
                "Copia completa di un intero piano nutrizionale con nome personalizzabile sia dalle card sia dall'editor",
                "Nuova configurazione della gradualità per singolo pasto con accordion Pasto → Categoria chiusi all'avvio e ricerca con espansione automatica",
                "Interruttore unico nelle Impostazioni per mostrare o nascondere tutti i dati nutrizionali in lista pasti e piani alimentari",
                "Condivisione lista della spesa con esclusione automatica degli articoli già presi (testo e JSON) tramite selettore dedicato",
                "Icona di importazione nella lista della spesa ridimensionata e allineata alle altre azioni",
                "Risolta l'eliminazione delle righe nell'editor del piano tra giorni diversi e dopo il riordino degli alimenti"
            ),
            highlightsEn = listOf(
                "Copy an entire nutritional plan with a customizable name from both plan cards and the plan editor",
                "Per-meal graduality setup with nested Meal → Category accordions closed on startup and auto-expanding search",
                "Single Settings toggle to show or hide all nutritional data across meal list and meal plans",
                "Shopping list sharing excludes already purchased items in both text and JSON formats with a dialog toggle",
                "Resized and aligned shopping list import icon in the top header bar",
                "Fixed food row deletion in the plan editor across day switches and item reordering"
            )
        ),
        ReleaseInfo(
            versionCode = 16,
            versionName = "16.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Importazione guidata della lista spesa da Excel (.xlsx), Fogli (.csv/.tsv), Keep/Note (.txt o testo) con tabella di anteprima",
                "Doppia modalità di importazione: Unione con evidenziazione arancione su alimenti comuni e nuove righe in Extra, oppure sezione separata 'Importazione' sotto Extra",
                "Eliminazione rapida dell'intera lista importata nella sezione dedicata",
                "Ripristino completo della lista della spesa: ripristina quantità originali ed elimina le aggiunte dell'unione",
                "Nuovi toggle switch con didascalia 'g' e 'pz' visibili sia nel cursore che nella traccia per scegliere l'unità (Extra, Piani e versione compatta in Importazione)",
                "Riepilogo settimanale totale di Kcal, Proteine, Carboidrati e Grassi sulle card dei piani in 'I Miei Piani' e 'Lista Pasti'"
            ),
            highlightsEn = listOf(
                "Guided shopping list import from Excel (.xlsx), Sheets (.csv/.tsv), and Keep/Notes (.txt or pasted text) with preview table",
                "Dual import modes: Merge highlighting imported quantities in orange on common items and full orange rows for new Extra items, or a separate 'Imported' section below Extra",
                "Quick one-tap deletion of the entire separate imported list",
                "Complete shopping list Reset restores original/pantry quantities and removes merged Extra additions",
                "New toggle switches showing 'g' and 'pcs' inside both the thumb and track across Extra, Meal Plans, and a compact version in the Import preview table",
                "Weekly total Kcal, Protein, Carbs, and Fat displayed on meal plan cards in both 'My Plans' and 'Meal List'"
            )
        ),
        ReleaseInfo(
            versionCode = 15,
            versionName = "15.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Barra di selezione dei giorni bloccata in alto durante lo scorrimento in Modifica Piano",
                "Barra di selezione dei giorni bloccata in alto durante lo scorrimento nella Lista Pasti",
                "Scorrimento fluido delle schede del piano, delle azioni giornaliere e del riepilogo calorie"
            ),
            highlightsEn = listOf(
                "Sticky day selector bar locked at the top while scrolling in Plan Editor",
                "Sticky day selector bar locked at the top while scrolling in Meal List",
                "Smooth scrolling for plan details, daily actions, and calorie summary cards"
            )
        ),
        ReleaseInfo(
            versionCode = 14,
            versionName = "14.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Aggiornamento della modalità di notifica degli aggiornamenti (finestra con versione, tasto Aggiorna e Chiudi)",
                "Nuovo dialogo modale con le novità introdotte visualizzato al primo avvio della nuova versione",
                "Ottimizzazioni generali e miglioramenti di compatibilità per la pubblicazione su Google Play"
            ),
            highlightsEn = listOf(
                "Updated in-app update notification (clean modal with version, Update and Close buttons)",
                "New dedicated What's New modal dialog presented on first launch of newly installed version",
                "General optimizations and Google Play publishing compatibility improvements"
            )
        ),
        ReleaseInfo(
            versionCode = 13,
            versionName = "13.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Nuova gestione temporale della gradualità a step con salvataggio delle date e pesi da minimo a massimo",
                "Confronto dinamico e allineamento trasparente tra peso reale nel piano e pianificazione teorica",
                "Possibilità di eliminare completamente la configurazione di gradualità da un piano",
                "Campo dedicato per impostare e modificare il peso iniziale minimo di ciascun alimento",
                "Miglioramento dell'esperienza di aggiornamento e visualizzazione delle novità di versione"
            ),
            highlightsEn = listOf(
                "New step-based temporal graduality schedule from minimum to maximum target",
                "Dynamic comparison and seamless alignment between actual meal plan weights and planned schedule",
                "Ability to completely delete graduality configuration from a meal plan",
                "Dedicated field to set and edit the initial minimum weight for each food",
                "Improved app update workflow and what's new onboarding experience"
            )
        ),
        ReleaseInfo(
            versionCode = 12,
            versionName = "12.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Controllo automatico degli aggiornamenti all'avvio dell'app con panoramica delle novità",
                "Scorrimento automatico e mantenimento del focus sul pasto corrente dopo l'inserimento di un alimento",
                "Ottimizzazione grafica dell'editor dei piani con rimozione della barra superiore duplicata",
                "Schermata 'I miei piani' più pulita e diretta, senza card informative ingombranti",
                "Ottimizzazione delle dimensioni dell'app e velocizzazione dei caricamenti"
            ),
            highlightsEn = listOf(
                "Automatic update checks on startup with release highlights dialog",
                "Automatic focus and smooth scroll to active meal after adding food",
                "Streamlined plan editor removing duplicate top app bar",
                "Cleaned up plans screen without banner cards",
                "Optimized app bundle size and faster launch responsiveness"
            )
        ),
        ReleaseInfo(
            versionCode = 11,
            versionName = "11.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Controllo automatico degli aggiornamenti all'avvio dell'app con panoramica delle novità",
                "Scorrimento automatico e mantenimento del focus sul pasto corrente dopo l'inserimento di un alimento",
                "Ottimizzazione visiva dell'editor dei piani: rimossa la barra superiore duplicata per offrire maggiore spazio di lavoro",
                "Schermata 'I miei piani' più pulita e diretta, senza card informative ingombranti",
                "Miglioramenti alle prestazioni generali e alla reattività del database"
            ),
            highlightsEn = listOf(
                "Automatic check for updates on app launch with what's new highlights",
                "Automatic smooth scroll and focus retention on active meal after adding a food item",
                "Visual optimization of plan editor: removed duplicate top bar for a cleaner workspace",
                "Streamlined 'My Plans' screen without introductory banner cards",
                "General performance and database responsiveness improvements"
            )
        ),
        ReleaseInfo(
            versionCode = 10,
            versionName = "10.0",
            releaseDate = "Novembre 2026",
            highlightsIt = listOf(
                "Miglioramenti alla navigazione e rimozione della barra superiore in fase di modifica piano",
                "Ottimizzazione del riposizionamento nei pasti settimanali",
                "Raffinamento della visualizzazione delle categorie di alimenti"
            ),
            highlightsEn = listOf(
                "Navigation improvements and removed top bar during plan editing",
                "Optimized repositioning across weekly meals",
                "Refined food category visualization"
            )
        ),
        ReleaseInfo(
            versionCode = 9,
            versionName = "9.0",
            releaseDate = "Ottobre 2026",
            highlightsIt = listOf(
                "Duplicazione rapida ed eliminazione sicura dei piani tramite gesture di swipe",
                "Miglioramenti alla lista della spesa aggregata per corsie di supermercato",
                "Promemoria di scongelamento intelligente con notifiche di allarme"
            ),
            highlightsEn = listOf(
                "Fast duplication and safe deletion of meal plans via swipe gestures",
                "Enhanced shopping list aggregated by supermarket aisles",
                "Smart defrost reminders with background alarm notifications"
            )
        )
    )

    fun getLatestRelease(): ReleaseInfo = RELEASES.first()

    fun getReleaseInfo(versionCode: Int): ReleaseInfo {
        return RELEASES.firstOrNull { it.versionCode == versionCode }
            ?: if (versionCode > (RELEASES.firstOrNull()?.versionCode ?: 0)) {
                val resolvedName = if (versionCode == com.example.BuildConfig.VERSION_CODE) {
                    com.example.BuildConfig.VERSION_NAME
                } else {
                    "$versionCode.0"
                }
                // Nuova versione futura non ancora inserita nel codice: mostra l'ultima nota disponibile
                getLatestRelease().copy(
                    versionCode = versionCode,
                    versionName = resolvedName
                )
            } else {
                getLatestRelease()
            }
    }
}
