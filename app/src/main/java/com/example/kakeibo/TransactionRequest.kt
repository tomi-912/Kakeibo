package com.example.kakeibo

data class TransactionRequest(
    val user_id: Int,
    val type_id: Int,
    val category_id: Int,
    val source_id: Int,
    val transaction_date: String,
    val store_name: String,
    val amount: Int
)