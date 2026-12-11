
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
    private val servidores = mutableListOf<Servidor>()

    private lateinit var selectorServicio: Spinner
    private lateinit var estado: TextView
    private lateinit var botonActualizar: Button
    private lateinit var campoUsuario: EditText
    private lateinit var campoPassword: EditText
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
            text = "Cargando..."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(top = 28))

        setContentView(pantalla)

        pantalla.postDelayed({
            mostrarLogin()
            cargarServidores()
        }, 1500)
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
        }, params(top = 6, bottom = 25))

        selectorServicio = Spinner(this).apply {
            background = campoFondo()
            setPadding(12, 8, 12, 8)
        }

        estado = TextView(this).apply {
            text = "Conectando con el panel..."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        botonActualizar = boton("ACTUALIZAR LISTA").apply {
            setOnClickListener {
                cargarServidores()
            }
        }

        campoUsuario = EditText(this).apply {
            hint = "Usuario"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            setPadding(18, 14, 18, 14)
            background = campoFondo()
            setText(prefs.getString("usuario", "") ?: "")
        }

        campoPassword = EditText(this).apply {
            hint = "Contraseña"
            setHintTextColor(Color.LTGRAY)
            setTextColor(blanco)
            textSize = 16f
            isSingleLine = true
            inputType = 129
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

            val user = campoUsuario.text.toString().trim()
            val pass = campoPassword.text.toString()

            if (servidores.isEmpty()) {
                Toast.makeText(
                    this,
                    "No hay servicios disponibles. Actualiza la lista.",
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

            val servidor = servidores[selectorServicio.selectedItemPosition]
            entrar.isEnabled = false
            entrar.text = "CONECTANDO..."
            ejecutor.execute {
                var correcto = false
                var mensaje = "No hay conexión verifica tus datos de acceso nuevamente o contacta a tu proveedor de servicio"
                try {
                    val base = servidor.url.trim().trimEnd('/')
                    val separador = if (base.contains("?")) "&" else "?"
                    val endpoint = "$base/player_api.php${separador}username=${java.net.URLEncoder.encode(user, "UTF-8")}&password=${java.net.URLEncoder.encode(pass, "UTF-8")}"
                    val conexion = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 15000
                        readTimeout = 15000
                        setRequestProperty("Accept", "application/json")
                    }
                    if (conexion.responseCode == 200) {
                        val respuesta = conexion.inputStream.bufferedReader().use { it.readText() }
                        val datos = JSONObject(respuesta)
                        val info = datos.optJSONObject("user_info")
                        correcto = info?.optInt("auth", 0) == 1
                        if (correcto) mensaje = "Conexión exitosa"
                    }
                    conexion.disconnect()
                } catch (_: Exception) { }
                runOnUiThread {
                    entrar.isEnabled = true
                    entrar.text = "INICIAR SESIÓN"
                    if (correcto) {
                        mostrarInicioConectado(servidor.nombre, user, pass)
                    } else {
                        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        val demo = boton("AUTODEMO")

        demo.setOnClickListener {
            Toast.makeText(
                this,
                "AUTODEMO se conectará con el panel en el siguiente paso.",
                Toast.LENGTH_LONG
            ).show()
        }

        raiz.addView(selectorServicio, params(bottom = 8))
        raiz.addView(botonActualizar, params(bottom = 6))
        raiz.addView(estado, params(bottom = 18))
        raiz.addView(campoUsuario, params(bottom = 14))
        raiz.addView(campoPassword, params(bottom = 10))
        raiz.addView(recordar, params(bottom = 18))
        raiz.addView(entrar, params(bottom = 12))
        raiz.addView(demo)

        val scroll = ScrollView(this)
        scroll.addView(raiz)
        setContentView(scroll)
    }

    private fun mostrarInicioConectado(nombreServicio: String, usuario: String, password: String) {
        val pantalla = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 40, 24, 24)
            setBackgroundColor(fondo)
        }
        pantalla.addView(TextView(this).apply {
            text = "GM"
            textSize = 52f
            setTextColor(naranja)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        pantalla.addView(TextView(this).apply {
            text = "¡BIENVENIDO!"
            textSize = 25f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, params(top = 12, bottom = 8))
        pantalla.addView(TextView(this).apply {
            text = "Conectado a $nombreServicio"
            textSize = 17f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }, params(bottom = 24))
        pantalla.addView(boton("CERRAR SESIÓN").apply {
            setOnClickListener { mostrarLogin(); cargarServidores() }
        })
        setContentView(pantalla)
    }

    private fun cargarServidores() {

        botonActualizar.isEnabled = false
        estado.text = "Consultando servicios del panel..."

        ejecutor.execute {

            var resultado = mutableListOf<Servidor>()
            var mensaje = "No se pudo conectar con el panel."

            try {
                val conexion = URL(
                    "https://gmmultimedio.top/serviciosgm/api.php?accion=servidores"
                ).openConnection() as HttpURLConnection

                conexion.requestMethod = "GET"
                conexion.connectTimeout = 15000
                conexion.readTimeout = 15000
                conexion.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                val codigo = conexion.responseCode

                if (codigo == 200) {

                    val respuesta = conexion.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                    val json = JSONObject(respuesta)

                    if (json.optBoolean("ok")) {

                        val lista = json.optJSONArray("servidores")

                        if (lista != null) {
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
                        }

                        mensaje = if (resultado.isEmpty()) {
                            "No hay servicios activos en el panel."
                        } else {
                            "Servicios disponibles: ${resultado.size}"
                        }

                    } else {
                        mensaje = "El panel no pudo entregar los servicios."
                    }

                } else {
                    mensaje = "Error de conexión con el panel."
                }

                conexion.disconnect()

            } catch (e: Exception) {
                mensaje = "No hay conexión con el panel. Intenta actualizar."
            }

            runOnUiThread {

                servidores.clear()
                servidores.addAll(resultado)

                val nombres = if (servidores.isEmpty()) {
                    listOf("No hay servicios disponibles")
                } else {
                    servidores.map { it.nombre }
                }

                val adaptador = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_item,
                    nombres
                )

                adaptador.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
                )

                selectorServicio.adapter = adaptador

                estado.text = mensaje
                botonActualizar.isEnabled = true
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
