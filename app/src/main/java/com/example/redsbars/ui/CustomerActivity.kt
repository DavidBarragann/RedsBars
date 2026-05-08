package com.example.redsbars.ui

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.redsbars.R
import com.google.firebase.Firebase
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import de.hdodenhof.circleimageview.CircleImageView
import android.app.DatePickerDialog
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar
import java.util.Date



class CustomerActivity : AppCompatActivity() {

    private val db = Firebase.firestore
    private var clientId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer)

        // 📦 ID del cliente
        clientId = intent.getStringExtra("clientId")
        Log.d("QR_DEBUG", "CustomerActivity received clientId=$clientId")
        if (clientId == null) {
            finish()
            return
        }

        // 🧩 Views
        val nameEt = findViewById<EditText>(R.id.cliente)
        val phoneEt = findViewById<EditText>(R.id.phone)
        val emailEt = findViewById<EditText>(R.id.emailedittext)
        val notesEt = findViewById<EditText>(R.id.observacionesEditText)
        val profileImage = findViewById<CircleImageView>(R.id.profile_image)
        val btnAceptar = findViewById<Button>(R.id.aceptar)
        val atras = findViewById<ImageView>(R.id.atras)
        val proxPagoEt = findViewById<EditText>(R.id.proxpagoEditText)
        val pagos = findViewById<EditText>(R.id.pagosEditText)
        val cantidad = findViewById<EditText>(R.id.cantpagoEditText)

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())


        // ⚠️ Evita teclado
        proxPagoEt.isFocusable = false
        proxPagoEt.isClickable = true


        // ◀️ Volver
        atras.setOnClickListener {
            finish()
        }


        // 🔥 Cargar datos
        db.collection("clientes")
            .document(clientId!!)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) return@addOnSuccessListener

                nameEt.setText(document.getString("nombre") ?: "")
                phoneEt.setText(document.getString("contactoCel") ?: "")
                emailEt.setText(document.getString("contactoEmail") ?: "")
                notesEt.setText(document.getString("observaciones") ?: "")
                cantidad.setText(document.getString("cantidadPago") ?: "")

                // Estado pago
                val pago = document.getBoolean("pago")
                if (pago != null) {
                    pagos.setText(if (pago) "Pagado" else "Pendiente")
                }

                if (pago == true) {
                    pagos.setBackgroundResource(R.drawable.bg_status_paid)
                } else {
                    pagos.setBackgroundResource(R.drawable.bg_status_unpaid)
                }

                // Fecha pago
                val fechaPagoTs = document.getTimestamp("fechaPago")

                if (fechaPagoTs != null) {
                    val fecha = fechaPagoTs.toDate()
                    proxPagoEt.setText(dateFormat.format(fecha))
                }


                // Foto
                val fotoUrl = document.getString("fotoLoc")
                if (!fotoUrl.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(fotoUrl)
                        .placeholder(R.drawable.profilepic)
                        .error(R.drawable.profilepic)
                        .into(profileImage)
                }
            }
            .addOnFailureListener {
                it.printStackTrace()
            }


        // 📅 DATE PICKER
        proxPagoEt.setOnClickListener {

            val calendar = Calendar.getInstance()

            val dialog = DatePickerDialog(
                this,
                { _, year, month, day ->

                    val selectedCal = Calendar.getInstance()
                    selectedCal.set(year, month, day)

                    val selectedDate = selectedCal.time

                    // Mostrar
                    proxPagoEt.setText(dateFormat.format(selectedDate))


                    // Guardar en Firestore
                    val timestamp = Timestamp(selectedDate)

                    db.collection("clientes")
                        .document(clientId!!)
                        .update("fechaPago", timestamp)
                        .addOnSuccessListener {
                            Log.d("FIRESTORE", "Fecha actualizada")
                        }
                        .addOnFailureListener {
                            Log.e("FIRESTORE", "Error fecha", it)
                        }

                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            dialog.show()
        }


        // 💾 Guardar resto
        btnAceptar.setOnClickListener {

            val updates = mapOf(
                "nombre" to nameEt.text.toString().trim(),
                "contactoCel" to phoneEt.text.toString().trim(),
                "contactoEmail" to emailEt.text.toString().trim(),
                "observaciones" to notesEt.text.toString().trim(),
                "cantidadPago" to cantidad.text.toString().trim()
            )

            db.collection("clientes")
                .document(clientId!!)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener {
                    finish()
                }
                .addOnFailureListener {
                    Log.e("FIRESTORE", "Error actualizando cliente", it)
                }
        }
    }
}
