package com.example.redsbars

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.redsbars.ui.CustomerActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors



class ScanCustomerActivity : AppCompatActivity() {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan_customer)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                1001
            )
        }
    }


    private fun handleQrResult(qrText: String) {
        try {
            val json = JSONObject(qrText)
            val clientId = json.getString("clientId")

            runOnUiThread {
                registerCheckIn(clientId)
            }

        } catch (e: Exception) {
            runOnUiThread {
            }
        }
    }


    private fun registerCheckIn(clientId: String) {
        val db = FirebaseFirestore.getInstance()

        val today = LocalDate.now()
        val todayStr = today.toString()
        val monthStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))

        val clientRef = db.collection("clientes").document(clientId)
        val statsRef = db.collection("stats").document("daily")

        db.runTransaction { transaction ->
            val snap = transaction.get(clientRef)

            val lastCheck = snap.getString("ultimoCheckin")
            val storedMonth = snap.getString("mesActividad")
            var diasActivos = snap.getLong("diasActivosMes") ?: 0

            if (storedMonth != monthStr) {
                diasActivos = 0
                transaction.update(clientRef, "mesActividad", monthStr)
            }

            if (lastCheck != todayStr) {
                diasActivos++

                transaction.update(clientRef, mapOf(
                    "diasActivosMes" to diasActivos,
                    "ultimoCheckin" to todayStr
                ))

                val statsSnap = transaction.get(statsRef)
                val statsDate = statsSnap.getString("date")
                var todayClients = statsSnap.getLong("todayClients") ?: 0

                if (statsDate != todayStr) {
                    todayClients = 0
                }

                todayClients++

                transaction.set(statsRef, mapOf(
                    "date" to todayStr,
                    "todayClients" to todayClients
                ), SetOptions.merge())
            }
        }.addOnSuccessListener {
            goToCustomer(clientId)
        }.addOnFailureListener {
        }
    }

    private fun goToCustomer(clientId: String) {
        val intent = Intent(this, CustomerActivity::class.java)
        intent.putExtra("clientId", clientId)
        startActivity(intent)
        finish()
    }

    // FIX: Shut down the executor to prevent thread leaks and improve app stability.
    override fun onDestroy() {
        super.onDestroy()
    }
}