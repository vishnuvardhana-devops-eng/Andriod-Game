package com.vishnu.ludo

import android.app.Application
import com.google.firebase.FirebaseApp

class LudoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.HAS_FIREBASE) {
            runCatching {
                FirebaseApp.initializeApp(this)
                // App Check lets the Firebase console reject requests that don't come from this genuine app.
                // Turn on enforcement there (App Check → Realtime Database) once Play Integrity is set up.
                installAppCheck(this)
            }
        }
        Track.init(this)
    }
}
