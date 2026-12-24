package com.example.moneva.core.network

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Mengirim sinyal refresh lintas layar setiap kali data keuangan (sumber uang, transaksi, transfer)
 * berhasil ditambah, diubah, atau dihapus.
 */
class DataRefreshBus {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun notifyDataChanged() {
        _events.tryEmit(Unit)
    }
}
