package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface

object WifiNetworkUtils {

    /**
     * Finds the device's local LAN/Wi-Fi/Hotspot IPv4 address.
     * Prioritizes Wi-Fi and Hotspot interfaces (wlan, ap, swlan) over generic interfaces.
     */
    fun getLocalWifiIpAddress(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            var fallbackSiteLocal: String? = null
            var fallbackAny: String? = null

            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                val isPreferredWifi = name.startsWith("wlan") ||
                    name.startsWith("ap") ||
                    name.startsWith("swlan") ||
                    name.startsWith("eth") ||
                    name.startsWith("p2p")

                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val hostAddr = addr.hostAddress ?: continue
                        if (isPreferredWifi) {
                            return hostAddr
                        }
                        if (addr.isSiteLocalAddress && fallbackSiteLocal == null) {
                            fallbackSiteLocal = hostAddr
                        } else if (fallbackAny == null) {
                            fallbackAny = hostAddr
                        }
                    }
                }
            }
            fallbackSiteLocal ?: fallbackAny
        } catch (_: Exception) {
            null
        }
    }

    fun isLocalNetworkAvailable(context: Context): Boolean {
        val hasLocalIp = getLocalWifiIpAddress() != null
        if (hasLocalIp) return true
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Exception) {
            false
        }
    }
}
