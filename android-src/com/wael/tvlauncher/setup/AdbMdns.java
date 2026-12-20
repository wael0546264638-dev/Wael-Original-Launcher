/*
 * Finds adbd's wireless debugging ports with mDNS (NsdManager). The TV publishes two services:
 * "_adb-tls-pairing._tcp" while the pairing screen is open, and "_adb-tls-connect._tcp" once a device may connect.
 */
package com.wael.tvlauncher.setup;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.SocketException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Enumeration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class AdbMdns {

    static final String PAIRING = "_adb-tls-pairing._tcp";
    static final String CONNECT = "_adb-tls-connect._tcp";
    static final long FIND_MS = 6000;

    private AdbMdns() {
    }

    /** The port of a service published by this TV, or 0 when none was found in time. */
    static int port(Context context, String service, long findMs) {
        NsdManager nsd = (NsdManager) context.getSystemService(Context.NSD_SERVICE);
        if (nsd == null) return 0;
        final CountDownLatch found = new CountDownLatch(1);
        final int[] result = {0};
        final ArrayDeque<NsdServiceInfo> queue = new ArrayDeque<>();
        final boolean[] resolving = {false};
        final Runnable[] drain = {null};

        drain[0] = () -> {
            NsdServiceInfo info;
            synchronized (queue) {
                if (resolving[0]) return;
                info = queue.poll();
                if (info == null) return;
                resolving[0] = true;
            }
            try {
                nsd.resolveService(info, new NsdManager.ResolveListener() {
                    @Override
                    public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                        after();
                    }

                    @Override
                    public void onServiceResolved(NsdServiceInfo serviceInfo) {
                        if (serviceInfo.getPort() > 0 && ours(serviceInfo.getHost())
                                && isListening(serviceInfo.getPort())) {
                            result[0] = serviceInfo.getPort();
                            found.countDown();
                        }
                        after();
                    }

                    private void after() {
                        synchronized (queue) {
                            resolving[0] = false;
                        }
                        drain[0].run();
                    }
                });
            } catch (RuntimeException e) {
                synchronized (queue) {
                    resolving[0] = false;
                }
            }
        };

        NsdManager.DiscoveryListener listener = new NsdManager.DiscoveryListener() {
            @Override
            public void onDiscoveryStarted(String type) {
            }

            @Override
            public void onServiceFound(NsdServiceInfo info) {
                synchronized (queue) {
                    queue.add(info);
                }
                drain[0].run();
            }

            @Override
            public void onServiceLost(NsdServiceInfo info) {
            }

            @Override
            public void onDiscoveryStopped(String type) {
            }

            @Override
            public void onStartDiscoveryFailed(String type, int errorCode) {
                found.countDown();
            }

            @Override
            public void onStopDiscoveryFailed(String type, int errorCode) {
            }
        };

        try {
            nsd.discoverServices(service, NsdManager.PROTOCOL_DNS_SD, listener);
            try {
                found.await(findMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            try {
                nsd.stopServiceDiscovery(listener);
            } catch (RuntimeException ignored) {
            }
        } catch (RuntimeException e) {
            return 0;
        }
        return result[0];
    }

    /** True when the address belongs to this TV (loopback or one of its own interfaces). */
    private static boolean ours(InetAddress address) {
        if (address == null) return false;
        if (address.isLoopbackAddress()) return true;
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return false;
            for (NetworkInterface ni : Collections.list(interfaces)) {
                if (Collections.list(ni.getInetAddresses()).contains(address)) return true;
            }
        } catch (SocketException ignored) {
        }
        return false;
    }

    /** The resolved port is only useful when something listens on it (mDNS can be stale). */
    private static boolean isListening(int port) {
        try {
            ServerSocket probe = new ServerSocket();
            try {
                probe.bind(new InetSocketAddress("127.0.0.1", port), 1);
                return false;
            } finally {
                probe.close();
            }
        } catch (IOException e) {
            return true;
        }
    }
}
