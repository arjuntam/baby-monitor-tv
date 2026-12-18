package io.github.arjuntam.babymonitor;

import android.provider.Settings;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

// Only accept the existing Key Mapper and HA commands. No caller-provided URL is opened.
final class Gate extends Thread {
  final Watch app;
  volatile ServerSocket server;

  Gate(Watch a) {
    super("NurseryCommands");
    app = a;
  }

  boolean alive() {
    return app.alive && !isInterrupted();
  }

  void closeGate() {
    try {
      if (server != null) server.close();
    } catch (IOException ignored) {
    }
  }

  public void run() {
    while (app.alive) {
      try (ServerSocket ss = new ServerSocket()) {
        server = ss;
        ss.setReuseAddress(true);
        ss.bind(
            app.ha.isEmpty()
                ? new InetSocketAddress("127.0.0.1", 7979)
                : new InetSocketAddress(7979),
            6);
        while (app.alive)
          try (Socket client = ss.accept()) {
            String host = client.getInetAddress().getHostAddress();
            boolean local = client.getInetAddress().isLoopbackAddress();
            if (alive() && (local || app.ha.equals(host))) handle(client, local);
          } catch (Exception bad) {
            if (ss.isClosed()) break;
          }
      } catch (IOException ex) {
        Log.w("Nursery", "Waiting for port 7979");
      }
      try {
        Thread.sleep(3000);
      } catch (InterruptedException ignored) {
      }
    }
  }

  void handle(Socket s, boolean local) throws Exception {
    s.setSoTimeout(1500);
    InputStream in = s.getInputStream();
    StringBuilder head = new StringBuilder();
    int tail = 0;
    while (tail != 0x0d0a0d0a) {
      int b = in.read();
      if (b < 0 || head.length() > 8192) return;
      head.append((char) b);
      tail = tail << 8 | b;
    }
    String[] lines = head.toString().split("\r\n");
    int length = 0;
    for (String line : lines) {
      if (line.regionMatches(true, 0, "Content-Length:", 0, 15))
        length = Integer.parseInt(line.substring(15).trim());
      if (line.regionMatches(true, 0, "Origin:", 0, 7)) return;
    }
    if (length < 0 || length > 8192) return;
    byte[] body = new byte[length];
    new DataInputStream(in).readFully(body);
    String request = lines[0];
    JSONObject result = new JSONObject();
    if (request.startsWith("GET /state ")) {
      Feed f = app.feed;
      Panel preview = app.popup;
      result
          .put("app", "BabyMonitor2")
          .put("screenOn", app.power.isInteractive())
          .put("overlay", Settings.canDrawOverlays(app))
          .put("popup", preview != null)
          .put("pinned", preview != null && preview.pinned)
          .put("lastPopup", app.reason)
          .put("firstFrameMs", app.first)
          .put("full", app.details)
          .put("alert", app.alert)
          .put("frames", f == null ? 0 : f.frames)
          .put("ageMs", f == null || f.last == 0 ? -1 : Feed.now() - f.last);
    } else if (request.startsWith("POST /notify ")) {
      JSONObject j = new JSONObject(new String(body, StandardCharsets.UTF_8));
      if (!"baby_sleep".equals(j.optString("id"))) return;
      app.ui.post(() -> app.show(local ? Watch.NORMAL : Watch.CRY));
      result.put("ok", true);
    } else if (local && request.startsWith("POST /cancel?id=baby_sleep ")) {
      app.ui.post(app::dismiss);
      result.put("ok", true);
    } else return;
    byte[] data = result.toString().getBytes(StandardCharsets.UTF_8);
    OutputStream out = s.getOutputStream();
    out.write(
        ("HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: "
                + data.length
                + "\r\nConnection: close\r\n\r\n")
            .getBytes("US-ASCII"));
    out.write(data);
    out.flush();
  }
}
