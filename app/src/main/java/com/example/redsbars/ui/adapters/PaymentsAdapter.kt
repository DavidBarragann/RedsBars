package com.example.redsbars.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.redsbars.R
import com.example.redsbars.ui.model.PaymentUser
import java.text.SimpleDateFormat
import java.util.Locale

class PaymentsAdapter(
    private val items: List<PaymentUser>
) : RecyclerView.Adapter<PaymentsAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.tvName)
        val dueDate: TextView = itemView.findViewById(R.id.tvDueDate)
        val status: TextView = itemView.findViewById(R.id.tvStatus)
        val contact: TextView = itemView.findViewById(R.id.tvContact)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_payment_row, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.name.text = item.name
        holder.dueDate.text = formatTimestamp(item.dueDate)
        holder.contact.text = item.contact

        if (item.isPaid) {
            holder.status.text = "Pagado"
            holder.status.background =
                ContextCompat.getDrawable(holder.itemView.context, R.drawable.bg_status_paid)
        } else {
            holder.status.text = "No pagado"
            holder.status.background =
                ContextCompat.getDrawable(holder.itemView.context, R.drawable.bg_status_unpaid)
        }
    }

    override fun getItemCount(): Int = items.size

    fun formatTimestamp(timestamp: com.google.firebase.Timestamp?): String {
        if (timestamp == null) return "-"

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(timestamp.toDate())
    }

}
