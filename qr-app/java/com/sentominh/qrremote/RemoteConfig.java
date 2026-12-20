package com.sentominh.qrremote;

/** URL encoded in the QR image. Change and rebuild if your PC's LAN IP or port changes. */
public final class RemoteConfig {
    public static final String REMOTE_URL = "http://192.168.1.50:8090/";

    private RemoteConfig() {
    }
}
