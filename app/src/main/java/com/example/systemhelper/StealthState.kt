package com.example.systemhelper

object StealthState {
    @Volatile
    var isDecoyActive: Boolean = true

    @Volatile
    var pendingIgAlerts: Int = 0
}
