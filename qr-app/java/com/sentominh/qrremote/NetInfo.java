package com.sentominh.qrremote;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Locale;

/**
 * Helpers for the projector's current LAN IP and the remote URL.
 * Nothing is cached: every call asks the live network state, so moving the projector
 * to another Wi-Fi / router / hotspot immediately yields the new address.
 */
public final class NetInfo {
    public static final int PORT = 8090;

    private NetInfo() {
    }

    /** Best LAN IPv4 address for phones on the same network, or "" if offline. */
    public static String lanIp(Context ctx) {
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        if (ctx != null) {
            try {
                ConnectivityManager cm = (ConnectivityManager) ctx.getApplicationContext()
                        .getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    Network active = cm.getActiveNetwork();
                    for (Network n : cm.getAllNetworks()) {
                        NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                        LinkProperties lp = cm.getLinkProperties(n);
                        if (caps == null || lp == null) continue;
                        int base = 0;
                        if (n.equals(active)) base += 3;
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) base += 6;
                        else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) base += 5;
                        else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) base -= 12;
                        String iface = lp.getInterfaceName() == null ? "" : lp.getInterfaceName();
                        for (LinkAddress la : lp.getLinkAddresses()) {
                            InetAddress a = la.getAddress();
                            if (!(a instanceof Inet4Address)) continue;
                            int score = base + ipScore(a) + ifaceBonus(iface);
                            if (score > bestScore) {
                                bestScore = score;
                                best = a.getHostAddress();
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (best == null || bestScore < 0) {
            String fallback = lanIpFromInterfaces();
            if (fallback != null) return fallback;
            return best != null && bestScore >= 0 ? best : "";
        }
        return best;
    }

    public static String lanIp() {
        return lanIp(null);
    }

    /** http://<current-lan-ip>:8090/ or "" when no network is up. */
    public static String remoteUrl(Context ctx) {
        String ip = lanIp(ctx);
        return ip.isEmpty() ? "" : "http://" + ip + ":" + PORT + "/";
    }

    public static String remoteUrl() {
        return remoteUrl(null);
    }

    private static String lanIpFromInterfaces() {
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        try {
            for (NetworkInterface nif : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (nif == null || !nif.isUp() || nif.isLoopback()) continue;
                String name = nif.getName() == null ? "" : nif.getName().toLowerCase(Locale.ROOT);
                if (name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("p2p")
                        || name.startsWith("ipsec") || name.startsWith("dummy")) continue;
                for (InetAddress a : Collections.list(nif.getInetAddresses())) {
                    if (!(a instanceof Inet4Address)) continue;
                    int score = ipScore(a) + ifaceBonus(name);
                    if (score > bestScore) {
                        bestScore = score;
                        best = a.getHostAddress();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return bestScore > 0 ? best : null;
    }

    private static int ipScore(InetAddress a) {
        if (a.isLoopbackAddress()) return -100;
        if (a.isLinkLocalAddress()) return -60;
        if (a.isSiteLocalAddress()) {
            String ip = a.getHostAddress();
            return ip != null && ip.startsWith("192.168.") ? 6 : 5;
        }
        return 2;
    }

    private static int ifaceBonus(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.startsWith("wlan") || n.startsWith("wifi") || n.startsWith("swlan") || n.startsWith("ap")) return 3;
        if (n.startsWith("eth") || n.startsWith("rndis") || n.startsWith("usb")) return 2;
        if (n.startsWith("tun") || n.startsWith("ppp") || n.startsWith("ipsec")) return -15;
        if (n.startsWith("p2p") || n.startsWith("dummy")) return -10;
        return 0;
    }
}
