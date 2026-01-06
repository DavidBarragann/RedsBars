package com.example.redsbars

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.redsbars.databinding.ActivityNewCustomerBinding
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.util.*

class NewCustomerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewCustomerBinding
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private var selectedPaymentDate: Timestamp? = null
    private var photoUri: Uri = Uri.EMPTY
    private var uploadedPhotoUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewCustomerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDatePicker()
        setupCamera()
        setupSaveButton()

        binding.atras.setOnClickListener { finish() }
    }

    // 📅 DatePicker
    private fun setupDatePicker() {
        binding.fechaProximo.setOnClickListener {
            val calendar = Calendar.getInstance()

            DatePickerDialog(
                this,
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    selectedPaymentDate = Timestamp(calendar.time)
                    binding.fechaProximo.setText(
                        "%04d-%02d-%02d".format(year, month + 1, day)
                    )
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    // 📸 Cámara
    private fun setupCamera() {
        binding.profileImage.setOnClickListener {
            photoUri = getTmpFileUri()
            cameraLauncher.launch(photoUri)
        }
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile("tmp_image_file_", ".jpg", cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        return FileProvider.getUriForFile(applicationContext, "com.example.redsbars.provider", tmpFile)
    }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { isSuccess ->
            if (isSuccess && photoUri != null) {
                binding.profileImage.setImageURI(photoUri)
                val ref = storage.reference.child("clientes/${UUID.randomUUID()}.jpg")

                ref.putFile(photoUri!!)
                    .addOnSuccessListener { 
                        ref.downloadUrl.addOnSuccessListener { uri ->
                            uploadedPhotoUrl = uri.toString()
                            Toast.makeText(this, "Foto subida correctamente", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al subir la foto: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            } else {
                Toast.makeText(this, "No se tomó ninguna foto", Toast.LENGTH_SHORT).show()
            }
        }

    // 💾 Guardar cliente
    private fun setupSaveButton() {
        binding.aceptar.setOnClickListener {

            if (binding.cliente.text.isNullOrEmpty() || selectedPaymentDate == null) {
                Toast.makeText(this, "Completa los campos obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (uploadedPhotoUrl == null) {
                Toast.makeText(this, "Espera a que la foto termine de subirse", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val now = Timestamp(Date())

            val cliente = hashMapOf(
                "nombre" to binding.cliente.text.toString(),
                "contactoCel" to binding.phone.text.toString(),
                "contactoEmail" to binding.emailedittext.text.toString(),
                "observaciones" to binding.observacionesEditText.text.toString(),
                "diasActivoMes" to 1,
                "fechaAlta" to now,
                "fechaPago" to selectedPaymentDate,
                "pago" to binding.checkBox.isChecked,
                "pagoAnterior" to now,
                "fotoLoc" to uploadedPhotoUrl
            )

            db.collection("clientes")
                .add(cliente)
                .addOnSuccessListener { 
                    Toast.makeText(this, "Cliente agregado", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { 
                    Toast.makeText(this, "Error al guardar", Toast.LENGTH_SHORT).show()
                }
        }
    }
}