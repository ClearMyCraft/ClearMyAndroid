package com.clearmycraft.clearmyandroid.localization

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import android.text.TextUtils
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/**
 * Resolves and applies live per-app `Locale` overrides in Jetpack Compose across Android 8–16
 * by wrapping `LocalContext` and `LocalConfiguration` via `Configuration.setLocale(...)`
 * without triggering an Activity restart or losing the underlying Activity context chain.
 */
object AppLocalizer {

    fun resolveLocale(
        language: AppLanguage,
        systemFallback: Locale = defaultSystemLocale()
    ): Locale {
        return when (language) {
            AppLanguage.SYSTEM -> systemFallback
            AppLanguage.CHINESE_SIMPLIFIED -> Locale.SIMPLIFIED_CHINESE
            else -> Locale.forLanguageTag(language.bcp47Tag ?: "en")
        }
    }

    fun defaultSystemLocale(): Locale {
        return runCatching {
            val sysLocales = Resources.getSystem()?.configuration?.locales
            if (sysLocales != null && !sysLocales.isEmpty) {
                sysLocales.get(0)
            } else {
                Locale.getDefault()
            }
        }.getOrElse {
            Locale.getDefault()
        }
    }

    fun createLocalizedConfiguration(
        baseConfiguration: Configuration,
        targetLocale: Locale
    ): Configuration {
        return Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
            setLocales(LocaleList(targetLocale))
            setLayoutDirection(targetLocale)
        }
    }

    fun wrapContext(
        baseContext: Context,
        language: AppLanguage,
        baseConfiguration: Configuration = baseContext.resources.configuration
    ): Pair<Context, Configuration> {
        if (language == AppLanguage.SYSTEM) {
            return baseContext to baseConfiguration
        }

        val fallbackLocale = runCatching {
            val list = baseConfiguration.locales
            if (!list.isEmpty) list.get(0) else defaultSystemLocale()
        }.getOrElse { defaultSystemLocale() }

        val targetLocale = resolveLocale(language, fallbackLocale)
        val localizedConfig = createLocalizedConfiguration(baseConfiguration, targetLocale)
        val configContext = baseContext.createConfigurationContext(localizedConfig)
        val wrapped = LocalizedResourcesContextWrapper(
            base = baseContext,
            localizedDelegate = configContext
        )
        return wrapped to localizedConfig
    }

    private class LocalizedResourcesContextWrapper(
        base: Context,
        private val localizedDelegate: Context
    ) : ContextWrapper(base) {
        override fun getResources(): Resources = localizedDelegate.resources
        override fun getAssets(): AssetManager = localizedDelegate.assets
    }
}

@Composable
fun LocalizedAppContainer(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current

    val (localizedContext, localizedConfiguration) = remember(baseContext, baseConfiguration, language) {
        AppLocalizer.wrapContext(
            baseContext = baseContext,
            language = language,
            baseConfiguration = baseConfiguration
        )
    }

    val activeLocale = remember(localizedConfiguration, language) {
        runCatching {
            val locales = localizedConfiguration.locales
            if (!locales.isEmpty) locales.get(0) else AppLocalizer.resolveLocale(language)
        }.getOrElse { AppLocalizer.resolveLocale(language) }
    }

    val layoutDirection = remember(activeLocale) {
        val dir = runCatching { TextUtils.getLayoutDirectionFromLocale(activeLocale) }
            .getOrDefault(View.LAYOUT_DIRECTION_LTR)
        if (dir == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfiguration,
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection
    ) {
        content()
    }
}
