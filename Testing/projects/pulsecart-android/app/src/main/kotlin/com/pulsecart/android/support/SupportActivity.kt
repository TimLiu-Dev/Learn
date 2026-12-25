package com.pulsecart.android.support

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.pulsecart.android.R

/**
 * "Contact support": an old-style screen with an XML layout and no Compose. Many apps still have screens like this.
 * It is here to practise Espresso (lesson 0016). The message is not really sent anywhere.
 */
class SupportActivity : ComponentActivity(R.layout.activity_support) {
    private var topic: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        findViewById<RecyclerView>(R.id.support_topics).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = TopicAdapter(resources.getStringArray(R.array.support_topics).toList(), ::choose)
        }
        findViewById<Button>(R.id.support_send).setOnClickListener { send() }
        // Turning the phone builds the screen again. Text fields remember their text, our own variables do not.
        savedInstanceState?.getString(TOPIC)?.let(::choose)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(TOPIC, topic)
    }

    private fun choose(chosen: String) {
        topic = chosen
        findViewById<TextView>(R.id.support_topic).text = getString(R.string.support_topic, chosen)
    }

    private fun send() {
        val errorView = findViewById<TextView>(R.id.support_error)
        val sentView = findViewById<TextView>(R.id.support_sent)
        errorView.visibility = View.GONE
        sentView.text = ""

        val error = when {
            topic == null -> getString(R.string.support_no_topic)
            textOf(R.id.support_order).isEmpty() -> getString(R.string.support_no_order)
            textOf(R.id.support_message).length < MIN_MESSAGE -> getString(R.string.support_short_message, MIN_MESSAGE)
            else -> null
        }
        if (error != null) {
            errorView.text = error
            errorView.visibility = View.VISIBLE
        } else {
            sentView.text = getString(R.string.support_sent, topic)
        }
    }

    /** What the user typed, without spaces at the start and the end. */
    private fun textOf(id: Int) = findViewById<EditText>(id).text.toString().trim()

    private companion object {
        const val TOPIC = "topic"
        const val MIN_MESSAGE = 10
    }
}

/** A RecyclerView only creates the rows that fit on the screen. A row further down does not exist until you scroll. */
private class TopicAdapter(private val topics: List<String>, private val onChoose: (String) -> Unit) :
    RecyclerView.Adapter<TopicAdapter.Row>() {

    class Row(val text: TextView) : RecyclerView.ViewHolder(text)

    override fun getItemCount() = topics.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Row(LayoutInflater.from(parent.context).inflate(R.layout.item_support_topic, parent, false) as TextView)

    override fun onBindViewHolder(row: Row, position: Int) {
        row.text.text = topics[position]
        row.text.setOnClickListener { onChoose(topics[position]) }
    }
}
