package ru.moistranicy.app.data.reader

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

/** Накопленное время чтения для достижений. */
object ReadingStats {
    private lateinit var sp: SharedPreferences
    var nightSeconds by mutableLongStateOf(0L)
        private set
    var totalSeconds by mutableLongStateOf(0L)
        private set

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.getSharedPreferences("reading_stats", Context.MODE_PRIVATE)
        nightSeconds = sp.getLong("nightSeconds", 0L)
        totalSeconds = sp.getLong("totalSeconds", 0L)
    }

    fun add(seconds: Long, hour: Int) {
        if (seconds <= 0L) return
        totalSeconds += seconds
        if (hour >= 22 || hour < 6) nightSeconds += seconds
        if (::sp.isInitialized) {
            sp.edit().putLong("nightSeconds", nightSeconds).putLong("totalSeconds", totalSeconds).apply()
        }
    }
}
