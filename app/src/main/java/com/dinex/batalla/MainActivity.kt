package com.dinex.batalla

import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.dinex.batalla.render.Text
import com.dinex.batalla.ui.BatallaTheme
import com.dinex.batalla.ui.GameApp
import com.dinex.batalla.ui.GameViewModel

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Usa también la zona de la cámara frontal (si no, queda una franja negra en horizontal).
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        // Letra del juego para los textos dibujados en el campo.
        val base = ResourcesCompat.getFont(this, R.font.manrope)
        Text.typeface = if (base != null && Build.VERSION.SDK_INT >= 28) Typeface.create(base, 800, false) else Typeface.DEFAULT_BOLD
        com.dinex.batalla.render.Sprites.load(resources)
        setContent { BatallaTheme { GameApp(vm, onExit = ::finish) } }
    }
}
