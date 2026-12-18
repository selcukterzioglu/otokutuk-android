package com.otokutuk.app.ui

import androidx.compose.ui.graphics.Color
import com.otokutuk.app.R

enum class Category(val id: String, val label: String, val short: String, val icon: Int) {
    FUEL("fuel", "Yakıt", "Yakıt", R.drawable.ic_fuel),
    MAINTENANCE("maintenance", "Bakım", "Bakım", R.drawable.ic_calendar_check),
    REPAIR("repair", "Tamir", "Tamir", R.drawable.ic_wrench),
    FAULT("fault", "Arıza", "Arıza", R.drawable.ic_triangle_alert),
    PART("part", "Değişen Parça", "Parça", R.drawable.ic_cog),
    ACCIDENT("accident", "Kaza / Hasar", "Kaza", R.drawable.ic_shield_alert);

    fun color(p: Palette): Color = when (this) {
        FUEL -> p.info
        MAINTENANCE -> p.success
        REPAIR -> p.warning
        PART -> p.purple
        FAULT -> p.danger
        ACCIDENT -> p.accident
    }

    fun soft(p: Palette): Color = when (this) {
        FUEL -> p.infoSoft
        MAINTENANCE -> p.successSoft
        REPAIR -> p.warningSoft
        PART -> p.purpleSoft
        FAULT -> p.dangerSoft
        ACCIDENT -> p.accidentSoft
    }

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id } ?: REPAIR
    }
}
