package com.example.redsbars.ui

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TableRow
import android.widget.TextView
import com.example.redsbars.R
import com.example.redsbars.databinding.FragmentPaymentsBinding
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

    private fun isSameDay(d1: Date, d2: Date): Boolean {
        val c1 = Calendar.getInstance().apply { time = d1 }
        val c2 = Calendar.getInstance().apply { time = d2 }

        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPaymentsTable()
    }

    var totalmes: Int = 0

    private fun setupPaymentsTable() {
        totalmes=0

        while (binding.tableLayout.childCount > 1) {
            binding.tableLayout.removeViewAt(1)
        }


        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        db.collection("clientes")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {

                    val row = layoutInflater
                        .inflate(
                            R.layout.table_payments_row,
                            binding.tableLayout,
                            false
                        ) as TableRow

                    val nameTv = row.findViewById<TextView>(R.id.nameTextView)
                    val phoneTv = row.findViewById<TextView>(R.id.cellphoneTextView)
                    val paymentTv = row.findViewById<TextView>(R.id.paymentTextView)
                    val prevPayTv = row.findViewById<TextView>(R.id.pagoantTextView)
                    val nextPayTv = row.findViewById<TextView>(R.id.nextPayTextView)
                    val cantPagoTv = row.findViewById<TextView>(R.id.cantPagoTextView)

                    val btnPagoRealizado =
                        row.findViewById<ImageButton>(R.id.btnPagoRealizado)

                    val name = document.getString("nombre") ?: "-"
                    val phone = document.getString("contactoCel") ?: "-"
                    val isPaidFromDb = document.getBoolean("pago") ?: false
                    var isPaid = isPaidFromDb
                    val cantPago = document.getString("cantidadPago") ?: "-"

                    val cantPagoConv = cantPago.toIntOrNull() ?: 0
                    totalmes=totalmes+cantPagoConv


                    val fechaPagoTs = document.getTimestamp("fechaPago")
                    val hoy = Date()



                    if (fechaPagoTs != null && isPaidFromDb) {
                        val fechaPago = fechaPagoTs.toDate()

                        // Si la fecha de pago ya pasó (es antes de 'hoy') o es hoy mismo
                        if (fechaPago.before(hoy) || isSameDay(fechaPago, hoy)) {
                            isPaid = false
                            db.collection("clientes")
                                .document(document.id)
                                .update("pago", false)
                                .addOnSuccessListener {
                                    // Opcional: registrar en logs que se actualizó
                                }
                        }
                    }
                    nameTv.text = name
                    phoneTv.text = phone
                    cantPagoTv.text = cantPago
                    paymentTv.text = if (isPaid) "Pagado" else "Pendiente"

                    if (isPaid) {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_paid)
                        btnPagoRealizado.visibility = View.GONE
                    } else {
                        paymentTv.setBackgroundResource(R.drawable.bg_status_unpaid)
                        btnPagoRealizado.visibility = View.VISIBLE
                    }

                    val prevPagoTs = document.getTimestamp("pagoAnterior")
                    prevPayTv.text = if (prevPagoTs != null) {
                        dateFormat.format(prevPagoTs.toDate())
                    } else {
                        "-"
                    }

                    val nextPagoTs = document.getTimestamp("fechaPago")
                    nextPayTv.text = if (nextPagoTs != null) {
                        dateFormat.format(nextPagoTs.toDate())
                    } else {
                        "-"
                    }
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.MONTH, 1)

                    btnPagoRealizado.setOnClickListener {
                        val now = Timestamp(Date())

                        val calendar = Calendar.getInstance()
                        calendar.time = Date()
                        calendar.add(Calendar.MONTH, 1)

                        val nextMonth = Timestamp(calendar.time)

                        db.collection("clientes")
                            .document(document.id)
                            .update(
                                mapOf(
                                    "pago" to true,
                                    "pagoAnterior" to now,
                                    "fechaPago" to nextMonth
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
                binding.totalmes.text = totalmes.toString()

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
