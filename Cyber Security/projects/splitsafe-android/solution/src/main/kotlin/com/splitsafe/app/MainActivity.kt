package com.splitsafe.app

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

/** Shows the balances. A link can prepare a payment: https://splitsafe.example/pay?to=2&cents=1250 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No picture of the balances in the app overview, in screenshots or recordings
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.main)
        val message = findViewById<TextView>(R.id.message)
        val confirm = findViewById<Button>(R.id.confirm)
        message.text = "Berlin trip: you owe Ben 12.50"
        findViewById<Button>(R.id.login).setOnClickListener { Session(this).login("tok_demo_4711") }   // a real app asks the server
        findViewById<Button>(R.id.logout).setOnClickListener { Session(this).logout() }

        // A link comes from a stranger. It may prepare a payment, but only a tap may send it.
        val (to, cents) = intent.data?.let(::readPayment) ?: return
        message.text = "Pay %d.%02d to user %d?".format(cents / 100, cents % 100, to)
        confirm.visibility = View.VISIBLE
        confirm.setOnClickListener {
            confirm.setOnClickListener(null)
            confirm.visibility = View.GONE
            AppGraph.payments.pay(to, cents)
            message.text = "Paid"
        }
    }

    private fun readPayment(link: Uri): Pair<Long, Long>? {
        if (link.isOpaque) return null
        val to = link.getQueryParameter("to")?.toLongOrNull()?.takeIf { it > 0 } ?: return null
        val cents = link.getQueryParameter("cents")?.toLongOrNull()?.takeIf { it in 1..MAX_CENTS } ?: return null
        return to to cents
    }

    private companion object { const val MAX_CENTS = 100_000L }
}
