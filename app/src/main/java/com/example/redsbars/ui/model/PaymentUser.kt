package com.example.redsbars.ui.model

import com.google.firebase.Timestamp

data class PaymentUser(
    val name: String = "",
    val dueDate: Timestamp?,
    val contact: String = "",
    val isPaid: Boolean = false
)
