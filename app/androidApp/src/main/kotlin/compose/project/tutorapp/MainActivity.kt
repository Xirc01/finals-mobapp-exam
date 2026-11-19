package compose.project.tutorapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import compose.project.tutorapp.data.local.initializeAppStorage
import compose.project.tutorapp.data.local.setCurrentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        initializeAppStorage(applicationContext)

        setContent {
            App()
        }
    }

    override fun onResume() {
        super.onResume()
        setCurrentActivity(this)
    }

    override fun onPause() {
        setCurrentActivity(null)
        super.onPause()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
