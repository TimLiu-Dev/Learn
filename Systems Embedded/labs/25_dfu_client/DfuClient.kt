package dev.lab.dfu

import android.bluetooth.BluetoothDevice
import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.BufferOverflow
import no.nordicsemi.android.mcumgr.ble.McuMgrBleTransport
import no.nordicsemi.android.mcumgr.dfu.FirmwareUpgradeCallback
import no.nordicsemi.android.mcumgr.dfu.FirmwareUpgradeController
import no.nordicsemi.android.mcumgr.dfu.mcuboot.FirmwareUpgradeManager
import no.nordicsemi.android.mcumgr.dfu.mcuboot.FirmwareUpgradeManager.Mode
import no.nordicsemi.android.mcumgr.dfu.mcuboot.FirmwareUpgradeManager.Settings
import no.nordicsemi.android.mcumgr.dfu.mcuboot.FirmwareUpgradeManager.State
import no.nordicsemi.android.mcumgr.exception.McuMgrException
import no.nordicsemi.android.mcumgr.image.McuMgrImage

sealed interface DfuEvent {
    data class Step(val name: String) : DfuEvent
    data class Progress(val percent: Int) : DfuEvent
    data object Done : DfuEvent
    data class Failed(val step: String, val reason: String) : DfuEvent
}

/** Installs a signed image. Collect the flow to start. Cancel the collector to stop the update. */
fun installFirmware(context: Context, device: BluetoothDevice, signedImage: ByteArray): Flow<DfuEvent> =
    callbackFlow {
        val transport = McuMgrBleTransport(context, device)
        val manager = FirmwareUpgradeManager(transport)
        manager.setFirmwareUpgradeCallback(object : FirmwareUpgradeCallback<State> {
            override fun onUpgradeStarted(controller: FirmwareUpgradeController) = Unit
            override fun onStateChanged(prevState: State, newState: State) {
                trySend(DfuEvent.Step(newState.name))
            }
            override fun onUploadProgressChanged(bytesSent: Int, imageSize: Int, timestamp: Long) {
                trySend(DfuEvent.Progress(percent(bytesSent, imageSize)))
            }
            override fun onUpgradeCompleted() {
                trySend(DfuEvent.Done)
                close()
            }
            override fun onUpgradeFailed(state: State, error: McuMgrException) {
                trySend(DfuEvent.Failed(state.name, error.message ?: error.javaClass.simpleName))
                close()
            }
            override fun onUpgradeCanceled(state: State) {
                close()
            }
        })

        // Boot the new image once as a trial. Confirm it only after we can talk to it again.
        manager.setMode(Mode.TEST_AND_CONFIRM)
        try {
            McuMgrImage.fromBytes(signedImage) // is this an MCUboot image at all? Fail before any radio traffic
            manager.start(signedImage, Settings.Builder().setEstimatedSwapTime(10_000).build())
        } catch (e: McuMgrException) {
            trySend(DfuEvent.Failed("FILE", "This is not a signed MCUboot image"))
            close()
        }
        awaitClose {
            if (manager.isInProgress) manager.cancel()
            transport.release()
        }
    }.buffer(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST) // old progress is worthless

internal fun percent(done: Int, total: Int): Int =
    if (total <= 0) 0 else (done.toLong() * 100 / total).toInt()
