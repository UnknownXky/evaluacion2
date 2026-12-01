package com.example.eva2

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class Menu : AppCompatActivity() {

    private lateinit var tvDistancia: TextView
    private lateinit var tvEstado: TextView
    private lateinit var tvEstadoLedManual: TextView
    private lateinit var swLedManual: SwitchMaterial
    private lateinit var btnActualizar: Button

    private lateinit var dbRef: DatabaseReference
    private var distanciaListener: ValueEventListener? = null
    private var ledManualListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_menu)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Enlazar componentes del XML
        tvDistancia = findViewById(R.id.tvDistancia)
        tvEstado = findViewById(R.id.tvEstado)
        tvEstadoLedManual = findViewById(R.id.tvEstadoLedManual)
        swLedManual = findViewById(R.id.swLedManual)
        btnActualizar = findViewById(R.id.btnActualizar)

        // Conexion a la base de datos Firebase
        val database = FirebaseDatabase.getInstance("https://appmovilc1-c21c7-default-rtdb.firebaseio.com")
        dbRef = database.getReference("ESP32")

        // 1. Escuchar la distancia en tiempo real
        distanciaListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                actualizarVistaDistancia(extraerDistancia(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                tvEstado.text = getString(R.string.menu_status_error, error.message)
            }
        }
        dbRef.child("distancia").addValueEventListener(distanciaListener!!)

        // 2. Escuchar el estado de ledManual para sincronizar el Switch
        ledManualListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val encendido = extraerEstadoLed(snapshot)
                actualizarSwitchSilencioso(encendido)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(
                    this@Menu,
                    getString(R.string.menu_status_error, error.message),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        dbRef.child("ledManual").addValueEventListener(ledManualListener!!)

        configurarListenerSwitch()

        // 3. Boton para forzar lectura puntual
        btnActualizar.setOnClickListener {
            dbRef.child("distancia").get()
                .addOnSuccessListener { snap ->
                    actualizarVistaDistancia(extraerDistancia(snap))
                }
                .addOnFailureListener { error ->
                    Toast.makeText(
                        this@Menu,
                        getString(R.string.menu_update_error, error.localizedMessage ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun extraerDistancia(snapshot: DataSnapshot): Int? {
        return when (val valor = snapshot.value) {
            is Number -> valor.toInt()
            is String -> valor.trim().toIntOrNull() ?: valor.trim().toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    private fun extraerEstadoLed(snapshot: DataSnapshot): Boolean {
        return when (val valor = snapshot.value) {
            is Boolean -> valor
            is Number -> valor.toInt() != 0
            is String -> valor.equals("true", ignoreCase = true) || valor == "1"
            else -> false
        }
    }

    private fun actualizarVistaDistancia(distancia: Int?) {
        if (distancia != null) {
            tvDistancia.text = getString(R.string.menu_distance_value, distancia)
            tvEstado.text = if (distancia < 20) {
                getString(R.string.menu_status_alert)
            } else {
                getString(R.string.menu_status_normal)
            }
        } else {
            tvDistancia.text = getString(R.string.menu_distance_placeholder)
            tvEstado.text = getString(R.string.menu_status_no_data)
        }
    }

    private fun actualizarSwitchSilencioso(encendido: Boolean) {
        swLedManual.setOnCheckedChangeListener(null)
        swLedManual.isChecked = encendido
        actualizarTextoLedManual(encendido)
        configurarListenerSwitch()
    }

    private fun configurarListenerSwitch() {
        swLedManual.setOnCheckedChangeListener { _, isChecked ->
            actualizarTextoLedManual(isChecked)
            dbRef.child("ledManual").setValue(isChecked)
                .addOnFailureListener { error ->
                    actualizarSwitchSilencioso(!isChecked)
                    Toast.makeText(
                        this@Menu,
                        getString(R.string.menu_led_error, error.localizedMessage ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    private fun actualizarTextoLedManual(encendido: Boolean) {
        tvEstadoLedManual.text = if (encendido) {
            getString(R.string.menu_led_on)
        } else {
            getString(R.string.menu_led_off)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        distanciaListener?.let { dbRef.child("distancia").removeEventListener(it) }
        ledManualListener?.let { dbRef.child("ledManual").removeEventListener(it) }
    }
}
