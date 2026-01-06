package com.example.redsbars.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableRow
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.redsbars.NewCustomerActivity
import com.example.redsbars.R
import com.example.redsbars.databinding.FragmentClientesBinding
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*


class ClientesFragment : Fragment() {

    private val db = Firebase.firestore
    private var _binding: FragmentClientesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentClientesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupClientsTable()
        val button = binding.button
        button.setOnClickListener {
            val intent = Intent(requireContext(), NewCustomerActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupClientsTable() {

        db.collection("clientes")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {

                    val row = layoutInflater
                        .inflate(R.layout.table_row, binding.tableLayout, false) as TableRow

                    val nameTv = row.findViewById<TextView>(R.id.nameTextView)
                    val phoneTv = row.findViewById<TextView>(R.id.cellphoneTextView)
                    val daysTv = row.findViewById<TextView>(R.id.activeDaysTextView)
                    val paymentTv = row.findViewById<TextView>(R.id.paymentTextView)
                    val notesTv = row.findViewById<TextView>(R.id.notesTextView)

                    val name = document.getString("nombre") ?: "-"
                    val phone = document.getString("contactoCel") ?: "-"
                    val isPaid = document.getBoolean("pago") ?: false
                    val notes = document.getString("observaciones") ?: "-"
                    val activeDays = document.getLong("diasActivoMes") ?: 0

                    nameTv.text = name
                    phoneTv.text = phone
                    paymentTv.text = if (isPaid) "Pagado" else "Pendiente"
                    if (isPaid) {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_paid)
                    } else {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_unpaid)
                    }

                    notesTv.text = notes
                    daysTv.text = activeDays.toString()
                    binding.tableLayout.addView(row)
                }
            }
            .addOnFailureListener {
                it.printStackTrace()
            }
    }

    private fun calculateActiveDays(timestamp: Timestamp?): Int {
        if (timestamp == null) return 0

        val start = timestamp.toDate()
        val now = Date()
        val diff = now.time - start.time
        return (diff / (1000 * 60 * 60 * 24)).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
