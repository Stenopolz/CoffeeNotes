import androidx.compose.runtime.Composable
import com.example.compose.AppTheme
import navigation.AppNavHost

@Composable
fun App() {
    AppTheme {
        AppNavHost()
    }
}
