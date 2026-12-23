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
    when (state) {
        TxState.Draft -> if (event is TxEvent.Submit) TxState.Authorizing else illegal(state, event)
        TxState.Authorizing, is TxState.Challenge3DS -> when (event) {
            is TxEvent.Require3DS ->
                if (state is TxState.Authorizing) TxState.Challenge3DS(event.url) else illegal(state, event)
            is TxEvent.Approve -> TxState.Settled(event.txId)
            is TxEvent.Decline -> TxState.Failed(event.reason)
            TxEvent.Submit -> illegal(state, event)
        }
        is TxState.Settled, is TxState.Failed -> illegal(state, event)
    }

private fun illegal(state: TxState, event: TxEvent): Nothing = error("Illegal: $state + $event")
