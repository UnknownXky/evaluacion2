package com.example.eva2

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class Principal : AppCompatActivity() {

    private lateinit var btnini: Button
    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_principal)

        btnini = findViewById(R.id.btnini)
        val txtusu: EditText = findViewById(R.id.txtusu)
        val txtpas: EditText = findViewById(R.id.txtpas)

        database = FirebaseDatabase
            .getInstance("https://appmovilc1-c21c7-default-rtdb.firebaseio.com")
            .getReference("Usuario")

        btnini.setOnClickListener {
            val usuingresado = txtusu.text.toString().trim().lowercase()
            val pasingresado = txtpas.text.toString().trim()

            if (usuingresado.isNotEmpty() && pasingresado.isNotEmpty()) {
                validarusuario(usuingresado, pasingresado)
            } else {
                Toast.makeText(
                    this@Principal,
                    getString(R.string.login_empty_fields),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun validarusuario(usuarioingresado: String, pasingresado: String) {
        btnini.isEnabled = false

        val caracteresInvalidos = charArrayOf('.', '#', '$', '[', ']')
        if (usuarioingresado.any { it in caracteresInvalidos }) {
            buscarEnListaUsuarios(usuarioingresado, pasingresado)
            return
        }

        database.child(usuarioingresado).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    if (coincideContrasena(snapshot, pasingresado)) {
                        irAMenu()
                    } else {
                        mostrarCredencialesInvalidas()
                    }
                } else {
                    buscarEnListaUsuarios(usuarioingresado, pasingresado)
                }
            }
            .addOnFailureListener { error ->
                btnini.isEnabled = true
                Toast.makeText(
                    this@Principal,
                    getString(R.string.login_error, error.localizedMessage ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun buscarEnListaUsuarios(usuarioingresado: String, pasingresado: String) {
        database.get()
            .addOnSuccessListener { snapshot ->
                val valido = snapshot.children.any { userSnap ->
                    val nombreNodo = userSnap.key?.trim()?.lowercase()
                    val nombreCampo = listOf("nombre", "email", "usuario", "user", "username")
                        .firstNotNullOfOrNull { clave ->
                            userSnap.child(clave).value?.toString()?.trim()?.lowercase()
                        }

                    (nombreNodo == usuarioingresado || nombreCampo == usuarioingresado) &&
                        coincideContrasena(userSnap, pasingresado)
                }

                if (valido) {
                    irAMenu()
                } else {
                    mostrarCredencialesInvalidas()
                }
            }
            .addOnFailureListener { error ->
                btnini.isEnabled = true
                Toast.makeText(
                    this@Principal,
                    getString(R.string.login_error, error.localizedMessage ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun coincideContrasena(snapshot: DataSnapshot, pasingresado: String): Boolean {
        if (!snapshot.hasChildren()) {
            return snapshot.value?.toString() == pasingresado
        }
        val clavesPosibles = listOf("password", "pass", "contrasena", "contraseña", "clave")
        return clavesPosibles.any { clave ->
            snapshot.child(clave).value?.toString() == pasingresado
        }
    }

    private fun mostrarCredencialesInvalidas() {
        btnini.isEnabled = true
        Toast.makeText(
            this@Principal,
            getString(R.string.login_invalid_credentials),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun irAMenu() {
        btnini.isEnabled = true
        startActivity(Intent(this@Principal, Menu::class.java))
        finish()
    }
}
