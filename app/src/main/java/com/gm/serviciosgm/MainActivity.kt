package com.gm.serviciosgm

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        val pantalla = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(30, 30, 30, 30)
        }

        val logo = TextView(this).apply {
            text = "GM"
            textSize = 52f
            setTextColor(Color.rgb(255, 115, 0))
            gravity = Gravity.CENTER
        }

        val nombre = TextView(this).apply {
            text = "SERVICIOS GM"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val cargando = TextView(this).apply {
            text = "Cargando..."
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        pantalla.addView(logo)
        pantalla.addView(nombre)
        pantalla.addView(cargando)

        setContentView(pantalla)
    }
}
