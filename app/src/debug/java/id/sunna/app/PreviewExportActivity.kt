package id.sunna.app

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import java.io.File
import java.util.Locale

/**
 * Debug builds only. Renders the widget preview layouts to PNG, for launchers that ignore
 * android:previewLayout and need android:previewImage. Driven by tools/make_widget_previews.py.
 */
class PreviewExportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val out = File(filesDir, "previews").apply { deleteRecursively(); mkdirs() }
        val items = listOf(
            Triple("ayah", R.layout.preview_ayah, 320 to 195),
            Triple("next_prayer", R.layout.preview_next_prayer, 170 to 170),
            Triple("schedule", R.layout.preview_schedule, 320 to 150),
            Triple("tasbih", R.layout.preview_tasbih, 160 to 160),
            Triple("quote", R.layout.preview_quote, 320 to 150),
            Triple("goals", R.layout.preview_goals, 320 to 170),
        )
        for (lang in listOf("id", "en")) {
            val config = Configuration(resources.configuration).apply {
                densityDpi = 480
                fontScale = 1f
                if (android.os.Build.VERSION.SDK_INT >= 31) fontWeightAdjustment = 0 // ignore the phone's bold-text setting
                setLocale(Locale.forLanguageTag(lang))
            }
            val ctx = ContextThemeWrapper(createConfigurationContext(config), android.R.style.Theme_Material_NoActionBar)
            for ((name, layout, size) in items) {
                val w = size.first * 3
                val h = size.second * 3
                val view = LayoutInflater.from(ctx).inflate(layout, FrameLayout(ctx), false)
                view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
                view.layout(0, 0, w, h)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bmp))
                File(out, "${lang}_$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        File(out, "done").createNewFile()
        finish()
    }
}
