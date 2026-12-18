import androidx.compose.ui.window.ComposeUIViewController
import di.initAppKoin

fun MainViewController() = ComposeUIViewController(
    configure = { initAppKoin() }
) { App() }
