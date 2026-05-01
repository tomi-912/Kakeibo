package com.example.kakeibo

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @POST("transactions")
    suspend fun createTransaction(@Body request: TransactionRequest): Response<TransactionResponse>
}

// レスポンス用のデータ構造もここに書いておくと楽です
data class TransactionResponse(
    val id: Int,
    val status: String
)