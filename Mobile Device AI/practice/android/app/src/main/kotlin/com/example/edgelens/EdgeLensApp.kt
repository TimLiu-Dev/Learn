package com.example.edgelens

import android.app.Application

/** Lives as long as the process, so the model survives rotation. */
class EdgeLensApp : Application() {
    val textModel: TextModel by lazy { FakeTextModel() }
}
