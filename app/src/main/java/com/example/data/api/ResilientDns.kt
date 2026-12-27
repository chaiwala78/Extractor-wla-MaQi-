package com.example.data.api

import android.util.Log
import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Resilient DNS resolver for OkHttp.
 * Automatically falls back to known Anycast edge IP addresses for Cloudflare, TMDB,
 * GitHub, and AniList if local ISP DNS blocking (common in India and other regions)
 * or temporary network DNS resolution fails.
 */
object ResilientDns : Dns {
    private const val TAG = "ResilientDns"

    // Cloudflare Edge Anycast IPs (serve *.workers.dev with TLS SNI routing)
    private val CLOUDFLARE_EDGE_IPS = listOf(
        "104.21.70.77",
        "172.67.221.163",
        "104.21.70.78",
        "172.67.221.164"
    )

    // TMDB AWS CloudFront Edge IPs
    private val TMDB_EDGE_IPS = listOf(
        "18.161.156.25",
        "18.161.156.92",
        "18.161.156.100",
        "18.161.156.50"
    )

    // GitHub Fastly CDN Edge IPs
    private val GITHUB_EDGE_IPS = listOf(
        "185.199.108.133",
        "185.199.109.133",
        "185.199.110.133",
        "185.199.111.133"
    )

    // AniList Cloudflare IPs
    private val ANILIST_EDGE_IPS = listOf(
        "104.26.12.193",
        "104.26.13.193",
        "172.67.74.88"
    )

    override fun lookup(hostname: String): List<InetAddress> {
        val lowerHost = hostname.lowercase()

        // Step 1: Attempt standard System DNS lookup
        try {
            val systemAddresses = Dns.SYSTEM.lookup(hostname)
            // Verify addresses are not sinkholed (e.g. 0.0.0.0 or 127.0.0.1 by ISP DNS)
            val validAddresses = systemAddresses.filter { addr ->
                !addr.isAnyLocalAddress && !addr.isLoopbackAddress && addr.hostAddress != "0.0.0.0"
            }
            if (validAddresses.isNotEmpty()) {
                return validAddresses
            }
        } catch (e: UnknownHostException) {
            Log.w(TAG, "System DNS lookup failed for $hostname (${e.message}). Applying resilient fallback.")
        } catch (e: Exception) {
            Log.w(TAG, "DNS resolution warning for $hostname: ${e.message}")
        }

        // Step 2: Resilient Anycast Fallbacks for known critical endpoints
        try {
            when {
                com.example.data.security.AppSecurityUtil.isWorkerHost(lowerHost) -> {
                    Log.d(TAG, "Routing $hostname via Cloudflare Edge Anycast")
                    return CLOUDFLARE_EDGE_IPS.map { InetAddress.getByName(it) }
                }
                lowerHost.contains("themoviedb.org") -> {
                    Log.d(TAG, "Routing $hostname via TMDB CloudFront Anycast")
                    return TMDB_EDGE_IPS.map { InetAddress.getByName(it) }
                }
                lowerHost.contains("githubusercontent.com") -> {
                    Log.d(TAG, "Routing $hostname via GitHub Fastly Anycast")
                    return GITHUB_EDGE_IPS.map { InetAddress.getByName(it) }
                }
                lowerHost.contains("anilist.co") -> {
                    Log.d(TAG, "Routing $hostname via AniList Cloudflare Anycast")
                    return ANILIST_EDGE_IPS.map { InetAddress.getByName(it) }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in resilient fallback DNS for $hostname", e)
        }

        // If not matched, re-throw system lookup to let OkHttp handle or report the original failure
        return Dns.SYSTEM.lookup(hostname)
    }
}
