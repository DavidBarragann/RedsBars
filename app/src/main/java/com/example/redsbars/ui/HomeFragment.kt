package com.example.redsbars.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.redsbars.databinding.FragmentHomeBinding
import com.example.redsbars.ui.model.PaymentUser
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.firestore
import java.util.Calendar
import java.util.Date



class HomeFragment : Fragment() {

    private val db = Firebase.firestore

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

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
