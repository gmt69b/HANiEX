package com.yenaly.han1meviewer.extensions

import android.content.Context
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp

/** Card grid settings, stored per extension. New installs get the defaults. */
data class CardLayout(val columns: Int = 0, val width: Int = 140, val height: Int = 0) {
    val cells: GridCells get() = if (columns > 0) GridCells.Fixed(columns) else GridCells.Adaptive(width.dp)

    fun save(context: Context, key: String) = prefs(context).edit()
        .putInt("$key.columns", columns).putInt("$key.width", width).putInt("$key.height", height).apply()

    companion object {
        private fun prefs(context: Context) = context.getSharedPreferences("extension_layout", 0)

        fun load(context: Context, key: String) = prefs(context).let {
            CardLayout(it.getInt("$key.columns", 0), it.getInt("$key.width", 140), it.getInt("$key.height", 0))
        }
    }
}
