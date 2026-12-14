package shop

actual val platformName: String = "Wasm (JS host)"

actual fun newOrderId(): String = randomUUID()

// The body of js(...) is JavaScript, run by the host. Node.js and browsers both have crypto.randomUUID().
@OptIn(ExperimentalWasmJsInterop::class)
private fun randomUUID(): String = js("crypto.randomUUID()")
