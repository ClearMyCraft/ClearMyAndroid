package com.clearmycraft.clearmyandroid

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Share Sheet target ("Share Clean (Strip EXIF)").
 * Receives an image via `ACTION_SEND`, strips EXIF/GPS/XMP/IPTC metadata losslessly offline,
 * and opens the system chooser with a clean temporary `FileProvider` URI.
 */
class ShareCleanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action != Intent.ACTION_SEND) {
            finish()
            return
        }

        val incomingUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        if (incomingUri == null) {
            Toast.makeText(this, "No image found to scrub.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.scrubImageUriToShareIntent(
                    context = this@ShareCleanActivity,
                    sourceUri = incomingUri
                )
            }
            outcome.fold(
                onSuccess = { (chooserIntent, summary) ->
                    Toast.makeText(this@ShareCleanActivity, summary, Toast.LENGTH_SHORT).show()
                    startActivity(chooserIntent)
                },
                onFailure = { err ->
                    Toast.makeText(
                        this@ShareCleanActivity,
                        "Could not strip metadata: ${err.message ?: "unsupported format"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
            finish()
        }
    }
}
