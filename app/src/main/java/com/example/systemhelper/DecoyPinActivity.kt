package com.example.systemhelper

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class DecoyPinActivity : AppCompatActivity() {
    private lateinit var setupContainer: LinearLayout
    private lateinit var loginContainer: LinearLayout
    private lateinit var realPinInput: EditText
    private lateinit var decoyPinInput: EditText
    private lateinit var pinInput: EditText
    private lateinit var pinPrompt: TextView
    private lateinit var unlockBtn: Button
    private lateinit var silencedAppsBtn: Button

    private val setupBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        setContentView(R.layout.activity_decoy_pin)

        setupContainer = findViewById(R.id.setupContainer)
        loginContainer = findViewById(R.id.loginContainer)
        realPinInput = findViewById(R.id.realPinInput)
        decoyPinInput = findViewById(R.id.decoyPinInput)
        pinInput = findViewById(R.id.pinInput)
        pinPrompt = findViewById(R.id.pinPrompt)
        unlockBtn = findViewById(R.id.unlockBtn)
        silencedAppsBtn = findViewById(R.id.silencedAppsBtn)
        onBackPressedDispatcher.addCallback(this, setupBackCallback)

        showSetup = !StealthState.arePinsConfigured(this)
        updateScreen()

        unlockBtn.setOnClickListener {
            if (showSetup) savePins()
            else unlockWithPin()
        }
        silencedAppsBtn.setOnClickListener { showSilencedAppsDialog() }
    }

    private var showSetup = false

    private fun updateScreen() {
        setupContainer.visibility = if (showSetup) LinearLayout.VISIBLE else LinearLayout.GONE
        loginContainer.visibility = if (showSetup) LinearLayout.GONE else LinearLayout.VISIBLE
        setupBackCallback.isEnabled = showSetup
        pinPrompt.text = if (showSetup) {
            "Set a real unlock PIN and a distinct stealth PIN"
        } else {
            "Enter PIN"
        }
        unlockBtn.text = if (showSetup) "Save PINs" else "Unlock"
    }

    private fun savePins() {
        val realPin = realPinInput.text.toString()
        val decoyPin = decoyPinInput.text.toString()
        if (!StealthState.isValidPin(realPin) || !StealthState.isValidPin(decoyPin)) {
            Toast.makeText(this, "Both PINs must be four digits", Toast.LENGTH_SHORT).show()
            return
        }
        if (realPin == decoyPin) {
            Toast.makeText(this, "PINs must be different", Toast.LENGTH_SHORT).show()
            return
        }

        StealthState.savePins(this, realPin, decoyPin)
        showSetup = false
        updateScreen()
    }

    private fun showSilencedAppsDialog() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcherIntent, 0)
            .asSequence()
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { (packageName, _) -> packageName != this.packageName }
            .distinctBy { (packageName, _) -> packageName }
            .sortedBy { (_, label) -> label.lowercase() }
            .toList()

        val selectedPackages = StealthState.getSilencedPackages(this).toMutableSet()
        val checkedItems = BooleanArray(apps.size) { index ->
            apps[index].first in selectedPackages
        }

        AlertDialog.Builder(this)
            .setTitle("Choose apps to silence")
            .setMultiChoiceItems(
                apps.map { it.second }.toTypedArray(),
                checkedItems
            ) { _, which, isChecked ->
                val packageName = apps[which].first
                if (isChecked) selectedPackages.add(packageName)
                else selectedPackages.remove(packageName)
            }
            .setPositiveButton("Done") { _, _ ->
                StealthState.setSilencedPackages(this, selectedPackages)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun unlockWithPin() {
        val enteredPin = pinInput.text.toString()
        when {
            StealthState.isDecoyPin(this, enteredPin) -> {
                StealthState.isDecoyActive = true
                finish()
            }
            StealthState.isRealPin(this, enteredPin) -> {
                StealthState.isDecoyActive = false
                dismissSystemKeyguard()
            }
            else -> {
                pinInput.text.clear()
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun dismissSystemKeyguard() {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    finish()
                }

                override fun onDismissCancelled() {
                    finish()
                }

                override fun onDismissError() {
                    finish()
                }
            })
        } else {
            finish()
        }
    }
}
