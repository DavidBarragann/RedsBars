package com.example.redsbars.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TableRow
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.redsbars.NewCustomerActivity
import com.example.redsbars.R
import com.example.redsbars.databinding.FragmentClientesBinding
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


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
        checkMonthlyReset {
            setupClientsTable()
        }
        binding.button.setOnClickListener {
            startActivity(Intent(requireContext(), NewCustomerActivity::class.java))
        }
    }

    private fun setupClientsTable() {
        while (binding.tableLayout.childCount > 1) {
            binding.tableLayout.removeViewAt(1)
        }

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
                    val btnDelete = row.findViewById<ImageButton>(R.id.btnDelete)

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
                    paymentTv.setBackgroundResource(
                        if (isPaid) R.drawable.bg_status_paid
                        else R.drawable.bg_status_unpaid
                    )

                    row.setOnClickListener {
                        val intent = Intent(requireContext(), CustomerActivity::class.java)
                        intent.putExtra("clientId", document.id)
                        startActivity(intent)
                    }

                    // 🗑 BOTÓN ELIMINAR
                    btnDelete.setOnClickListener {

                        // Evita que el click abra la activity
                        it.isClickable = true

                        AlertDialog.Builder(requireContext())
                            .setTitle("Eliminar cliente")
                            .setMessage("¿Estás seguro de eliminar a \"$name\"?\nEsta acción no se puede deshacer.")
                            .setPositiveButton("Eliminar") { _, _ ->

                                db.collection("clientes")
                                    .document(document.id)
                                    .delete()
                                    .addOnSuccessListener {
                                        setupClientsTable()
                                    }
                                    .addOnFailureListener {
                                        it.printStackTrace()
                                    }
                            }
                            .setNegativeButton("Cancelar", null)
                            .show()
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
    private fun checkMonthlyReset(onFinished: () -> Unit) {

        val dateFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val currentMonth = dateFormat.format(Date())

        val configRef = db.collection("config").document("stats")

        configRef.get().addOnSuccessListener { doc ->

            val lastReset = doc.getString("lastResetMonth")

            if (lastReset != currentMonth) {

                // Nuevo mes → reset
                db.collection("clientes")
                    .get()
                    .addOnSuccessListener { result ->

                        val batch = db.batch()

                        for (document in result) {
                            val ref = document.reference
                            batch.update(ref, "diasActivoMes", 0)
                        }

                        batch.commit().addOnSuccessListener {

                            // Guardamos mes nuevo
                            configRef.set(
                                mapOf("lastResetMonth" to currentMonth)
                            )

                            onFinished()
                        }
                    }

            } else {
                // Mismo mes
                onFinished()
            }
        }
    }
}
