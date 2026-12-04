package hu.toliver.matutine

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import hu.toliver.matutine.store.androidDataRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Transparent bars over the paper. `auto` sets the first icon colours from the system dark
        // setting; ProvidePlatformChrome then sets them from the theme the reader chose.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        MatutineActivityHolder.context = applicationContext

        setContent {
            MatutineApp(dataRoot = androidDataRoot(this))
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            MatutineActivityHolder.context = applicationContext
        }
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}