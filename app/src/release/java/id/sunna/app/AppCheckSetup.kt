package id.sunna.app

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** Release builds: only genuine installs from Google Play can call the AI. */
object AppCheckSetup {
    fun install() = Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())

    /** Only debug builds have one. */
    @Suppress("UNUSED_PARAMETER")
    fun testerToken(context: Context): String? = null
}
