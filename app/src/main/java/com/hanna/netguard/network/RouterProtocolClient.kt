package com.hanna.netguard.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

data class UpnpProbeResult(
    val upnpSupported: Boolean = false,
    val tr064Supported: Boolean = false,
    val modelName: String? = null,
    val manufacturer: String? = null,
    val wanStatus: String? = null,
    val downstreamBytes: Long? = null,
    val upstreamBytes: Long? = null
)

/**
 * Optional Advanced Router Protocol Client (UPnP SSDP + TR-064 hint).
 * Many consumer ISP routers disable UPnP/TR-064 for security; the UI explicitly
 * communicates that this feature is optional and not supported by every router.
 */
class RouterProtocolClient {

    companion object {
        private const val SSDP_ADDRESS = "239.255.255.250"
        private const val SSDP_PORT = 1900
        private const val UPNP_TARGET = "urn:schemas-upnp-org:device:InternetGatewayDevice:1"
        private const val TR064_TARGET = "urn:dslforum-org:device:InternetGatewayDevice:1"
    }

    suspend fun probeRouter(): UpnpProbeResult = withContext(Dispatchers.IO) {
        val upnpLocation = sendSsdpSearch(UPNP_TARGET)
        val tr064Location = sendSsdpSearch(TR064_TARGET)

        val targetUrl = upnpLocation ?: tr064Location
        if (targetUrl == null) {
            return@withContext UpnpProbeResult(upnpSupported = false, tr064Supported = false)
        }

        val xml = fetchXml(targetUrl)
        if (xml.isNullOrBlank()) {
            return@withContext UpnpProbeResult(
                upnpSupported = upnpLocation != null,
                tr064Supported = tr064Location != null
            )
        }

        val model = extractTag(xml, "modelName") ?: extractTag(xml, "friendlyName")
        val manufacturer = extractTag(xml, "manufacturer")
        val controlUrl = extractTag(xml, "controlURL")

        var downBytes: Long? = null
        var upBytes: Long? = null
        var wanStatus: String? = null

        if (controlUrl != null) {
            val base = URL(targetUrl)
            val fullControlUrl = if (controlUrl.startsWith("http")) controlUrl else "${base.protocol}://${base.authority}$controlUrl"
            wanStatus = callSoapAction(
                fullControlUrl,
                "urn:schemas-upnp-org:service:WANIPConnection:1",
                "GetStatusInfo"
            )?.let { extractTag(it, "NewConnectionStatus") }

            downBytes = callSoapAction(
                fullControlUrl,
                "urn:schemas-upnp-org:service:WANCommonInterfaceConfig:1",
                "GetTotalBytesReceived"
            )?.let { extractTag(it, "NewTotalBytesReceived")?.toLongOrNull() }

            upBytes = callSoapAction(
                fullControlUrl,
                "urn:schemas-upnp-org:service:WANCommonInterfaceConfig:1",
                "GetTotalBytesSent"
            )?.let { extractTag(it, "NewTotalBytesSent")?.toLongOrNull() }
        }

        UpnpProbeResult(
            upnpSupported = upnpLocation != null,
            tr064Supported = tr064Location != null,
            modelName = model,
            manufacturer = manufacturer,
            wanStatus = wanStatus,
            downstreamBytes = downBytes,
            upstreamBytes = upBytes
        )
    }

    private fun sendSsdpSearch(searchTarget: String): String? {
        return try {
            val message = buildString {
                append("M-SEARCH * HTTP/1.1\r\n")
                append("HOST: $SSDP_ADDRESS:$SSDP_PORT\r\n")
                append("MAN: \"ssdp:discover\"\r\n")
                append("MX: 2\r\n")
                append("ST: $searchTarget\r\n\r\n")
            }
            val bytes = message.toByteArray(Charsets.UTF_8)
            DatagramSocket().use { socket ->
                socket.soTimeout = 2000
                socket.send(
                    DatagramPacket(
                        bytes,
                        bytes.size,
                        InetAddress.getByName(SSDP_ADDRESS),
                        SSDP_PORT
                    )
                )
                val responseBuf = ByteArray(2048)
                val packet = DatagramPacket(responseBuf, responseBuf.size)
                socket.receive(packet)
                val response = String(packet.data, 0, packet.length, Charsets.UTF_8)
                Regex("LOCATION:\\s*(\\S+)", RegexOption.IGNORE_CASE)
                    .find(response)?.groupValues?.get(1)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchXml(urlStr: String): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2500
                requestMethod = "GET"
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    private fun callSoapAction(controlUrl: String, serviceType: String, action: String): String? {
        return try {
            val body = """
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:$action xmlns:u="$serviceType"/>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()

            val conn = (URL(controlUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2500
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
                setRequestProperty("SOAPACTION", "\"$serviceType#$action\"")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractTag(xml: String, tag: String): String? =
        Regex("<(?:[a-zA-Z0-9]+:)?$tag>(.*?)</(?:[a-zA-Z0-9]+:)?$tag>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.get(1)?.trim()
}
