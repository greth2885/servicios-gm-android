
package com.gm.serviciosgm

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val fondo = Color.rgb(10, 10, 10)
    private val naranja = Color.rgb(255, 112, 0)
    private val blanco = Color.WHITE
    private val prefs by lazy { getSharedPreferences("servicios_gm", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = fondo
        window.navigationBarColor = fondo
        mostrarBienvenida()
    }

    private fun mostrarBienvenida() {
        val pantalla = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.BLACK, Color.rgb(24, 12, 4), Color.BLACK)
            )
        }
        pantalla.addView(TextView(this).apply {
            text = "GM"
            textSize = 58f
            setTextColor(naranja)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        pantalla.addView(TextView(this).apply {
            text = "SERVICIOS GM"
            textSize = 25f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        pantalla.addView(TextView(this).apply {
            text = "Cargando…"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(top = 28))
        setContentView(pantalla)
        pantalla.postDelayed({ mostrarLogin() }, 1800)
    }

    private fun mostrarLogin() {
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(26, 36, 26, 28)
            setBackgroundColor(fondo)
        }
        raiz.addView(TextView(this).apply {
            text = "GM"
            textSize = 48f
            setTextColor(naranja)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        raiz.addView(TextView(this).apply {
            text = "SERVICIOS GM"
            textSize = 24f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, params(top = 4))
        raiz.addView(TextView(this).apply {
            text = "Inicia sesión para continuar"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(top = 6, bottom = 30))

        val servicio = EditText(this).apply {
            hint = "ELEGIR SERVICIO"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            isFocusable = false
            setOnClickListener {
                Toast.makeText(this@MainActivity, "La lista de servicios se conectará con el panel web.", Toast.LENGTH_LONG).show()
            }
            background = campoFondo()
            setPadding(18, 14, 18, 14)
        }
        val usuario = EditText(this).apply {
            hint = "Usuario"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            setPadding(18, 14, 18, 14)
            background = campoFondo()
            setText(prefs.getString("usuario", "") ?: "")
        }
        val password = EditText(this).apply {
            hint = "Contraseña"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            inputType = 129
            setPadding(18, 14, 18, 14)
            background = campoFondo()
        }
        val recordar = CheckBox(this).apply {
            text = "Recordar usuario"
            setTextColor(blanco)
            buttonTintList = android.content.res.ColorStateList.valueOf(naranja)
            isChecked = prefs.getBoolean("recordar", true)
        }
        val entrar = boton("INICIAR SESIÓN")
        entrar.setOnClickListener {
            val user = usuario.text.toString().trim()
            val pass = password.text.toString()
            if (servicio.text.isNullOrBlank() || user.isBlank() || pass.isBlank()) {
                Toast.makeText(this, "Selecciona un servicio e ingresa usuario y contraseña.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (recordar.isChecked) {
                prefs.edit().putString("usuario", user).putBoolean("recordar", true).apply()
            } else {
                prefs.edit().remove("usuario").putBoolean("recordar", false).apply()
            }
            Toast.makeText(this, "La conexión con el panel y el servidor se habilitará en el siguiente paso.", Toast.LENGTH_LONG).show()
        }
        val demo = boton("AUTODEMO")
        demo.setOnClickListener {
            Toast.makeText(this, "AUTODEMO se configurará desde el panel web.", Toast.LENGTH_LONG).show()
        }

        raiz.addView(servicio, params(bottom = 14))
        raiz.addView(usuario, params(bottom = 14))
        raiz.addView(password, params(bottom = 10))
        raiz.addView(recordar, params(bottom = 18))
        raiz.addView(entrar, params(bottom = 12))
        raiz.addView(demo)
        setContentView(raiz)
    }

    private fun campoFondo() = GradientDrawable().apply {
        setColor(Color.rgb(28, 28, 28))
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), Color.rgb(75, 75, 75))
    }

    private fun boton(texto: String) = Button(this).apply {
        text = texto
        textSize = 15f
        setTextColor(blanco)
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            setColor(naranja)
            cornerRadius = dp(12).toFloat()
        }
        layoutParams = anchoCompleto()
    }

    private fun anchoCompleto() =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun params(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun dp(valor: Int) = (valor * resources.displayMetrics.density).toInt()
}
