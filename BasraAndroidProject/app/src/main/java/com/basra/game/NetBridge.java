package com.basra.game;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Two-player link over hotspot/Wi-Fi: one JSON message per line. */
public class NetBridge {
    private static final int PORT = 47777;

    private final Context context;
    private final WebView webView;
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private ServerSocket server;
    private Socket socket;
    private volatile int generation;

    NetBridge(Context context, WebView webView) {
        this.context = context;
        this.webView = webView;
    }

    @JavascriptInterface
    public synchronized void host() {
        close();
        final int gen = generation;
        try {
            final ServerSocket s = new ServerSocket(PORT);
            server = s;
            new Thread(() -> {
                try {
                    Socket client = s.accept();
                    s.close();
                    run(client, gen);
                } catch (IOException e) {
                    down(gen);
                }
            }).start();
        } catch (IOException e) {
            down(gen);
        }
    }

    @JavascriptInterface
    public synchronized void join() {
        close();
        final int gen = generation;
        new Thread(() -> {
            String ip = gateway();
            for (int i = 0; ip != null && i < 10 && gen == generation; i++) {
                Socket s = new Socket();
                try {
                    s.connect(new InetSocketAddress(ip, PORT), 2000);
                    run(s, gen);
                    return;
                } catch (IOException e) {
                    closeQuietly(s);
                    try { Thread.sleep(1000); } catch (InterruptedException x) { break; }
                }
            }
            down(gen);
        }).start();
    }

    @JavascriptInterface
    public synchronized void send(String message) {
        final Socket s = socket;
        final int gen = generation;
        if (s == null) return;
        writer.execute(() -> {
            try {
                OutputStream out = s.getOutputStream();
                out.write((message + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (IOException e) {
                down(gen);
            }
        });
    }

    @JavascriptInterface
    public synchronized void close() {
        generation++;
        closeQuietly(server);
        closeQuietly(socket);
        server = null;
        socket = null;
    }

    @JavascriptInterface
    public void share(String text) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(intent, null));
    }

    private void run(Socket s, int gen) {
        synchronized (this) {
            if (gen != generation) { closeQuietly(s); return; }
            socket = s;
        }
        emit("{\"t\":\"up\"}", gen);
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) emit(line, gen);
        } catch (IOException ignored) {
        }
        down(gen);
    }

    private void down(int gen) {
        emit("{\"t\":\"down\"}", gen);
    }

    private void emit(String line, int gen) {
        webView.post(() -> {
            if (gen == generation) {
                webView.evaluateJavascript("window.onNet&&window.onNet(" + JSONObject.quote(line) + ")", null);
            }
        });
    }

    /** The hotspot owner is the Wi-Fi gateway of the joining phone. */
    private String gateway() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        for (Network network : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            LinkProperties props = cm.getLinkProperties(network);
            if (caps == null || props == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            for (RouteInfo route : props.getRoutes()) {
                if (route.isDefaultRoute() && route.getGateway() instanceof Inet4Address) {
                    return route.getGateway().getHostAddress();
                }
            }
        }
        return null;
    }

    private static void closeQuietly(AutoCloseable c) {
        if (c == null) return;
        try { c.close(); } catch (Exception ignored) { }
    }
}
