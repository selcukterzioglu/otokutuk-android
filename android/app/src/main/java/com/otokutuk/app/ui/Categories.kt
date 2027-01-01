package com.otokutuk.app.ui

import androidx.compose.ui.graphics.Color
import com.otokutuk.app.R

enum class Category(val id: String, val label: String, val short: String, val icon: Int) {
    FUEL("fuel", "Yakıt", "Yakıt", R.drawable.ic_fuel),
    MAINTENANCE("maintenance", "Bakım", "Bakım", R.drawable.ic_calendar_check),
    REPAIR("repair", "Tamir", "Tamir", R.drawable.ic_wrench),
    FAULT("fault", "Arıza", "Arıza", R.drawable.ic_triangle_alert),
    PART("part", "Parça Değişimi", "Parça", R.drawable.ic_cog),
    TIRE("tire", "Lastik Değişimi", "Lastik", R.drawable.ic_tire),
    ACCIDENT("accident", "Kaza / Hasar", "Kaza", R.drawable.ic_shield_alert);

    fun color(p: Palette): Color = when (this) {
        FUEL -> p.info
        MAINTENANCE -> p.success
        REPAIR -> p.warning
        PART -> p.purple
        TIRE -> p.accent
        FAULT -> p.danger
        ACCIDENT -> p.accident
    }

    fun soft(p: Palette): Color = when (this) {
        FUEL -> p.infoSoft
        MAINTENANCE -> p.successSoft
        REPAIR -> p.warningSoft
        PART -> p.purpleSoft
        TIRE -> p.accentSoft
        FAULT -> p.dangerSoft
        ACCIDENT -> p.accidentSoft
    }

    companion object {
        /** What the user can add. Faults are now entered as the cause of a part change; old fault records stay readable. */
        val choosable = entries.filter { it != FAULT }

        fun of(id: String) = entries.firstOrNull { it.id == id } ?: REPAIR
    }
}
