
package com.gm.serviciosgm

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.content.pm.ActivityInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import android.widget.*
import android.graphics.Bitmap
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
    private var servidorActivo: Servidor? = null
    private var usuarioActivo = ""
    private var passwordActivo = ""
    private var reproductor: ExoPlayer? = null
    private var vistaReproductor: PlayerView? = null
    private var orientacionAnterior = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

    private lateinit var selectorServicio: Spinner
    private lateinit var estado: TextView
    private lateinit var botonActualizar: Button
    private lateinit var campoUsuario: EditText
    private lateinit var campoPassword: EditText
    private lateinit var recordar: CheckBox
    private lateinit var listaContenido: LinearLayout
    private lateinit var tituloContenido: TextView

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
                        servidorActivo = servidor
                        usuarioActivo = user
                        passwordActivo = pass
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

    private data class Contenido(val nombre: String, val imagen: String, val id: String, val tipo: String, val extension: String, val categoriaId: String = "")

    private fun mostrarInicioConectado(nombreServicio: String, usuario: String, password: String) {
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        val scroll = ScrollView(this)
        val contenidoRaiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(16))
            setBackgroundColor(Color.BLACK)
        }
        val encabezado = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        encabezado.addView(TextView(this).apply {
            text = "▣  GM MULTIMEDIA TV"
            textSize = 22f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, dp(54), 1f))
        encabezado.addView(TextView(this).apply {
            text = "⌕"
            textSize = 34f
            setTextColor(blanco)
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { mostrarBusqueda() }
        })
        encabezado.addView(TextView(this).apply {
            text = "●"
            textSize = 28f
            setTextColor(naranja)
            setOnClickListener { mostrarPerfil(nombreServicio) }
        })
        contenidoRaiz.addView(encabezado)

        val acciones = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        acciones.addView(boton("♡  FAVORITOS").apply {
            textSize = 12f
            background = bordeNaranja()
            setOnClickListener { mostrarFavoritos() }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(0, dp(8), dp(5), dp(10)) })
        acciones.addView(boton("⟳  ACTUALIZAR LISTA").apply {
            textSize = 12f
            background = bordeNaranja()
            setOnClickListener { mostrarInicioConectado(nombreServicio, usuario, password) }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(5), dp(8), 0, dp(10)) })
        contenidoRaiz.addView(acciones)

        val banner = TextView(this).apply {
            text = "GM MULTIMEDIA TV\n\nTU ENTRETENIMIENTO EN UN SOLO LUGAR\n\nPelículas  •  Series  •  Canales en vivo"
            textSize = 21f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(30), dp(18), dp(30))
            background = GradientDrawable(GradientDrawable.Orientation.BL_TR, intArrayOf(Color.rgb(70,25,5), Color.BLACK, Color.rgb(35,15,55))).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), naranja)
            }
        }
        contenidoRaiz.addView(banner, params(bottom = 16))

        val zona = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        contenidoRaiz.addView(zona)
        scroll.addView(contenidoRaiz)
        raiz.addView(scroll, LinearLayout.LayoutParams.MATCH_PARENT.let { LinearLayout.LayoutParams(it, 0, 1f) })

        val barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12,12,12))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.rgb(55,55,55))
            }
        }
        listOf("⌂\nINICIO", "▣\nVIVO", "▧\nPELÍCULAS", "▤\nSERIES").forEachIndexed { index, label ->
            barra.addView(TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (index == 0) naranja else blanco)
                setPadding(dp(4), dp(4), dp(4), dp(4))
                setOnClickListener { cargarContenido(listOf("INICIO","VIVO","PELÍCULAS","SERIES")[index]) }
            }, LinearLayout.LayoutParams(0, dp(58), 1f))
        }
        raiz.addView(barra)
        setContentView(raiz)
        listaContenido = zona
        tituloContenido = TextView(this)
        cargarContenido("INICIO", zona, tituloContenido)
    }

    private fun bordeNaranja() = GradientDrawable().apply {
        setColor(Color.BLACK)
        cornerRadius = dp(12).toFloat()
        setStroke(dp(2), naranja)
    }

    private fun cargarContenido(seccion: String, listaExistente: LinearLayout? = null, tituloExistente: TextView? = null) {
        val lista = listaExistente ?: if (::listaContenido.isInitialized) listaContenido else return
        lista.removeAllViews()
        val servidor = servidorActivo ?: return

        if (seccion == "INICIO") {
            cargarGrupo(servidor, "get_vod_streams", "Hoy recomendado", lista, 12)
            cargarGrupo(servidor, "get_live_streams", "Canales en vivo", lista, 12)
            cargarGrupo(servidor, "get_series", "Series populares", lista, 12)
            return
        }

        val accion = when (seccion) {
            "VIVO" -> "get_live_streams"
            "PELÍCULAS" -> "get_vod_streams"
            else -> "get_series"
        }
        val accionCategorias = when (seccion) {
            "VIVO" -> "get_live_categories"
            "PELÍCULAS" -> "get_vod_categories"
            else -> "get_series_categories"
        }

        val encabezado = TextView(this).apply {
            text = seccion
            textSize = 21f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, dp(10))
        }
        lista.addView(encabezado)

        val panel = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val categoriasScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
        }
        val categorias = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, dp(6), dp(8))
        }
        categoriasScroll.addView(categorias)
        val resultadosScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
        }
        val resultados = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), 0, 0, dp(12))
        }
        resultadosScroll.addView(resultados)
        panel.addView(categoriasScroll, LinearLayout.LayoutParams(dp(132), ViewGroup.LayoutParams.MATCH_PARENT))
        panel.addView(resultadosScroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        lista.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(560)))

        val cargando = TextView(this).apply {
            text = "Cargando categorías y contenido..."
            setTextColor(Color.LTGRAY)
            textSize = 14f
        }
        resultados.addView(cargando)

        ejecutor.execute {
            val categoriasData = mutableListOf<Pair<String, String>>()
            val items = mutableListOf<Contenido>()
            try {
                val base = servidor.url.trimEnd('/')
                fun solicitar(accionApi: String): String {
                    val endpoint = "$base/player_api.php?username=${java.net.URLEncoder.encode(usuarioActivo, "UTF-8")}&password=${java.net.URLEncoder.encode(passwordActivo, "UTF-8")}&action=$accionApi"
                    val conexion = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 18000
                        readTimeout = 25000
                    }
                    return try {
                        if (conexion.responseCode == 200) conexion.inputStream.bufferedReader().use { it.readText() } else ""
                    } finally {
                        conexion.disconnect()
                    }
                }

                val jsonCategorias = org.json.JSONArray(solicitar(accionCategorias))
                for (i in 0 until jsonCategorias.length()) {
                    val cat = jsonCategorias.optJSONObject(i) ?: continue
                    val id = cat.optString("category_id")
                    val nombre = cat.optString("category_name")
                    if (id.isNotBlank() && nombre.isNotBlank()) categoriasData.add(Pair(id, nombre))
                }

                val jsonItems = org.json.JSONArray(solicitar(accion))
                for (i in 0 until jsonItems.length()) {
                    val o = jsonItems.optJSONObject(i) ?: continue
                    val nombre = o.optString("name", o.optString("title", ""))
                    val id = o.optString("stream_id", o.optString("series_id", ""))
                    if (nombre.isNotBlank() && id.isNotBlank()) {
                        items.add(
                            Contenido(
                                nombre,
                                o.optString("stream_icon", o.optString("cover", o.optString("cover_big", ""))),
                                id,
                                accion,
                                o.optString("container_extension", "mp4"),
                                o.optString("category_id", "")
                            )
                        )
                    }
                }
            } catch (_: Exception) { }

            runOnUiThread {
                resultados.removeAllViews()
                categorias.removeAllViews()
                if (items.isEmpty()) {
                    resultados.addView(TextView(this).apply {
                        text = "No se pudo cargar el contenido. Revisa la conexión del servicio."
                        setTextColor(Color.LTGRAY)
                        textSize = 14f
                    })
                    return@runOnUiThread
                }

                fun mostrarItems(categoryId: String?) {
                    resultados.removeAllViews()
                    val filtrados = if (categoryId == null) items else items.filter { it.categoriaId == categoryId }
                    if (filtrados.isEmpty()) {
                        resultados.addView(TextView(this).apply {
                            text = "No hay contenido en esta categoría."
                            setTextColor(Color.LTGRAY)
                            textSize = 14f
                            setPadding(dp(8), dp(12), dp(8), dp(12))
                        })
                    }
                    filtrados.forEach { item ->
                        val fila = LinearLayout(this).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            setPadding(dp(5), dp(8), dp(4), dp(8))
                            setOnClickListener { abrirContenido(item) }
                        }
                        val imagen = ImageView(this).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = campoFondo()
                            layoutParams = LinearLayout.LayoutParams(dp(58), dp(76))
                        }
                        fila.addView(imagen)
                        val textos = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(8), 0, 0, 0)
                        }
                        textos.addView(TextView(this).apply {
                            text = item.nombre
                            setTextColor(blanco)
                            textSize = 14f
                            maxLines = 2
                        })
                        textos.addView(TextView(this).apply {
                            text = if (seccion == "VIVO") "Canal" else if (seccion == "PELÍCULAS") "Película" else "Serie"
                            setTextColor(Color.LTGRAY)
                            textSize = 11f
                        })
                        fila.addView(textos, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        resultados.addView(fila)
                        if (item.imagen.startsWith("http")) cargarImagen(item.imagen, imagen)
                    }
                }

                val botonTodos = TextView(this).apply {
                    text = "•  Todos"
                    textSize = 15f
                    setTextColor(naranja)
                    setPadding(dp(7), dp(13), dp(4), dp(13))
                    setOnClickListener { mostrarItems(null) }
                }
                categorias.addView(botonTodos)
                categoriasData.forEach { (id, nombre) ->
                    categorias.addView(TextView(this).apply {
                        text = "•  $nombre"
                        textSize = 14f
                        setTextColor(blanco)
                        maxLines = 2
                        setPadding(dp(7), dp(13), dp(4), dp(13))
                        setOnClickListener { mostrarItems(id) }
                    })
                }
                mostrarItems(null)
            }
        }
    }

    private fun cargarGrupo(servidor: Servidor, accion: String, titulo: String, destino: LinearLayout, limite: Int) {
        val encabezado = TextView(this).apply {
            text = titulo
            textSize = 20f
            setTextColor(blanco)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(12), 0, dp(8))
        }
        destino.addView(encabezado)
        val fila = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val horizontal = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(fila) }
        destino.addView(horizontal)
        val cargando = TextView(this).apply {
            text = "Cargando contenido..."
            setTextColor(Color.LTGRAY)
            textSize = 13f
        }
        destino.addView(cargando)
        ejecutor.execute {
            val items = mutableListOf<Contenido>()
            try {
                val base = servidor.url.trim().trimEnd('/')
                val endpoint = "$base/player_api.php?username=${java.net.URLEncoder.encode(usuarioActivo, "UTF-8")}&password=${java.net.URLEncoder.encode(passwordActivo, "UTF-8")}&action=$accion"
                val c = (URL(endpoint).openConnection() as HttpURLConnection).apply { connectTimeout=20000; readTimeout=20000 }
                if (c.responseCode == 200) {
                    val arr = org.json.JSONArray(c.inputStream.bufferedReader().use { it.readText() })
                    for (i in 0 until minOf(arr.length(), limite)) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = o.optString("name", o.optString("title", ""))
                        if (name.isNotBlank()) items.add(Contenido(name, o.optString("stream_icon", o.optString("cover", o.optString("cover_big", ""))), o.optString("stream_id", o.optString("series_id", "")), accion, o.optString("container_extension", "mp4"), o.optString("category_id", "")))
                    }
                }
                c.disconnect()
            } catch (_: Exception) { }
            runOnUiThread {
                destino.removeView(cargando)
                if (items.isEmpty()) {
                    destino.addView(TextView(this).apply {
                        text = "No hay contenido disponible en esta sección."
                        setTextColor(Color.LTGRAY)
                        textSize = 14f
                    })
                } else {
                    items.forEach { item ->
                        val tarjeta = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(4), dp(4), dp(4), dp(8))
                            setOnClickListener { abrirContenido(item) }
                        }
                        val imagen = ImageView(this).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = campoFondo()
                            layoutParams = LinearLayout.LayoutParams(dp(116), dp(154))
                        }
                        tarjeta.addView(imagen)
                        tarjeta.addView(TextView(this).apply {
                            text = item.nombre
                            setTextColor(blanco)
                            textSize = 12f
                            maxLines = 2
                            setPadding(dp(2), dp(5), dp(2), 0)
                        }, LinearLayout.LayoutParams(dp(116), ViewGroup.LayoutParams.WRAP_CONTENT))
                        fila.addView(tarjeta)
                        if (item.imagen.startsWith("http")) cargarImagen(item.imagen, imagen)
                    }
                }
            }
        }
    }

    private fun abrirContenido(item: Contenido) {
        if (item.tipo == "get_series") {
            cargarEpisodios(item)
            return
        }
        val tipoRuta = if (item.tipo == "get_live_streams") "live" else "movie"
        val extension = if (tipoRuta == "live") "ts" else item.extension.ifBlank { "mp4" }
        val url = "${servidorActivo?.url?.trimEnd('/')}/$tipoRuta/$usuarioActivo/$passwordActivo/${item.id}.$extension"
        reproducir(url, item.nombre)
    }

    private fun cargarEpisodios(serie: Contenido) {
        val servidor = servidorActivo ?: return
        ejecutor.execute {
            val episodios = mutableListOf<Pair<String, String>>()
            try {
                val base = servidor.url.trimEnd('/')
                val endpoint = "$base/player_api.php?username=${java.net.URLEncoder.encode(usuarioActivo, "UTF-8")}&password=${java.net.URLEncoder.encode(passwordActivo, "UTF-8")}&action=get_series_info&series_id=${serie.id}"
                val c = (URL(endpoint).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 20000 }
                if (c.responseCode == 200) {
                    val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                    val temporadas = json.optJSONObject("episodes")
                    if (temporadas != null) {
                        val keys = temporadas.keys()
                        while (keys.hasNext()) {
                            val temporada = temporadas.optJSONArray(keys.next()) ?: continue
                            for (i in 0 until temporada.length()) {
                                val ep = temporada.optJSONObject(i) ?: continue
                                val id = ep.optString("id")
                                val ext = ep.optString("container_extension", "mp4")
                                val nombre = ep.optString("title", "Episodio ${i + 1}")
                                if (id.isNotBlank()) episodios.add(Pair("$nombre|$id|$ext", nombre))
                            }
                        }
                    }
                }
                c.disconnect()
            } catch (_: Exception) { }
            runOnUiThread {
                if (episodios.isEmpty()) {
                    Toast.makeText(this, "No se pudieron cargar los episodios.", Toast.LENGTH_LONG).show()
                } else {
                    AlertDialog.Builder(this).setTitle(serie.nombre)
                        .setItems(episodios.map { it.second }.toTypedArray()) { _, which ->
                            val partes = episodios[which].first.split("|")
                            val url = "${servidor.url.trimEnd('/')}/series/$usuarioActivo/$passwordActivo/${partes[1]}.${partes[2]}"
                            reproducir(url, partes[0])
                        }.setNegativeButton("Cerrar", null).show()
                }
            }
        }
    }

    private fun reproducir(url: String, titulo: String) {
        try {
            reproductor?.release()
            val pantalla = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.BLACK)
            }
            val controles = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
            }
            controles.addView(TextView(this).apply {
                text = "‹  VOLVER"
                textSize = 16f
                setTextColor(blanco)
                setOnClickListener { cerrarReproductor() }
            })
            controles.addView(TextView(this).apply {
                text = titulo
                textSize = 15f
                setTextColor(blanco)
                maxLines = 1
                setPadding(dp(16), 0, 0, 0)
            })
            vistaReproductor = PlayerView(this).apply {
                useController = true
                controllerAutoShow = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
                )
            }
            pantalla.addView(controles)
            pantalla.addView(vistaReproductor)
            setContentView(pantalla)
            orientacionAnterior = requestedOrientation
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            reproductor = ExoPlayer.Builder(this).build().also { exo ->
                vistaReproductor?.player = exo
                exo.setMediaItem(MediaItem.fromUri(url))
                exo.prepare()
                exo.playWhenReady = true
            }
        } catch (_: Exception) {
            Toast.makeText(this, "No se pudo abrir el reproductor.", Toast.LENGTH_LONG).show()
        }
    }

    private fun cerrarReproductor() {
        reproductor?.release()
        reproductor = null
        vistaReproductor = null
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        val servicio = servidorActivo ?: return mostrarLogin()
        mostrarInicioConectado(servicio.nombre, usuarioActivo, passwordActivo)
    }

    private fun cargarImagen(url: String, vista: ImageView) {
        ejecutor.execute {
            var conexion: HttpURLConnection? = null
            try {
                conexion = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    doInput = true
                }
                val bytes = conexion.inputStream.use { it.readBytes() }
                val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)
                opciones.inSampleSize = 4
                opciones.inJustDecodeBounds = false
                opciones.inPreferredConfig = Bitmap.Config.RGB_565
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)
                if (bitmap != null && !isFinishing && !isDestroyed) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) vista.setImageBitmap(bitmap)
                        else bitmap.recycle()
                    }
                }
            } catch (_: Exception) {
            } finally {
                conexion?.disconnect()
            }
        }
    }

    private fun mostrarBusqueda() {
        val campo = EditText(this).apply { hint = "Buscar películas, series o canales"; setTextColor(blanco); setHintTextColor(Color.LTGRAY) }
        AlertDialog.Builder(this).setTitle("Buscar").setView(campo)
            .setPositiveButton("BUSCAR") { _, _ -> Toast.makeText(this, "Busca en las secciones de contenido.", Toast.LENGTH_LONG).show() }
            .setNegativeButton("CERRAR", null).show()
    }

    private fun mostrarPerfil(servicio: String) {
        AlertDialog.Builder(this).setTitle("Mi perfil")
            .setMessage("Servicio: $servicio\nUsuario: $usuarioActivo")
            .setPositiveButton("Cerrar sesión") { _, _ -> servidorActivo=null; mostrarLogin(); cargarServidores() }
            .setNegativeButton("Cerrar", null).show()
    }

    private fun mostrarFavoritos() {
        AlertDialog.Builder(this).setTitle("Favoritos")
            .setMessage("Aquí aparecerán los canales, películas y series que marques como favoritos.")
            .setPositiveButton("Cerrar", null).show()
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
        reproductor?.release()
        reproductor = null
        ejecutor.shutdown()
        super.onDestroy()
    }
}
