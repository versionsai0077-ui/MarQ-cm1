package com.marqtechnologies.cm41m

import java.util.UUID

/**
 * The CM41M wire protocol, identical to the original remote app.
 *
 * Wi-Fi : GET http://192.168.4.1/press?id=<0..13>   (finger down)
 *         GET http://192.168.4.1/release            (finger up)
 * BT    : SPP text line "<1..14>\n" on press, "0\n" on release.
 *         (Bluetooth id = Wi-Fi id + 1, as in the original app)
 */
object Protocol {
    const val WIFI_BASE = "http://192.168.4.1"
    const val WIFI_RELEASE_URL = "$WIFI_BASE/release"
    fun wifiPressUrl(id: Int) = "$WIFI_BASE/press?id=$id"

    const val BT_DEVICE_NAME = "CM41M_BT"
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    fun btPressPayload(id: Int) = (id + 1).toString()
    const val BT_RELEASE_PAYLOAD = "0"
}
