package com.example.systemhelper

import android.content.Context

object StealthState {
    @Volatile
    var isDecoyActive: Boolean = true

    @Volatile
    var pendingIgAlerts: Int = 0

    fun isValidPin(pin: String): Boolean = PIN_PATTERN.matches(pin)

    fun arePinsConfigured(context: Context): Boolean {
        val preferences = preferences(context)
        val realPin = preferences.getString(KEY_REAL_PIN, null)
        val decoyPin = preferences.getString(KEY_DECOY_PIN, null)
        return realPin.isValidStoredPin() && decoyPin.isValidStoredPin() && realPin != decoyPin
    }

    fun savePins(context: Context, realPin: String, decoyPin: String) {
        require(realPin.isValidStoredPin() && decoyPin.isValidStoredPin() && realPin != decoyPin) {

            "PINs must be distinct four-digit numbers"
        }
        preferences(context).edit()
            .putString(KEY_REAL_PIN, realPin)
            .putString(KEY_DECOY_PIN, decoyPin)
            .apply()
    }

    fun isRealPin(context: Context, pin: String): Boolean =
        pin == preferences(context).getString(KEY_REAL_PIN, null)

    fun isDecoyPin(context: Context, pin: String): Boolean =
        pin == preferences(context).getString(KEY_DECOY_PIN, null)

    fun getSilencedPackages(context: Context): Set<String> =
        preferences(context).getStringSet(KEY_SILENCED_PACKAGES, DEFAULT_SILENCED_PACKAGES)
            ?.toSet()
            ?: DEFAULT_SILENCED_PACKAGES

    fun setSilencedPackages(context: Context, packages: Set<String>) {
        preferences(context).edit()
            .putStringSet(KEY_SILENCED_PACKAGES, packages.toSet())
            .apply()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private fun String?.isValidStoredPin(): Boolean =
        this != null && isValidPin(this)

    private const val PREFERENCES_NAME = "decoy_pin_preferences"
    private const val KEY_REAL_PIN = "real_unlock_pin"
    private const val KEY_DECOY_PIN = "stealth_decoy_pin"
    private const val KEY_SILENCED_PACKAGES = "silenced_packages"
    private val DEFAULT_SILENCED_PACKAGES = setOf("com.instagram.android")
    private val PIN_PATTERN = Regex("[0-9]{4}")
}
