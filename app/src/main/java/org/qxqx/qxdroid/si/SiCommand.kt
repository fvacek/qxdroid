package org.qxqx.qxdroid.si

import org.qxqx.qxdroid.NO_TIME
import org.qxqx.qxdroid.bytesFromHex
import org.qxqx.qxdroid.shv.RpcValue
import org.qxqx.qxdroid.timeToString
import java.time.LocalDate

enum class SiCmd(val code: Int) {
    INVALID(0),
    STATION_BEEP(0x06),
    GET_CARD_5(0xB1),
    GET_CARD_6(0xE1),
    CARD_DETECTED_5(0xE5),
    CARD_DETECTED_6(0xE6),
    CARD_REMOVED(0xE7),
    CARD_DETECTED_89pt(0xE8),
    SIAC_MEASURE_BATTERY(0xEA),
    GET_CARD_89pt(0xEF),
    ;

    companion object {
        fun fromCode(code: Int): SiCmd =
            entries.firstOrNull { it.code == code } ?: INVALID
    }
}

enum class CardKind(val code: UInt) {
    CARD_5(0u),
    CARD_6(0x55u),
    CARD_8(2u),
    CARD_9(1u),
    CARD_10(15u),
    CARD_11(15u),
    PCARD(4u),
    TCARD(6u),
    SIAC(15u);

    companion object {
        fun fromCode(code: UInt): CardKind? =
            entries.firstOrNull { it.code == code }

        fun fromCardNumber(number: Long): CardKind {
            // see https://docs.sportident.com/products/cards/cards-overview
            if (number < 500000L) {
                return CARD_5
            }
            if (number < 1000000L || (number in 2003000L..<2004000L)) {
                return CARD_6
            }
            if ((number in 2000000L..<2003000L) || (number in 2004000L..<3000000L)) {
                return CARD_8
            }
            if (number in 1000000L .. 2000000L) {
                return CARD_9
            }
            if (number in 4000000L..<5000000L) {
                return PCARD
            }
            if (number in 6000000L..<7000000L) {
                return TCARD
            }
            if (number in 7000000L..<8000000L) {
                return CARD_10
            }
            if (number in 8000000L..<9000000L) {
                return SIAC
            }
            if (number in 9000000L..<10000000L) {
                return CARD_11
            }
            return CARD_5
        }
    }
}

sealed class SiRecCommand()

data class SiCardDetected(
    val command: SiCmd,
    val stationNumber: UInt,
    val cardSerie: Int,
    val cardNumber: Long,
) : SiRecCommand() {
    override fun toString(): String {
        return "Detected: $command, $cardSerie $cardNumber sn: $stationNumber"
    }
}

data class SiCardRemoved(
    val stationNumber: UInt,
    val cardSerie: Int,
    val cardNumber: Long,
) : SiRecCommand() {
    override fun toString(): String {
        return "Removed: $cardSerie $cardNumber sn: $stationNumber"
    }
}

data class SiPunch(
    var code: Int,
    var time: Int,
) {
    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "code" to RpcValue.Int(code),
                "time" to RpcValue.Int(time),
            )
        )
    }
}

data class SiacBatteryStatus(
    val voltage: Double,
    val isLow: Boolean,
    val replaceDate: LocalDate,
) {
    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "voltage" to RpcValue.Double(voltage),
                "isLow" to RpcValue.Bool(isLow),
                "replaceDate" to RpcValue.String(replaceDate.toString()),
            )
        )
    }
}
data class SiCard(
    val cardKind: CardKind,
    val cardNumber: Long,
    val checkTime: Int,
    val startTime: Int,
    val finishTime: Int,
    val punches: Array<SiPunch>,
) : SiRecCommand() {
    var baterry: SiacBatteryStatus? = null

    fun toRpcValue(): RpcValue {
        return RpcValue.Map(
            mapOf(
                "cardKind" to RpcValue.String(cardKind.toString()),
                "cardNumber" to RpcValue.Int(cardNumber),
                "checkTime" to RpcValue.Int(checkTime),
                "startTime" to RpcValue.Int(startTime),
                "finishTime" to RpcValue.Int(finishTime),
                "punches" to RpcValue.List(punches.map { punch ->
                    punch.toRpcValue()
                }),
                "battery" to (baterry?.toRpcValue() ?: RpcValue.Null()),
            )
        )
    }

    override fun toString(): String {
        var punchesStr = ""
        var no = 0
        punches.forEach { punch ->
            run {
                no += 1
                punchesStr += "\n%4d. %4d    %s".format(no, punch.code,
                    timeToString(punch.time)
                )
            }
        }
        return """---------------------------
SI CARD $cardNumber
checkTime: ${timeToString(checkTime)}
startTime: ${timeToString(startTime)}
finishTime: ${timeToString(finishTime)}
$punchesStr
---------------------------
"""
    }
}

/**
 * Card readout in the qxeventd `ReadCard` format, the `card` field of the `eventctl:pushReadCard` param.
 * Times are milliseconds since midnight, times the card does not have are omitted.
 */
fun SiCard.toQxReadCard(): RpcValue {
    fun millis(time: Int): RpcValue? = if (time == NO_TIME) null else RpcValue.Int(time * 1000L)
    val card = mutableMapOf<String, RpcValue>("cardNumber" to RpcValue.Int(cardNumber))
    millis(checkTime)?.let { card["checkTime"] = it }
    millis(startTime)?.let { card["startTime"] = it }
    millis(finishTime)?.let { card["finishTime"] = it }
    // qxeventd requires a time for each punch, punches without time are not sent
    card["punches"] = RpcValue.List(punches.mapNotNull { punch ->
        millis(punch.time)?.let { time ->
            RpcValue.Map(mapOf("code" to RpcValue.Int(punch.code.toLong()), "time" to time))
        }
    })
    return RpcValue.Map(card)
}

data class GetSiCardResp(
    val command: SiCmd,
    val stationNumber: Int,
    val blockNumber: Int,
    val data: ByteArray
) : SiRecCommand()

class SiacMeasureBatteryVoltageResp() : SiRecCommand()

private fun parseDataLayoutCardDetectedRemoved(data: ByteArray): Triple<Int, UInt, Long> {
    // Assumed layout: [stationNumber: 2 bytes BE, cardNumber: 4 bytes BE]
    if (data.size != 6) {
        throw IllegalArgumentException("Data length must be 6 bytes")
    }

    val stationNumber = (data[0].toUInt() and 0xFFu shl 8) or (data[1].toUInt() and 0xFFu)

    val cardSerie = (data[2].toUInt() and 0xFFu).toInt()
    val cardNumber = ((data[5].toUInt() and 0xFFu)) or
            ((data[4].toUInt() and 0xFFu) shl 8) or
            ((data[3].toUInt() and 0xFFu) shl 16)

    return Triple(cardSerie, stationNumber, cardNumber.toLong())
}

fun toSiRecCommand(frame: SiDataFrame): SiRecCommand {
    return when (val command = SiCmd.fromCode(frame.command)) {
        SiCmd.CARD_REMOVED -> {
            val (cardSerie, stationNumber, cardNumber) = parseDataLayoutCardDetectedRemoved(frame.data)
            SiCardRemoved( stationNumber, cardSerie, cardNumber)
        }
        SiCmd.CARD_DETECTED_5, SiCmd.CARD_DETECTED_6, SiCmd.CARD_DETECTED_89pt -> {
            val (cardSerie, stationNumber, cardNumber) = parseDataLayoutCardDetectedRemoved(frame.data)
            SiCardDetected(command, stationNumber, cardSerie, cardNumber)
        }
        SiCmd.GET_CARD_5 -> {
            // STX, 0xB1, 0x82,
            // CN1, CN0,
            // 128 byte,
            // CRC1, CRC0, ETX
            if (frame.data.size != 128 + 2) {
                throw IllegalArgumentException("Data length must be 130 bytes")
            }
            val stationNumber = getUInt16(frame.data, 0).toInt()
            val data = frame.data.sliceArray(2..129)
            assert(data.size == 128)
            GetSiCardResp(command, stationNumber, 0, data)
        }
        SiCmd.GET_CARD_6, SiCmd.GET_CARD_89pt -> {
            // STX, 0xEF, 0x83,
            // CN1, CN0,
            // BN
            // 128 byte,
            // CRC1, CRC0, ETX
            if (frame.data.size != 128 + 3) {
                throw IllegalArgumentException("Data length must be 131 bytes")
            }
            val stationNumber = getUInt16(frame.data, 0).toInt()
            val blockNumber = getUByte(frame.data, 2).toInt()
            val data = frame.data.sliceArray(3..130)
            assert(data.size == 128)
            GetSiCardResp(command, stationNumber, blockNumber, data)
        }
        SiCmd.SIAC_MEASURE_BATTERY -> {
            SiacMeasureBatteryVoltageResp()
        }
        else -> throw IllegalArgumentException("Unknown command 0x${frame.command.toString(16)}")
    }
}

sealed class SiSendCommand(val command: SiCmd) {
    abstract fun toSiFrame(): SiDataFrame

    override fun toString(): String {
        return toSiFrame().toString()
    }
}

open class SiacMeasureBatteyVoltage(
) : SiSendCommand(SiCmd.SIAC_MEASURE_BATTERY) {
    override fun toSiFrame(): SiDataFrame {
        // 02 EA 05 7E 05 05 05 05 B2 31 03 - EA - PROBABLY SIAC battery measurement request
        return SiDataFrame(command.code, bytesFromHex("7E 05 05 05 05"))
    }
}

open class GetSiCardBlock(
    cmd: SiCmd,
    val blockNumber: Byte,
) : SiSendCommand(cmd) {
    override fun toSiFrame(): SiDataFrame {
        return SiDataFrame(command.code, byteArrayOf(blockNumber))
    }
}

// STX, 0xB1, 0x00, CRC1, CRC0, ETX
class GetSiCard5Rq() : GetSiCardBlock(SiCmd.GET_CARD_5, 0)

// STX, 0xE1, 0x01, BN, CRC1, CRC0, ETX
class GetSiCard6Rq(
    blockNumber: Byte
) : GetSiCardBlock(SiCmd.GET_CARD_6, blockNumber)

// STX, 0xEF, 0x01, BN, CRC1, CRC0, ETX
class GetSiCard89ptRq(
    blockNumber: Int
) : GetSiCardBlock(SiCmd.GET_CARD_89pt, blockNumber.toByte())

class StationBeepRq() : SiSendCommand(SiCmd.STATION_BEEP) {
    override fun toSiFrame(): SiDataFrame {
        return SiDataFrame(command.code, bytesFromHex(""))
    }
}
