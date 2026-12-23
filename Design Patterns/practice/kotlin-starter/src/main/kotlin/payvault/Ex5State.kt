package payvault

// Exercise 5 - Lesson 14: the complete transfer lifecycle as one pure function
sealed interface TxState {
    data object Draft : TxState
    data object Authorizing : TxState
    data class Challenge3DS(val url: String) : TxState
    data class Settled(val txId: String) : TxState
    data class Failed(val reason: String) : TxState
}

sealed interface TxEvent {
    data object Submit : TxEvent
    data class Require3DS(val url: String) : TxEvent
    data class Approve(val txId: String) : TxEvent
    data class Decline(val reason: String) : TxEvent
}

// Draft -Submit-> Authorizing -Require3DS-> Challenge3DS
// Authorizing or Challenge3DS -Approve-> Settled, -Decline-> Failed
// Everything else: throw IllegalStateException
fun reduce(state: TxState, event: TxEvent): TxState =
    TODO("write an exhaustive when without an else on the state")
