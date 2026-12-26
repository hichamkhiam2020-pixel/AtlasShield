package com.example.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class VpnStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class VpnTelemetry(
    val status: VpnStatus = VpnStatus.DISCONNECTED,
    val activeGatewayName: String = "",
    val activeGatewayIp: String = "1.1.1.1",
    val connectedSinceMs: Long = 0L,
    val bytesOut: Long = 0L,
    val bytesIn: Long = 0L,
    val queriesAllowed: Int = 0,
    val queriesBlocked: Int = 0,
    val sparklineSamples: List<Float> = List(20) { 0f },
    val errorMessage: String? = null,
)

object VpnRuntimeState {
    private val _telemetry = MutableStateFlow(VpnTelemetry())
    val telemetry: StateFlow<VpnTelemetry> = _telemetry.asStateFlow()

    fun setConnecting(gatewayName: String, gatewayIp: String) {
        _telemetry.update {
            it.copy(
                status = VpnStatus.CONNECTING,
                activeGatewayName = gatewayName,
                activeGatewayIp = gatewayIp,
                errorMessage = null,
            )
        }
    }

    fun setConnected(gatewayName: String, gatewayIp: String) {
        _telemetry.update {
            it.copy(
                status = VpnStatus.CONNECTED,
                activeGatewayName = gatewayName,
                activeGatewayIp = gatewayIp,
                connectedSinceMs = System.currentTimeMillis(),
                errorMessage = null,
            )
        }
    }

    fun setDisconnected() {
        _telemetry.update {
            it.copy(
                status = VpnStatus.DISCONNECTED,
                connectedSinceMs = 0L,
                errorMessage = null,
                sparklineSamples = List(20) { 0f },
            )
        }
    }

    fun setError(message: String) {
        _telemetry.update {
            it.copy(
                status = VpnStatus.ERROR,
                connectedSinceMs = 0L,
                errorMessage = message,
            )
        }
    }

    fun addTraffic(outDelta: Long, inDelta: Long, blocked: Boolean) {
        _telemetry.update { current ->
            val pulse = ((outDelta + inDelta).coerceAtLeast(1L)).toFloat().coerceAtMost(2048f) / 2048f
            val nextSamples = (current.sparklineSamples.drop(1) + pulse)
            current.copy(
                bytesOut = current.bytesOut + outDelta,
                bytesIn = current.bytesIn + inDelta,
                queriesAllowed = if (!blocked) current.queriesAllowed + 1 else current.queriesAllowed,
                queriesBlocked = if (blocked) current.queriesBlocked + 1 else current.queriesBlocked,
                sparklineSamples = nextSamples,
            )
        }
    }

    fun resetStats() {
        _telemetry.update {
            it.copy(
                bytesOut = 0L,
                bytesIn = 0L,
                queriesAllowed = 0,
                queriesBlocked = 0,
                sparklineSamples = List(20) { 0f },
            )
        }
    }
}
