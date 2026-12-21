package com.doomendsells.app.sync

import com.doomendsells.app.data.OrderEntity
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class OrderUpload(
    val localOrderId: Long,
    val createdAt: Long,
    val total: Long
)

data class OrderUploadResponse(val serverOrderId: String)

interface StoreApi {
    @POST("v1/orders")
    suspend fun uploadOrder(@Body order: OrderUpload): OrderUploadResponse

    companion object {
        fun create(baseUrl: String): StoreApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StoreApi::class.java)
    }
}
