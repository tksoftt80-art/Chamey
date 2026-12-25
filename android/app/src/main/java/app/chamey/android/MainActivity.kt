package app.chamey.android

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.chamey.android.ui.ChameyRoot
import app.chamey.android.ui.theme.ChameyTheme

class MainActivity : ComponentActivity() {
    private var localeTag by mutableStateOf("en")

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        localeTag = LocaleStore.read(this)
        enableEdgeToEdge()
        setContent {
            ChameyTheme {
                ChameyRoot(
                    localeTag = localeTag,
                    onLocaleChange = { next ->
                        LocaleStore.write(this, next)
                        recreate()
                    },
                )
            }
        }
    }
}
