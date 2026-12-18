package io.github.arjuntam.babymonitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.Image;
import android.os.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import java.nio.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Watch extends Service implements Feed.Listener {
  static Watch instance;
  static final String PREVIEW = "preview";
  static final String CRY = "宝宝可能在哭", MOVE = "床内持续活动", OFF = "预览中断", NORMAL = "宝宝睡眠";
  Handler ui = new Handler(Looper.getMainLooper());
  volatile Feed feed;
  WindowManager wm;
  PowerManager power;
  Gate gate;
  String host, ha;
  volatile Panel popup;
  volatile boolean alive = true;
  volatile String reason = "", alert = "", details = "";
  volatile long first, shown, lastMotion, lastCry;
  long messageUntil;
  long since, again, lastAlert, sample, draw, cryUntil;
  boolean offline;
  int[] pixels = new int[460 * 260];
  Motion detector = new Motion();
  final AtomicBoolean busy = new AtomicBoolean();
  final Runnable expiry =
      () -> {
        Panel p = popup;
        if (p != null)
          p.animate()
              .alpha(0)
              .translationY(-14)
              .setDuration(280)
              .withEndAction(
                  () -> {
                    if (popup == p) dismiss();
                  })
              .start();
      };

  public IBinder onBind(Intent i) {
    return null;
  }

  public void onCreate() {
    super.onCreate();
    instance = this;
    wm = getSystemService(WindowManager.class);
    power = getSystemService(PowerManager.class);
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(
        new NotificationChannel("nursery", "宝宝守护", NotificationManager.IMPORTANCE_LOW));
    startForeground(
        21,
        new Notification.Builder(this, "nursery")
            .setContentTitle("宝宝守护")
            .setContentText("接收小窗提醒")
            .setSmallIcon(R.drawable.moon)
            .build());
    if (!Setup.configured(this)) {
      stopSelf();
      return;
    }
    host = Setup.host(this);
    ha = getSharedPreferences("prefs", 0).getString("ha", "");
    gate = new Gate(this);
    gate.start();
    ui.post(this::tick);
  }

  public int onStartCommand(Intent i, int flags, int id) {
    if (i != null && PREVIEW.equals(i.getAction()) && host != null) show(NORMAL);
    return START_STICKY;
  }

  public void onDestroy() {
    alive = false;
    instance = null;
    if (gate != null) gate.closeGate();
    dismiss();
    if (feed != null) feed.cancel();
    ui.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  void dismiss() {
    ui.removeCallbacks(expiry);
    Panel p = popup;
    popup = null;
    if (p != null) {
      p.animate().cancel();
      try {
        wm.removeViewImmediate(p);
      } catch (Exception ignored) {
      }
    }
  }

  void show(String title) {
    if (title.equals(NORMAL) && MainActivity.active != null) {
      MainActivity.active.toPreview();
      return;
    }
    present(title, title.equals(NORMAL));
  }

  boolean present(String title, boolean manual) {
    if (!alive || !power.isInteractive()) return false;
    long n = Feed.now();
    if (title.equals(CRY)) {
      lastCry = n;
      cryUntil = n + PreviewTimer.DURATION;
    }
    if (title.equals(MOVE) && n < cryUntil) return false;
    if (title.equals(MOVE)) lastMotion = n;
    if (!manual && MainActivity.active != null) {
      MainActivity.active.notice(title.equals(OFF) ? "小窗预览流已中断，正在重连" : title);
      return false;
    }
    if (!Settings.canDrawOverlays(this)) {
      Log.e("Nursery", "Missing overlay");
      return false;
    }
    if (n < cryUntil) title = CRY;
    boolean fresh = popup == null;
    Panel p = fresh ? new Panel(this, true) : popup;
    if (fresh) {
      WindowManager.LayoutParams lp =
          new WindowManager.LayoutParams(
              468,
              314,
              WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
              WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                  | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                  | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
              PixelFormat.TRANSLUCENT);
      lp.gravity = Gravity.RIGHT | Gravity.TOP;
      lp.x = 35;
      lp.y = 32;
      lp.setTitle("BabyPreview");
      p.setAlpha(0);
      p.setTranslationY(-20);
      p.preview = Bitmap.createBitmap(460, 260, Bitmap.Config.ARGB_8888);
      try {
        wm.addView(p, lp);
      } catch (Exception e) {
        Log.e("Nursery", "Overlay unavailable", e);
        return false;
      }
      popup = p;
      shown = n;
      first = 0;
    }
    p.animate().cancel();
    p.animate().alpha(1).translationY(0).setDuration(320).start();
    reason = p.reason = title;
    messageUntil = title.equals(CRY) ? cryUntil : n + PreviewTimer.DURATION;
    p.pinned =
        PreviewTimer.pin(
            manual, getSharedPreferences("prefs", 0).getBoolean("pinned", false), p.pinned);
    p.expires = p.pinned ? 0 : n + PreviewTimer.DURATION;
    if (offline) p.status = "画面中断 · 正在重连";
    p.invalidate();
    ui.removeCallbacks(expiry);
    if (!p.pinned) ui.postDelayed(expiry, PreviewTimer.DURATION);
    Log.i("Nursery", "Preview " + title);
    return true;
  }

  void tick() {
    if (!alive) return;
    long now = Feed.now();
    if (!power.isInteractive()) {
      if (feed != null) {
        feed.cancel();
        feed = null;
      }
      dismiss();
      since = 0;
      offline = false;
      cryUntil = 0;
    } else {
      if (popup != null && popup.pinned && now >= messageUntil && !NORMAL.equals(popup.reason)) {
        popup.reason = reason = NORMAL;
        popup.invalidate();
      }
      if (since == 0) since = now;
      if (feed == null && now >= again) {
        detector = new Motion();
        feed = new Feed(host, Setup.stream(this, true, false), null, false, this);
        feed.start();
      }
      Feed f = feed;
      if (f != null && f.last > 0) since = Math.max(since, f.last);
      if (f != null && now - Math.max(f.born, f.last) > 10500) {
        f.cancel();
        feed = null;
        again = now + 1000;
      }
      if (now - since > 4500 && popup != null) {
        popup.status = "画面中断 · 正在重连";
        popup.invalidate();
      }
      if (now - since > 9500 && (!offline || now - lastAlert >= 120000)) {
        offline = true;
        lastAlert = now;
        alert = "offline";
        show(OFF);
      }
      if (offline && now - since < 1500) {
        offline = false;
        alert = "";
        if (popup != null && popup.reason.equals(OFF)) {
          popup.reason = reason = "预览已恢复";
          messageUntil = now + 4500;
          popup.invalidate();
        }
      }
    }
    MainActivity a = MainActivity.active;
    Feed full = a == null ? null : a.feed;
    details =
        full == null
            ? ""
            : a.panel.quality
                + " frames="
                + full.frames
                + " muted="
                + full.mute
                + " pcm="
                + full.pcm
                + " age="
                + (now - full.last);
    ui.postDelayed(this::tick, 500);
  }

  public void ended(Feed f) {
    ui.post(
        () -> {
          if (feed == f) {
            if (f.last > 0) since = Math.max(since, f.last);
            feed = null;
            again = Feed.now() + 1800;
          }
        });
  }

  public void format(int w, int h) {
    Log.i("Nursery", "Preview format " + w + "x" + h);
  }

  static int clamp(int x) {
    return x < 0 ? 0 : Math.min(255, x);
  }

  public void image(Image im, long now) {
    if (Thread.currentThread() != feed) return;
    Panel p = popup;
    boolean analyze = now - sample >= 230, render = p != null && now - draw >= 61 && !busy.get();
    if (!analyze && !render) return;
    Image.Plane[] planes = im.getPlanes();
    ByteBuffer y = planes[0].getBuffer();
    int stride = planes[0].getRowStride(), step = planes[0].getPixelStride();
    int w = im.getWidth(), h = im.getHeight();
    if (analyze) {
      sample = now;
      int[] grid = new int[3600];
      for (int j = 0; j < 45; j++)
        for (int i = 0; i < 80; i++)
          grid[j * 80 + i] = y.get((j * h / 45) * stride + (i * w / 80) * step) & 255;
      if (detector.sample(grid, now) && getSharedPreferences("prefs", 0).getBoolean("motion", true))
        ui.post(() -> show(MOVE));
    }
    if (!render) return;
    draw = now;
    ByteBuffer u = planes[1].getBuffer(), v = planes[2].getBuffer();
    int uv = planes[1].getRowStride(), us = planes[1].getPixelStride();
    for (int j = 0, k = 0; j < 260; j++) {
      int row = j * h / 260;
      for (int i = 0; i < 460; i++) {
        int x = i * w / 460, idx = (row / 2) * uv + (x / 2) * us;
        int a = ((y.get(row * stride + x * step) & 255) - 16) * 298 + 128,
            b = (u.get(idx) & 255) - 128,
            c = (v.get(idx) & 255) - 128;
        pixels[k++] =
            0xff000000
                | (clamp((a + 409 * c) >> 8) << 16)
                | (clamp((a - 100 * b - 208 * c) >> 8) << 8)
                | clamp((a + 516 * b) >> 8);
      }
    }
    busy.set(true);
    ui.post(
        () -> {
          try {
            if (p != popup || Feed.now() - now > 1000) return;
            p.preview.setPixels(pixels, 0, 460, 0, 0, 460, 260);
            p.status = "";
            p.invalidate();
            if (first == 0) {
              first = Math.max(1, Feed.now() - shown);
              Log.i("Nursery", "Preview first " + first);
            }
          } finally {
            busy.set(false);
          }
        });
  }
}
