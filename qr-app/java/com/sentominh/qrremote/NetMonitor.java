package com.sentominh.qrremote;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Watches Wi-Fi / Ethernet / default-network changes (new router, DHCP change, hotspot,
 * Wi-Fi reconnect after boot) and calls the listener on the main thread, coalesced so a
 * single reconnect only triggers one refresh once the new IP is assigned.
 */
public final class NetMonitor {
    private static final String TAG = "ProjRemote";
    private static final long DEBOUNCE_MS = 350;

    public interface Listener {
        void onNetworkChanged();
    }

    private final Context app;
    private final Handler handler;
    private final Runnable dispatch;
    private final List<ConnectivityManager.NetworkCallback> callbacks = new ArrayList<>();
    private ConnectivityManager cm;

    public NetMonitor(Context ctx, Listener listener) {
        this.app = ctx.getApplicationContext();
        this.handler = new Handler(Looper.getMainLooper());
        this.dispatch = () -> {
            try {
                listener.onNetworkChanged();
            } catch (Throwable t) {
                Log.w(TAG, "net monitor listener failed", t);
            }
        };
    }

    public void start() {
        if (cm != null) return;
        try {
            cm = (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            if (Build.VERSION.SDK_INT >= 24) {
                cm.registerDefaultNetworkCallback(newCallback());
            } else {
                cm.registerNetworkCallback(new NetworkRequest.Builder().build(), newCallback());
            }
            cm.registerNetworkCallback(new NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), newCallback());
            cm.registerNetworkCallback(new NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET).build(), newCallback());
        } catch (Throwable t) {
            Log.w(TAG, "net monitor start failed", t);
        }
    }

    private ConnectivityManager.NetworkCallback newCallback() {
        NetCallback cb = new NetCallback(this);
        callbacks.add(cb);
        return cb;
    }

    /** Named static class (not an anonymous inner class): old d8 chokes on anonymous classes. */
    private static final class NetCallback extends ConnectivityManager.NetworkCallback {
        private final NetMonitor owner;

        NetCallback(NetMonitor owner) {
            this.owner = owner;
        }

        @Override
        public void onAvailable(Network network) {
            owner.schedule();
        }

        @Override
        public void onLost(Network network) {
            owner.schedule();
        }

        @Override
        public void onLinkPropertiesChanged(Network network, LinkProperties lp) {
            owner.schedule();
        }

        @Override
        public void onCapabilitiesChanged(Network network, NetworkCapabilities nc) {
            owner.schedule();
        }
    }

    private void schedule() {
        handler.removeCallbacks(dispatch);
        handler.postDelayed(dispatch, DEBOUNCE_MS);
    }

    public void stop() {
        if (cm != null) {
            for (ConnectivityManager.NetworkCallback cb : callbacks) {
                try {
                    cm.unregisterNetworkCallback(cb);
                } catch (Throwable ignored) {
                }
            }
        }
        callbacks.clear();
        handler.removeCallbacks(dispatch);
        cm = null;
    }
}
