package com.example.zoomagazin

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Делаем статус-бар красным под цвет фона
        window.statusBarColor = getColor(R.color.primary)

        setContentView(R.layout.activity_splash)

        val ivLogo = findViewById<ImageView>(R.id.ivLogo)

        // Анимация: плавное появление и увеличение (эффект "zoom in")
        ivLogo.alpha = 0f
        ivLogo.scaleX = 0.8f
        ivLogo.scaleY = 0.8f
        ivLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(800) // 0.8 секунды на анимацию
            .start()

        // Задержка 1.8 секунды и переход на главный экран
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish() // Закрываем заставку, чтобы нельзя было вернуться назад кнопкой "Назад"

            // Опционально: плавный переход между экранами
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }, 1800)
    }
}