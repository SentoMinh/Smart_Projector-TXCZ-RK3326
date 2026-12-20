package com.sentominh.qrremote;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/** Helpers for the projector's LAN IP and the remote URL. */
public final class NetInfo {
    public static final int PORT = 8090;

    private NetInfo() {
    }

    public static String lanIp() {
        try {
            for (NetworkInterface nif : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nif.isUp() || nif.isLoopback()) continue;
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }

    public static String remoteUrl() {
        return "http://" + lanIp() + ":" + PORT + "/";
    }
}
