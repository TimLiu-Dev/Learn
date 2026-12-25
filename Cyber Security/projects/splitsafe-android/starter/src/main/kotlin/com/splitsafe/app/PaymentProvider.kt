package com.splitsafe.app

import java.net.HttpURLConnection
import java.net.URL

/** Asks for the status of a payment. */
class PaymentProvider {
    fun status(paymentId: Long): Int {
        val connection = URL("https://pay.example.com/payments/$paymentId").openConnection() as HttpURLConnection
        connection.setRequestProperty("Authorization", "Bearer $KEY")
        return connection.responseCode
    }

    private companion object { const val KEY = "demo_live_51kfm20xqpz8w7v3n6tr" }
}
