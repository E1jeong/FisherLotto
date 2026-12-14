package com.queentech.domain.model.billing

data class SubscriptionProduct(
    val productId: String,
    val formattedPrice: String,
    val billingPeriod: String,
)
