package id.sunna.app

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/** Debug builds: prints a debug token to logcat; add it in Firebase console > App Check > Manage debug tokens. */
object AppCheckSetup {
    fun install() = Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())

    /** This phone's debug token, so testers can send it in for registration. Same store the debug provider uses. */
    fun testerToken(context: Context): String? = runCatching {
        val name = "com.google.firebase.appcheck.debug.store." + FirebaseApp.getInstance().persistenceKey
        context.getSharedPreferences(name, Context.MODE_PRIVATE).getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
    }.getOrNull()
}
