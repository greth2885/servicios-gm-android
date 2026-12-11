
package com.gm.serviciosgm

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.InputType
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

private data class Servidor(
    val id: Int,
    val nombre: String,
    val url: String
)

class MainActivity : Activity() {

    private val fondo = Color.rgb(10, 10, 10)
    private val naranja = Color.rgb(255, 112, 0)
    private val blanco = Color.WHITE
    private val ejecutor = Executors.newSingleThreadExecutor()

    private var servidores = listOf<Servidor>()
    private lateinit var servicio: Spinner
    private lateinit var estado: TextView
    private lateinit var usuario: EditText
    private lateinit var password: EditText
    private lateinit var recordar: CheckBox

    private val prefs by lazy {
        getSharedPreferences("servicios_gm", MODE_PRIVATE)
    }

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
            setBackgroundColor(Color.BLACK)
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
            text = "Cargando..."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(top = 28))

        setContentView(pantalla)
        pantalla.postDelayed({ mostrarLogin() }, 1500)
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
        }, params(top = 6, bottom = 24))

        servicio = Spinner(this).apply {
            background = campoFondo()
        }

        estado = TextView(this).apply {
            text = "Conectando con el panel..."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val actualizar = boton("ACTUALIZAR LISTA")
        actualizar.setOnClickListener {
            cargarServidores()
        }

        usuario = EditText(this).apply {
            hint = "Usuario"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            setPadding(18, 14, 18, 14)
            background = campoFondo()
            setText(prefs.getString("usuario", "") ?: "")
        }

        password = EditText(this).apply {
            hint = "Contraseña"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(18, 14, 18, 14)
            background = campoFondo()
        }

        recordar = CheckBox(this).apply {
            text = "Recordar usuario"
            setTextColor(blanco)
            buttonTintList =
                android.content.res.ColorStateList.valueOf(naranja)
            isChecked = prefs.getBoolean("recordar", true)
        }

        val entrar = boton("INICIAR SESIÓN")
        entrar.setOnClickListener {
            if (servidores.isEmpty()) {
                Toast.makeText(
                    this,
                    "Primero actualiza la lista de servicios.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (usuario.text.isNullOrBlank() ||
                password.text.isNullOrBlank()
            ) {
                Toast.makeText(
                    this,
                    "Ingresa usuario y contraseña.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (recordar.isChecked) {
                prefs.edit()
                    .putString("usuario", usuario.text.toString().trim())
                    .putBoolean("recordar", true)
                    .apply()
            } else {
                prefs.edit()
                    .remove("usuario")
                    .putBoolean("recordar", false)
                    .apply()
            }

            Toast.makeText(
                this,
                "La conexión de acceso se configurará en el siguiente paso.",
                Toast.LENGTH_LONG
            ).show()
        }

        val demo = boton("AUTODEMO")
        demo.setOnClickListener {
            Toast.makeText(
                this,
                "AUTODEMO se configurará desde el panel web.",
                Toast.LENGTH_LONG
            ).show()
        }

        raiz.addView(servicio, params(bottom = 10))
        raiz.addView(estado, params(bottom = 8))
        raiz.addView(actualizar, params(bottom = 18))
        raiz.addView(usuario, params(bottom = 14))
        raiz.addView(password, params(bottom = 10))
        raiz.addView(recordar, params(bottom = 18))
        raiz.addView(entrar, params(bottom = 12))
        raiz.addView(demo)

        setContentView(raiz)
        cargarServidores()
    }

    private fun cargarServidores() {
        estado.text = "Consultando servicios disponibles..."

        ejecutor.execute {
            var conexion: HttpURLConnection? = null

            try {
                conexion = URL(
                    "https://gmmultimedio.top/serviciosgm/api.php?accion=servidores"
                ).openConnection() as HttpURLConnection

                conexion.requestMethod = "GET"
                conexion.connectTimeout = 15000
                conexion.readTimeout = 15000
                conexion.setRequestProperty("Accept", "application/json")

                val respuesta = conexion.inputStream.bufferedReader().use {
                    it.readText()
                }

                val json = JSONObject(respuesta)

                if (!json.optBoolean("ok")) {
                    throw Exception("No se pudo consultar la lista")
                }

                val lista = json.optJSONArray("servidores")
                    ?: throw Exception("No hay lista de servicios")

                val resultado = mutableListOf<Servidor>()

                for (i in 0 until lista.length()) {
                    val item = lista.getJSONObject(i)

                    resultado.add(
                        Servidor(
                            item.optInt("id"),
                            item.optString("nombre"),
                            item.optString("url")
                        )
                    )
                }

                runOnUiThread {
                    servidores = resultado

                    val nombres = resultado.map { it.nombre }

                    val adaptador = ArrayAdapter(
                        this,
                        android.R.layout.simple_spinner_item,
                        nombres
                    )

                    adaptador.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    servicio.adapter = adaptador

                    if (resultado.isEmpty()) {
                        estado.text = "No hay servicios disponibles."
                    } else {
                        estado.text =
                            "${resultado.size} servicio(s) disponible(s)"
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    estado.text = "No se pudo cargar la lista. Intenta actualizar."
                    Toast.makeText(
                        this,
                        "No hay conexión con el panel.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                conexion?.disconnect()
            }
        }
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
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

    private fun params(
        top: Int = 0,
        bottom: Int = 0
    ) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        topMargin = dp(top)
        bottomMargin = dp(bottom)
    }

    private fun dp(valor: Int) =
        (valor * resources.displayMetrics.density).toInt()
}
