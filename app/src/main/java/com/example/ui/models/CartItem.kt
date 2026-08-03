package com.example.ui.models

data class CartItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val price: Double,
    val qty: Int = 1
) {
    val total: Double get() = price * qty
}
