package id.sunna.app

import android.app.Application
import com.google.firebase.FirebaseApp

class SunnaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Firebase only exists when the build had google-services.json.
        if (FirebaseApp.getApps(this).isNotEmpty()) AppCheckSetup.install()
    }
}
