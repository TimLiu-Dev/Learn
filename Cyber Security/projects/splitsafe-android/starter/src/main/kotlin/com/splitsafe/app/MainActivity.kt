package com.splitsafe.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView

/** Shows the balances. A link can prepare a payment: https://splitsafe.example/pay?to=2&cents=1250 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.main)
        val message = findViewById<TextView>(R.id.message)
        val confirm = findViewById<Button>(R.id.confirm)
        message.text = "Berlin trip: you owe Ben 12.50"
        findViewById<Button>(R.id.login).setOnClickListener { Session(this).login("tok_demo_4711") }   // a real app asks the server
        findViewById<Button>(R.id.logout).setOnClickListener { Session(this).logout() }

        val link = intent.data ?: return
        val to = link.getQueryParameter("to")!!.toLong()
        val cents = link.getQueryParameter("cents")!!.toLong()
        AppGraph.payments.pay(to, cents)
        message.text = "Paid $cents cents to user $to"
        confirm.visibility = View.GONE
    }
}
