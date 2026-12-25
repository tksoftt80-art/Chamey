package app.chamey.android.designsystem

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.chamey.android.designsystem.catalog.CatalogSection
import app.chamey.android.designsystem.catalog.CatalogShot
import app.chamey.android.designsystem.theme.ChameyThemeMode
import org.junit.Rule
import org.junit.Test

class DesignSystemCatalogScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    @Test
    fun paletteDark() {
        paparazzi.snapshot(name = "catalog_palette_dark") {
            CatalogShot(CatalogSection.Palette, ChameyThemeMode.DarkOled)
        }
    }

    @Test
    fun paletteLight() {
        paparazzi.snapshot(name = "catalog_palette_light") {
            CatalogShot(CatalogSection.Palette, ChameyThemeMode.Light)
        }
    }

    @Test
    fun buttonsDark() {
        paparazzi.snapshot(name = "catalog_buttons_dark") {
            CatalogShot(CatalogSection.Buttons, ChameyThemeMode.DarkOled)
        }
    }

    @Test
    fun buttonsLight() {
        paparazzi.snapshot(name = "catalog_buttons_light") {
            CatalogShot(CatalogSection.Buttons, ChameyThemeMode.Light)
        }
    }

    @Test
    fun navigationDark() {
        paparazzi.snapshot(name = "catalog_navigation_dark") {
            CatalogShot(CatalogSection.Navigation, ChameyThemeMode.DarkOled)
        }
    }

    @Test
    fun navigationLight() {
        paparazzi.snapshot(name = "catalog_navigation_light") {
            CatalogShot(CatalogSection.Navigation, ChameyThemeMode.Light)
        }
    }

    @Test
    fun mediaDark() {
        paparazzi.snapshot(name = "catalog_media_dark") {
            CatalogShot(CatalogSection.Media, ChameyThemeMode.DarkOled)
        }
    }

    @Test
    fun mediaLight() {
        paparazzi.snapshot(name = "catalog_media_light") {
            CatalogShot(CatalogSection.Media, ChameyThemeMode.Light)
        }
    }
}
