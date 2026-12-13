package com.clearmycraft.clearmyandroid

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.localization.AppLocalizer
import com.clearmycraft.clearmyandroid.localization.AppStrings
import com.clearmycraft.clearmyandroid.localization.LocaleStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Share Sheet target ("Share Clean (Strip EXIF)").
 * Receives an image via `ACTION_SEND`, strips EXIF/GPS/XMP/IPTC metadata losslessly offline,
 * and opens the system chooser with a clean temporary `FileProvider` URI.
 */
class ShareCleanActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val selected = runCatching {
            LocaleStore(AndroidPlatformAdapters.localeConfigFile(newBase)).read()
        }.getOrNull()
        val wrapped = if (selected != null) {
            runCatching { AppLocalizer.wrapContext(newBase, selected).first }.getOrDefault(newBase)
        } else {
            newBase
        }
        super.attachBaseContext(wrapped)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val strings = AppStrings.fromContext(this)

        if (intent?.action != Intent.ACTION_SEND) {
            finish()
            return
        }

        val incomingUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        if (incomingUri == null) {
            Toast.makeText(
                this,
                strings.get(R.string.share_clean_no_image, "share_clean_no_image"),
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        lifecycleScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                AndroidPlatformAdapters.scrubImageUriToShareIntent(
                    context = this@ShareCleanActivity,
                    sourceUri = incomingUri,
                    strings = strings
                )
            }
            outcome.fold(
                onSuccess = { (chooserIntent, summary) ->
                    Toast.makeText(this@ShareCleanActivity, summary, Toast.LENGTH_SHORT).show()
                    startActivity(chooserIntent)
                },
                onFailure = { err ->
                    val reason = err.message
                        ?.takeIf { it.isNotBlank() }
                        ?: strings.get(R.string.share_clean_unsupported_format, "share_clean_unsupported_format")
                    Toast.makeText(
                        this@ShareCleanActivity,
                        strings.get(R.string.share_clean_error_format, "share_clean_error_format", reason),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
            finish()
        }
    }
}
