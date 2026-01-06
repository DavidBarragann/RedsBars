package com.example.redsbars.ui

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableRow
import android.widget.TextView
import com.example.redsbars.NewCustomerActivity
import com.example.redsbars.R
import com.example.redsbars.databinding.FragmentClientesBinding
import com.example.redsbars.databinding.FragmentPaymentsBinding
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Locale
import com.google.firebase.Timestamp
import java.util.Date


class PaymentsFragment : Fragment() {

    private val db = Firebase.firestore
    private var _binding: FragmentPaymentsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPaymentsTable()
    }

    private fun setupPaymentsTable() {

        binding.tableLayout.removeAllViews()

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
                    val btnPagoRealizado = row.findViewById<View>(R.id.btnPagoRealizado)

                    val name = document.getString("nombre") ?: "-"
                    val phone = document.getString("contactoCel") ?: "-"
                    val isPaid = document.getBoolean("pago") ?: false
                    val notes = document.getString("observaciones") ?: "-"
                    val activeDays = document.getLong("diasActivoMes") ?: 0

                    nameTv.text = name
                    phoneTv.text = phone
                    daysTv.text = activeDays.toString()
                    notesTv.text = notes
                    paymentTv.text = if (isPaid) "Pagado" else "Pendiente"

                    // 🎨 Estatus visual
                    if (isPaid) {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_paid)
                        btnPagoRealizado.visibility = View.GONE
                    } else {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_unpaid)
                        btnPagoRealizado.visibility = View.VISIBLE
                    }

                    // ✅ Botón "Pago realizado"
                    btnPagoRealizado.setOnClickListener {
                        db.collection("clientes")
                            .document(document.id)
                            .update(
                                mapOf(
                                    "pago" to true,
                                    "pagoAnterior" to Timestamp(Date())
                                )
                            )
                            .addOnSuccessListener {
                                setupPaymentsTable()
                            }
                            .addOnFailureListener {
                                it.printStackTrace()
                            }
                    }

                    binding.tableLayout.addView(row)
                }
            }
            .addOnFailureListener {
                it.printStackTrace()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
