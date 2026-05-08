package com.example.redsbars.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.redsbars.ScanCustomerActivity
import com.example.redsbars.databinding.FragmentHomeBinding
import com.example.redsbars.ui.model.PaymentUser
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import com.example.redsbars.ui.CustomerActivity
import org.json.JSONObject
import android.util.Log
import androidx.compose.material3.TimePickerState
import com.example.redsbars.PaymentData


class HomeFragment : Fragment() {

    private val db = Firebase.firestore

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val TAG = "QR_DEBUG"

    var today_clients:Int = 0


    private val scannerResult = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPaymentsTable()
        loadTotalClients()
        loadNewClientsThisMonth()

        val buttonPagos = binding.datosPago
        buttonPagos.setOnClickListener {
            val intent = Intent(requireContext(), PaymentData::class.java)
            startActivity(intent)
        }

        val button = binding.scanner
        button.setOnClickListener {
           val options = ScanOptions()
            options.setPrompt("Scan a QR code")
            options.setBeepEnabled(true)
            options.setOrientationLocked(true)
            options.setCaptureActivity(CaptureActivity::class.java)

            barcodeLauncher.launch(options)
        }
    }
    private fun registerCheckIn(clientId: String) {
        Log.d(TAG, "registerCheckIn() called with clientId=$clientId")

        val db = FirebaseFirestore.getInstance()
        val clientRef = db.collection("clientes").document(clientId)

        val today = LocalDate.now()
        val todayStr = today.toString() // 2026-01-06
        val monthStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))


        db.runTransaction { transaction ->
            val snap = transaction.get(clientRef)

            val lastCheck = snap.getString("ultimoCheckin")
            val storedMonth = snap.getString("mesActividad")
            var diasActivos = snap.getLong("diasActivoMes") ?: 0

            // 🔄 Nuevo mes → reset
            if (storedMonth != monthStr) {
                diasActivos = 0
            }

            // 🚫 Ya vino hoy → no sumar
            if (lastCheck == todayStr) {
                return@runTransaction null
            }

            // ✅ Nuevo día válido
            diasActivos++
            today_clients++

            transaction.update(
                clientRef,
                mapOf(
                    "diasActivoMes" to diasActivos,
                    "ultimoCheckin" to todayStr,
                    "mesActividad" to monthStr
                )
            )

            null
        }.addOnSuccessListener {
            Log.d(TAG, "Check-in OK for clientId=$clientId")
            goToCustomer(clientId)
        }.addOnFailureListener { e ->
            Log.e(TAG, "Check-in FAILED", e)
        }
    }

    private fun goToCustomer(clientId: String) {
        Log.d(TAG, "goToCustomer() called with clientId=$clientId")
        val intent = Intent(requireContext(), CustomerActivity::class.java)
        intent.putExtra("clientId", clientId)
        startActivity(intent)
    }

    private val barcodeLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents != null) {

            Log.d(TAG, "QR RAW CONTENT: ${result.contents}")

            val json = JSONObject(result.contents)
            val clientId = json.getString("clientId")

            Log.d(TAG, "CLIENT ID FROM QR: $clientId")

            registerCheckIn(clientId)

        } else {
            Log.d(TAG, "QR scan cancelled")
            Toast.makeText(requireContext(), "Escaneo cancelado", Toast.LENGTH_LONG).show()
        }
    }



    private fun setupPaymentsTable() {

        val users = mutableListOf<PaymentUser>()

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, 7)
        val limitDate = Timestamp(calendar.time)

        db.collection("clientes")
            .whereEqualTo("pago", false)
            .whereLessThanOrEqualTo("fechaPago", limitDate)
            .orderBy("fechaPago")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {

                    val name = document.getString("nombre") ?: "Sin nombre"
                    val dueDate = document.getTimestamp("fechaPago")
                    val contact = document.getString("contactoCel") ?: "-"
                    val isPaid = document.getBoolean("pago") ?: false

                    updatePaymentStatusIfExpired(
                        documentId = document.id,
                        dueDate = dueDate,
                        isPaid = isPaid
                    )

                    users.add(
                        PaymentUser(
                            name = name,
                            dueDate = dueDate,
                            contact = contact,
                            isPaid = false
                        )
                    )
                }

                binding.rvPayments.apply {
                    layoutManager = LinearLayoutManager(requireContext())
                    adapter = PaymentsAdapter(users)
                }
            }
            .addOnFailureListener {
                it.printStackTrace()
            }
    }

    private fun updatePaymentStatusIfExpired(
        documentId: String,
        dueDate: Timestamp?,
        isPaid: Boolean
    ) {
        if (dueDate == null) return

        val now = Timestamp(Date())

        if (dueDate < now && isPaid) {
            db.collection("clientes")
                .document(documentId)
                .update("pago", false)
                .addOnFailureListener {
                    it.printStackTrace()
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadTotalClients() {
        db.collection("clientes")
            .get()
            .addOnSuccessListener { result ->
                val totalClients = result.size()
                binding.tvClientsCount.text = totalClients.toString()
            }
            .addOnFailureListener {
                it.printStackTrace()
                binding.tvClientsCount.text = "0"
            }
    }

    private fun loadTodayClients(){
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)

        val hoy = LocalDate.now().toString()

    }


    private fun loadNewClientsThisMonth() {

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)

        val startOfMonth = Timestamp(calendar.time)

        db.collection("clientes")
            .whereGreaterThanOrEqualTo("fechaAlta", startOfMonth)
            .get()
            .addOnSuccessListener { result ->
                val newClients = result.size()
                binding.newClientsMonth.text = newClients.toString()
            }
            .addOnFailureListener {
                it.printStackTrace()
                binding.newClientsMonth.text = "0"
            }
    }

}
