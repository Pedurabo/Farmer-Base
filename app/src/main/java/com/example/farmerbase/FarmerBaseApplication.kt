package com.example.farmerbase

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck

/**
 * Custom Application class for FarmerBase.
 * Handles Firebase initialization and App Check configuration.
 */
class FarmerBaseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        
        // 1. Initialize Firebase
        FirebaseApp.initializeApp(this)

        // 2. Configure App Check
        // We use the Debug provider for development to allow emulators and test devices to bypass checks.
        // In a production environment, you would use PlayIntegrityAppCheckProviderFactory.
        val appCheck = FirebaseAppCheck.getInstance()
        val factory = if (BuildConfig.DEBUG) {
            DebugAppCheckProviderFactory.getInstance()
        } else {
            PlayIntegrityAppCheckProviderFactory.getInstance()
        }

        appCheck.installAppCheckProviderFactory(factory)
    }
}
