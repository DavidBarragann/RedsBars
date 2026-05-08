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
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat


class NewCustomerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewCustomerBinding
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private var selectedPaymentDate: Timestamp? = null
    private var photoUri: Uri = Uri.EMPTY
    private var uploadedPhotoUrl: String? = null

    private val CAMERA_PERMISSION_CODE = 1001


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewCustomerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDatePicker()
        setupCamera()
        setupSaveButton()

        binding.atras.setOnClickListener { finish() }
    }

    // 📅 Fecha de pago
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
            if (tienePermisoCamara()) {
                abrirCamara()
            } else {
                pedirPermisoCamara()
            }
        }
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile(
            "cliente_",
            ".jpg",
            cacheDir
        ).apply { deleteOnExit() }

        return FileProvider.getUriForFile(
            this,
            "com.example.redsbars.provider",
            tmpFile
        )
    }
    private fun tienePermisoCamara(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun pedirPermisoCamara() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_CODE
        )
    }
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                abrirCamara()
            } else {
                Toast.makeText(
                    this,
                    "Se necesita permiso de cámara",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun abrirCamara() {
        photoUri = getTmpFileUri()
        cameraLauncher.launch(photoUri)
    }


    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && photoUri != null) {
                binding.profileImage.setImageURI(photoUri)

                val ref = storage.reference
                    .child("clientes/${UUID.randomUUID()}.jpg")

                ref.putFile(photoUri!!)
                    .addOnSuccessListener {
                        ref.downloadUrl.addOnSuccessListener { uri ->
                            uploadedPhotoUrl = uri.toString()
                            Toast.makeText(
                                this,
                                "Foto subida correctamente",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Error al subir foto",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }

    // 💾 Guardar cliente
    private fun setupSaveButton() {
        binding.aceptar.setOnClickListener {

            if (
                binding.cliente.text.isNullOrBlank() ||
                selectedPaymentDate == null ||
                uploadedPhotoUrl == null
            ) {
                Toast.makeText(
                    this,
                    "Completa todos los campos obligatorios",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val now = Timestamp(Date())

            val cliente = hashMapOf(
                "nombre" to binding.cliente.text.toString(),
                "contactoCel" to binding.phone.text.toString(),
                "contactoEmail" to binding.emailedittext.text.toString(),
                "observaciones" to binding.observacionesEditText.text.toString(),
                "diasActivoMes" to 0,
                "fechaAlta" to now,
                "fechaPago" to selectedPaymentDate,
                "pago" to binding.checkBox.isChecked,
                "pagoAnterior" to now,
                "fotoLoc" to uploadedPhotoUrl
            )

            db.collection("clientes")
                .add(cliente)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "Cliente creado correctamente",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(
                        this,
                        "Error al guardar cliente",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }
}
