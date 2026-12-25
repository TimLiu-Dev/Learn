package com.example.edgelens

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** The rest of the app knows only this interface. Each lesson adds a new implementation. */
interface TextModel {
    /** Emits small pieces of text. Collecting starts the model, cancelling stops it. */
    fun answer(prompt: String): Flow<String>
}

/** Behaves like a real model: slow start, then one token every 30 ms. */
class FakeTextModel : TextModel {
    override fun answer(prompt: String): Flow<String> = flow {
        delay(600)
        val text = "This is a fake answer to \"$prompt\". It shows streaming without a real model. " +
            "Rotate the phone or press Stop while it is running."
        for (token in text.split(Regex("(?<= )"))) {
            emit(token)
            delay(30)
        }
    }
}
