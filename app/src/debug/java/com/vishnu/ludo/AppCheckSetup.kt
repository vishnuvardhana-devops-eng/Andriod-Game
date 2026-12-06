package com.vishnu.ludo

import android.app.Application
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/** Debug builds print a debug token in Logcat; add it in the Firebase console (App Check → Manage debug tokens). */
fun installAppCheck(app: Application) {
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
