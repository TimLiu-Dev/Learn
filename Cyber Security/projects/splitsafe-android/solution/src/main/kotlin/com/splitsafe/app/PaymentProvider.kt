package com.splitsafe.app

import java.net.HttpURLConnection
import java.net.URL

/** Asks our own server for the status of a payment. Only the server has the key of the payment provider. */
class PaymentProvider(private val session: Session) {
    fun status(paymentId: Long): Int {
        val connection = URL("${AppGraph.server}/payments/$paymentId/status").openConnection() as HttpURLConnection
        connection.setRequestProperty("Authorization", "Bearer ${session.token()}")
        return connection.responseCode
    }
}
