package com.example.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    ES("es", "Español"),
    FR("fr", "Français"),
    DE("de", "Deutsch"),
    PT("pt", "Português"),
    IT("it", "Italiano");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

data class PawStrings(
    val navHome: String,
    val navPets: String,
    val navCare: String,
    val navHealth: String,
    val navProfile: String,
    val goodMorning: String,
    val goodAfternoon: String,
    val goodEvening: String,
    val dailyProgress: String,
    val todaysTasks: String,
    val markDone: String,
    val markFed: String,
    val snooze: String,
    val skip: String,
    val allDoneMsg: String,
    val encourageMsg: String,
    val addPet: String,
    val vetDisclaimer: String,
    val askAiBuddy: String,
    val feedingTab: String,
    val groomingTab: String,
    val calendarTab: String,
    val suppliesTab: String,
    val vaccinesTab: String,
    val statsTab: String,
    val aiBuddyTab: String,
    val settingsTitle: String,
    val signOut: String
)

fun stringsFor(langCode: String): PawStrings = when (AppLanguage.fromCode(langCode)) {
    AppLanguage.ES -> PawStrings(
        navHome = "Inicio", navPets = "Mascotas", navCare = "Cuidado", navHealth = "Salud", navProfile = "Perfil",
        goodMorning = "Buenos días", goodAfternoon = "Buenas tardes", goodEvening = "Buenas noches",
        dailyProgress = "Progreso Diario", todaysTasks = "Tareas de Hoy",
        markDone = "Hecho", markFed = "Alimentado", snooze = "Posponer", skip = "Omitir",
        allDoneMsg = "¡Todo listo! A descansar.", encourageMsg = "¡Lo estás haciendo genial!",
        addPet = "Añadir Mascota",
        vetDisclaimer = "PawBloom ofrece información educativa general. Consulta siempre a un veterinario cualificado.",
        askAiBuddy = "Preguntar a IA Buddy",
        feedingTab = "Comida", groomingTab = "Higiene", calendarTab = "Calendario", suppliesTab = "Suministros",
        vaccinesTab = "Vacunas", statsTab = "Estadísticas", aiBuddyTab = "IA Buddy",
        settingsTitle = "Ajustes", signOut = "Cerrar sesión"
    )
    AppLanguage.FR -> PawStrings(
        navHome = "Accueil", navPets = "Animaux", navCare = "Soins", navHealth = "Santé", navProfile = "Profil",
        goodMorning = "Bonjour", goodAfternoon = "Bon après-midi", goodEvening = "Bonsoir",
        dailyProgress = "Progrès du Jour", todaysTasks = "Tâches du Jour",
        markDone = "Fait", markFed = "Nourri", snooze = "Reporter", skip = "Passer",
        allDoneMsg = "Tout est fait ! Beau travail.", encourageMsg = "Vous assurez pour votre compagnon !",
        addPet = "Ajouter un animal",
        vetDisclaimer = "PawBloom fournit des conseils généraux uniquement. Consultez un vétérinaire pour tout souci de santé.",
        askAiBuddy = "Demander à l'IA Buddy",
        feedingTab = "Repas", groomingTab = "Toilettage", calendarTab = "Calendrier", suppliesTab = "Fournitures",
        vaccinesTab = "Vaccins", statsTab = "Stats", aiBuddyTab = "IA Buddy",
        settingsTitle = "Paramètres", signOut = "Se déconnecter"
    )
    AppLanguage.DE -> PawStrings(
        navHome = "Start", navPets = "Tiere", navCare = "Pflege", navHealth = "Gesundheit", navProfile = "Profil",
        goodMorning = "Guten Morgen", goodAfternoon = "Guten Tag", goodEvening = "Guten Abend",
        dailyProgress = "Tagesfortschritt", todaysTasks = "Heutige Aufgaben",
        markDone = "Erledigt", markFed = "Gefüttert", snooze = "Später", skip = "Überspringen",
        allDoneMsg = "Alles erledigt! Schlafenszeit.", encourageMsg = "Du machst das großartig!",
        addPet = "Haustier hinzufügen",
        vetDisclaimer = "PawBloom bietet nur allgemeine Pflegeinfos. Wende dich bei medizinischen Fragen an einen Tierarzt.",
        askAiBuddy = "KI-Buddy fragen",
        feedingTab = "Futter", groomingTab = "Pflege", calendarTab = "Kalender", suppliesTab = "Vorrat",
        vaccinesTab = "Impfung", statsTab = "Statistik", aiBuddyTab = "KI-Buddy",
        settingsTitle = "Einstellungen", signOut = "Abmelden"
    )
    AppLanguage.PT -> PawStrings(
        navHome = "Início", navPets = "Pets", navCare = "Cuidados", navHealth = "Saúde", navProfile = "Perfil",
        goodMorning = "Bom dia", goodAfternoon = "Boa tarde", goodEvening = "Boa noite",
        dailyProgress = "Progresso Diário", todaysTasks = "Tarefas de Hoje",
        markDone = "Feito", markFed = "Alimentado", snooze = "Adiar", skip = "Pular",
        allDoneMsg = "Tudo pronto! Hora de descansar.", encourageMsg = "Você está arrasando!",
        addPet = "Adicionar Pet",
        vetDisclaimer = "O PawBloom oferece apenas informações educativas gerais. Consulte um veterinário qualificado.",
        askAiBuddy = "Perguntar ao IA Buddy",
        feedingTab = "Ração", groomingTab = "Higiene", calendarTab = "Agenda", suppliesTab = "Suprimentos",
        vaccinesTab = "Vacinas", statsTab = "Stats", aiBuddyTab = "IA Buddy",
        settingsTitle = "Ajustes", signOut = "Sair"
    )
    AppLanguage.IT -> PawStrings(
        navHome = "Home", navPets = "Animali", navCare = "Cura", navHealth = "Salute", navProfile = "Profilo",
        goodMorning = "Buongiorno", goodAfternoon = "Buon pomeriggio", goodEvening = "Buonasera",
        dailyProgress = "Progressi Giornalieri", todaysTasks = "Attività di Oggi",
        markDone = "Fatto", markFed = "Nutrito", snooze = "Posticipa", skip = "Salta",
        allDoneMsg = "Tutto fatto! Tempo di riposo.", encourageMsg = "Stai facendo un ottimo lavoro!",
        addPet = "Aggiungi animale",
        vetDisclaimer = "PawBloom offre solo consigli educativi generali. Consulta sempre un veterinario qualificato.",
        askAiBuddy = "Chiedi ad AI Buddy",
        feedingTab = "Pasti", groomingTab = "Toelettatura", calendarTab = "Calendario", suppliesTab = "Scorte",
        vaccinesTab = "Vaccini", statsTab = "Statistiche", aiBuddyTab = "AI Buddy",
        settingsTitle = "Impostazioni", signOut = "Esci"
    )
    AppLanguage.EN -> PawStrings(
        navHome = "Home", navPets = "My Pets", navCare = "Care", navHealth = "Health", navProfile = "Profile",
        goodMorning = "Good Morning", goodAfternoon = "Good Afternoon", goodEvening = "Good Evening",
        dailyProgress = "Daily Care Progress", todaysTasks = "Today's Tasks",
        markDone = "Mark Done", markFed = "Mark as Fed", snooze = "Snooze", skip = "Skip",
        allDoneMsg = "All tasks complete! Sweet naps ahead.", encourageMsg = "You're doing pawsome!",
        addPet = "Add Pet",
        vetDisclaimer = "PawBloom offers general educational reminders only — never a substitute for professional veterinary care.",
        askAiBuddy = "Ask AI Buddy",
        feedingTab = "Feeding", groomingTab = "Grooming", calendarTab = "Calendar", suppliesTab = "Supplies",
        vaccinesTab = "Vaccines", statsTab = "Stats", aiBuddyTab = "AI Buddy",
        settingsTitle = "Settings", signOut = "Sign Out"
    )
}

fun formatWeight(weightKg: Double, unit: String): String {
    if (weightKg <= 0.0) return "—"
    return if (unit == "imperial") {
        val lbs = weightKg * 2.20462
        String.format(Locale.getDefault(), "%.1f lb", lbs)
    } else {
        String.format(Locale.getDefault(), "%.1f kg", weightKg)
    }
}

fun weightToDisplayNumber(weightKg: Double, unit: String): Float =
    if (unit == "imperial") (weightKg * 2.20462).toFloat() else weightKg.toFloat()

fun inputWeightToKg(inputValue: Double, unit: String): Double =
    if (unit == "imperial") (inputValue / 2.20462 * 100.0).roundToInt() / 100.0 else inputValue

fun todayDateKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getDefault()
    return sdf.format(Date())
}

fun friendlyTodayLabel(langCode: String): String {
    val locale = Locale.forLanguageTag(langCode)
    val sdf = SimpleDateFormat("EEEE, MMM d", locale)
    sdf.timeZone = TimeZone.getDefault()
    return sdf.format(Date())
}

fun greetingPrefix(strings: PawStrings): String {
    val sdf = SimpleDateFormat("H", Locale.US)
    sdf.timeZone = TimeZone.getDefault()
    val hour = sdf.format(Date()).toIntOrNull() ?: 9
    return when {
        hour < 12 -> strings.goodMorning
        hour < 17 -> strings.goodAfternoon
        else -> strings.goodEvening
    }
}
