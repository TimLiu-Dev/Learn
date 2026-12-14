package shop

import java.util.UUID

actual val platformName: String = "JVM " + System.getProperty("java.version")

actual fun newOrderId(): String = UUID.randomUUID().toString()
