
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
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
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

    private val prefs by lazy {
        getSharedPreferences("servicios_gm", MODE_PRIVATE)
    }

    private val ejecutor = Executors.newSingleThreadExecutor()

    private val apiServidores =
        "https://gmmultimedio.top/serviciosgm/api.php?accion=servidores"

    private lateinit var servicio: Spinner
    private lateinit var estado: TextView
    private lateinit var botonActualizar: Button

    private val listaServidores = mutableListOf<Servidor>()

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
                intArrayOf(
                    Color.BLACK,
                    Color.rgb(24, 12, 4),
                    Color.BLACK
                )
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

        pantalla.postDelayed({
            mostrarLogin()
        }, 1800)
    }

    private fun mostrarLogin() {

        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(26, 36, 26, 28)
            setBackgroundColor(fondo)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(contenido)
        }

        contenido.addView(TextView(this).apply {
            text = "GM"
            textSize = 48f
            setTextColor(naranja)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })

        contenido.addView(TextView(this).apply {
            text = "SERVICIOS GM"
            textSize = 24f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, params(top = 4))

        contenido.addView(TextView(this).apply {
            text = "Inicia sesión para continuar"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(top = 6, bottom = 25))

        servicio = Spinner(this).apply {
            background = campoFondo()
        }

        contenido.addView(
            TextView(this).apply {
                text = "ELEGIR SERVICIO"
                textSize = 14f
                setTextColor(naranja)
                typeface = Typeface.DEFAULT_BOLD
            },
            params(bottom = 6)
        )

        contenido.addView(servicio, params(bottom = 8))

        botonActualizar = boton("ACTUALIZAR LISTA")

        botonActualizar.setOnClickListener {
            cargarServidores()
        }

        contenido.addView(
            botonActualizar,
            params(bottom = 8)
        )

        estado = TextView(this).apply {
            text = "Conectando con el panel..."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        contenido.addView(estado, params(bottom = 18))

        val usuario = EditText(this).apply {
            hint = "Usuario"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            setPadding(18, 14, 18, 14)
            background = campoFondo()

            setText(
                prefs.getString("usuario", "") ?: ""
            )
        }

        val password = EditText(this).apply {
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

        val recordar = CheckBox(this).apply {
            text = "Recordar usuario"
            setTextColor(blanco)
            buttonTintList =
                android.content.res.ColorStateList.valueOf(naranja)

            isChecked = prefs.getBoolean("recordar", true)
        }

        val entrar = boton("INICIAR SESIÓN")

        entrar.setOnClickListener {

            val user = usuario.text.toString().trim()
            val pass = password.text.toString()

            if (servicio.selectedItemPosition < 0 ||
                listaServidores.isEmpty()
            ) {
                Toast.makeText(
                    this,
                    "Selecciona un servicio disponible.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (user.isBlank() || pass.isBlank()) {
                Toast.makeText(
                    this,
                    "Ingresa tu usuario y contraseña.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            if (recordar.isChecked) {
                prefs.edit()
                    .putString("usuario", user)
                    .putBoolean("recordar", true)
                    .apply()
            } else {
                prefs.edit()
                    .remove("usuario")
                    .putBoolean("recordar", false)
                    .apply()
            }

            val servidorSeleccionado =
                listaServidores[servicio.selectedItemPosition]

            Toast.makeText(
                this,
                "Servicio seleccionado: ${servidorSeleccionado.nombre}. La validación de acceso se configurará en el siguiente paso.",
                Toast.LENGTH_LONG
            ).show()
        }

        val demo = boton("AUTODEMO")

        demo.setOnClickListener {
            Toast.makeText(
                this,
                "AUTODEMO se conectará con la configuración del panel.",
                Toast.LENGTH_LONG
            ).show()
        }

        contenido.addView(usuario, params(bottom = 14))
        contenido.addView(password, params(bottom = 10))
        contenido.addView(recordar, params(bottom = 18))
        contenido.addView(entrar, params(bottom = 12))
        contenido.addView(demo)

        setContentView(scroll)

        cargarServidores()
    }

    private fun cargarServidores() {

        botonActualizar.isEnabled = false
        estado.text = "Consultando servidores..."
        estado.setTextColor(Color.LTGRAY)

        ejecutor.execute {

            var resultado = mutableListOf<Servidor>()
            var mensajeError: String? = null

            try {
                val conexion =
                    URL(apiServidores).openConnection() as HttpURLConnection

                conexion.requestMethod = "GET"
                conexion.connectTimeout = 15000
                conexion.readTimeout = 15000
                conexion.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                try {
                    val respuesta = conexion.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val json = JSONObject(respuesta)

                    if (json.optBoolean("ok")) {

                        val arreglo = json.optJSONArray("servidores")

                        if (arreglo != null) {

                            for (i in 0 until arreglo.length()) {

                                val item = arreglo.getJSONObject(i)

                                resultado.add(
                                    Servidor(
                                        id = item.optInt("id"),
                                        nombre = item.optString("nombre"),
                                        url = item.optString("url")
                                    )
                                )
                            }
                        }
                    } else {
                        mensajeError = "El panel no devolvió los servidores."
                    }

                } finally {
                    conexion.disconnect()
                }

            } catch (e: Exception) {
                mensajeError = "No se pudo conectar con el panel."
            }

            runOnUiThread {

                botonActualizar.isEnabled = true

                if (mensajeError != null) {

                    estado.text = mensajeError
                    estado.setTextColor(Color.RED)

                } else {

                    listaServidores.clear()
                    listaServidores.addAll(resultado)

                    val nombres = resultado.map {
                        it.nombre
                    }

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
                        estado.setTextColor(Color.RED)

                    } else {

                        estado.text =
                            "${resultado.size} servicio(s) disponibles."

                        estado.setTextColor(
                            Color.rgb(100, 220, 120)
                        )
                    }
                }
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
    ) =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }

    private fun dp(valor: Int) =
        (valor * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        ejecutor.shutdown()
        super.onDestroy()
    }
}
