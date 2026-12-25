package app.chamey.android

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.chamey.android.data.RemoteConfig
import app.chamey.android.data.SessionUser
import app.chamey.android.ui.components.ChameyBottomBar
import app.chamey.android.ui.components.ChameyTab
import app.chamey.android.ui.components.ChameyTextField
import app.chamey.android.ui.screens.ProfileHomeScreen
import app.chamey.android.ui.screens.SettingsScreen
import app.chamey.android.ui.screens.SignupScreen
import app.chamey.android.ui.screens.WelcomeScreen
import app.chamey.android.ui.theme.ChameyTheme
import org.junit.Rule
import org.junit.Test

class DesignScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    private val config = RemoteConfig(
        minAppVersion = "0.1.0",
        applicationId = "app.chamey.android",
        locales = listOf("en", "ro"),
        fallbackLocale = "en",
        maintenance = false,
        accountsEnabled = true,
        feedEnabled = false,
        uploadEnabled = true,
        termsVersion = "2026-12-01",
        privacyVersion = "2026-12-01",
        minAppAge = 16,
        passwordMinLength = 10,
    )

    @Test
    fun welcomeDark() {
        paparazzi.snapshot {
            Shot(ThemeMode.Dark) {
                WelcomeScreen("ro", {}, {}, {}, {}, {})
            }
        }
    }

    @Test
    fun welcomeLight() {
        paparazzi.snapshot {
            Shot(ThemeMode.Light) {
                WelcomeScreen("en", {}, {}, {}, {}, {})
            }
        }
    }

    @Test
    fun signupStep() {
        paparazzi.snapshot {
            Shot(ThemeMode.Dark) {
                SignupScreen("ro", config, {}, {}, {}, {}, {})
            }
        }
    }

    @Test
    fun signupFieldError() {
        paparazzi.snapshot {
            Shot(ThemeMode.Dark) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    ChameyTextField("Tudor1", {}, "First name", error = "Enter your first and last name.")
                    ChameyTextField("bad", {}, "Email", error = "Enter a valid email.")
                }
            }
        }
    }

    @Test
    fun profileBottomBar() {
        paparazzi.snapshot {
            Shot(ThemeMode.Dark) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                        ProfileHomeScreen(
                            user = SessionUser("1", "tksoft80@gmail.com", "tksoft80", "Tudor", "Soft", true, "adult"),
                            token = "",
                            localeTag = "en",
                            uploadEnabled = true,
                            loggingOut = false,
                            onCreate = {},
                            onDrafts = {},
                            onFavorites = {},
                            onOpenVideo = {},
                            onSettings = {},
                            onLogout = {},
                        )
                    }
                    ChameyBottomBar(
                        selected = ChameyTab.Profile,
                        labels = mapOf(
                            ChameyTab.Home to "Home",
                            ChameyTab.Discover to "Discover",
                            ChameyTab.Create to "Create",
                            ChameyTab.Messages to "Messages",
                            ChameyTab.Profile to "Profile",
                        ),
                        onSelect = {},
                    )
                }
            }
        }
    }

    @Test
    fun settings() {
        paparazzi.snapshot {
            Shot(ThemeMode.Dark) {
                SettingsScreen(
                    user = SessionUser("1", "tksoft80@gmail.com", "tksoft80", "Tudor", "Soft", true, "adult"),
                    localeTag = "ro",
                    themeMode = ThemeMode.Dark,
                    loggingOut = false,
                    onThemeChange = {},
                    onLocaleChange = {},
                    onLegal = {},
                    onLogout = {},
                    onBack = {},
                )
            }
        }
    }
}

@Composable
private fun Shot(mode: ThemeMode, content: @Composable () -> Unit) {
    ChameyTheme(themeMode = mode) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) { content() }
    }
}
