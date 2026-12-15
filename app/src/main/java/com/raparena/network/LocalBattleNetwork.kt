package com.raparena.network

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Base64

data class NetworkMessage(
    val type: String,
    val text: String = "",
    val round: Int = 0,
    val seconds: Int = 0,
    val audioBase64: String? = null,
    val name: String = ""
)

class LocalBattleNetwork {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val gson = Gson()
    private var server: ServerSocket? = null
    private var socket: Socket? = null
    private var discovery: DatagramSocket? = null
    private var running = false
    val events = MutableSharedFlow<NetworkMessage>(extraBufferCapacity = 32)

    fun hostRoom(name: String): String? = try {
        running = true
        server = ServerSocket(7777)
        val ip = localIp()
        scope.launch { serveDiscovery(name) }
        scope.launch {
            val client = server?.accept() ?: return@launch
            attachClient(client)
            send(NetworkMessage("hello", name = name))
        }
        ip
    } catch (_: Throwable) { null }

    fun discover(onFound: (String, String) -> Unit) {
        scope.launch {
            running = true
            val socket = DatagramSocket(7778)
            socket.broadcast = true
            discovery = socket
            val data = "DISCOVER_RAP_ARENA".toByteArray()
            socket.send(DatagramPacket(data, data.size, InetAddress.getByName("255.255.255.255"), 7779))
            val buffer = ByteArray(512)
            repeat(20) {
                socket.soTimeout = 250
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val answer = String(packet.data, 0, packet.length)
                    if (answer.startsWith("RAP_ARENA|")) {
                        val parts = answer.split("|", limit = 3)
                        onFound(parts[1], packet.address.hostAddress ?: "")
                    }
                } catch (_: Throwable) {}
            }
        }
    }

    private fun serveDiscovery(name: String) {
        DatagramSocket(7779).use { udp ->
            val buffer = ByteArray(128)
            udp.soTimeout = 0
            while (running) try {
                val packet = DatagramPacket(buffer, buffer.size)
                udp.receive(packet)
                val text = String(packet.data, 0, packet.length)
                if (text == "DISCOVER_RAP_ARENA") {
                    val answer = "RAP_ARENA|$name|7777".toByteArray()
                    udp.send(DatagramPacket(answer, answer.size, packet.address, packet.port))
                }
            } catch (_: Throwable) {}
        }
    }

    fun connect(ip: String, name: String): Boolean = try {
        socket = Socket(ip, 7777)
        attachClient(socket!!)
        send(NetworkMessage("hello", name = name))
        true
    } catch (_: Throwable) { false }

    fun send(message: NetworkMessage) {
        scope.launch {
            try {
                socket?.getOutputStream()?.let {
                    val encoded = gson.toJson(message) + "\n"
                    it.write(encoded.toByteArray())
                    it.flush()
                }
            } catch (_: Throwable) { events.tryEmit(NetworkMessage("disconnected")) }
        }
    }

    fun sendAudio(round: Int, fileBytes: ByteArray) =
        send(NetworkMessage("audio", round = round, audioBase64 = Base64.getEncoder().encodeToString(fileBytes)))

    private fun attachClient(client: Socket) {
        socket = client
        scope.launch {
            try {
                BufferedReader(InputStreamReader(client.getInputStream())).useLines { lines ->
                    lines.forEach { line ->
                        if (line.isNotBlank()) {
                            val message = gson.fromJson(line, NetworkMessage::class.java)
                            events.tryEmit(message)
                        }
                    }
                }
            } catch (_: Throwable) {
                events.tryEmit(NetworkMessage("disconnected"))
            }
        }
    }

    fun close() {
        running = false
        try { socket?.close() } catch (_: Throwable) {}
        try { server?.close() } catch (_: Throwable) {}
        try { discovery?.close() } catch (_: Throwable) {}
    }

    fun localIp(): String {
        val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val addresses = interfaces.nextElement().inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement()
                if (!address.isLoopbackAddress && address is InetAddress && address.hostAddress?.contains(':') == false) {
                    return address.hostAddress
                }
            }
        }
        return "127.0.0.1"
    }
}
