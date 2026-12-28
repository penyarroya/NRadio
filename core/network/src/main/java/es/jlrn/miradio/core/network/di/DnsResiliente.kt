package es.jlrn.miradio.core.network.di

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

object DnsResiliente : Dns {
    private val cache = mutableMapOf<String, List<InetAddress>>()

    override fun lookup(hostname: String): List<InetAddress> {
        return try {
            val res = Dns.SYSTEM.lookup(hostname)
            cache[hostname] = res
            res
        } catch (e: UnknownHostException) {
            cache[hostname] ?: throw e
        }
    }
}