package io.github.arjuntam.babymonitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import android.widget.*;

public final class MainActivity extends Activity implements SurfaceHolder.Callback {
  static MainActivity active;
  final Handler h = new Handler(Looper.getMainLooper());
  Panel panel;
  AlertDialog dialog;
  FrameLayout root;
  SurfaceView surface;
  AudioManager audio;
  AudioFocusRequest focus;
  Feed feed, pending;
  long upgradeAt;
  boolean ready, stopped, high, hasFocus;
  long hide, clear;
  int sw, sh;
  final Runnable check =
      new Runnable() {
        public void run() {
          long now = Feed.now();
          if (pending != null && now - pending.born > 26000) {
            pending.cancel();
            pending = null;
            notice("4K 暂不可用，保留流畅画面");
          }
          if (feed != null) {
            long age = now - (feed.last > 0 ? feed.last : high ? upgradeAt : feed.born);
            String state =
                feed.last == 0
                    ? (age < 4500 ? (high ? "正在连接 4K 原画" : "正在连接流畅画面") : "正在等待画面，请留意宝宝")
                    : age < 3500 ? "" : "画面已中断，正在重连";
            if (!state.equals(panel.status)) {
              panel.status = state;
              if (state.isEmpty()) {
                hide = now + 6500;
                Log.i("Nursery", "Full frames " + panel.quality);
              }
              panel.invalidate();
            }
            if (age > (feed.last > 0 ? 6500 : 12500)) {
              retry(feed);
            }
          }
          if (now > hide && panel.controls) {
            panel.controls = false;
            panel.invalidate();
          }
          if (now > clear && !panel.notice.isEmpty()) {
            panel.notice = "";
            panel.invalidate();
          }
          if (!stopped) h.postDelayed(this, 400);
        }
      };

  void notice(String msg) {
    panel.notice = msg;
    clear = Feed.now() + 7000;
    panel.invalidate();
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    if (!Setup.configured(this)) {
      openSetup();
      return;
    }
    getWindow()
        .addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
    getWindow().getDecorView().setSystemUiVisibility(5894);
    root = new FrameLayout(this);
    root.setBackgroundColor(Color.BLACK);
    surface = new SurfaceView(this);
    panel = new Panel(this, false);
    panel.auto =
        !Setup.stream(this, false, true).isEmpty()
            && getSharedPreferences("prefs", 0).getBoolean("high", true);
    panel.pinned = getSharedPreferences("prefs", 0).getBoolean("pinned", false);
    panel.motion = getSharedPreferences("prefs", 0).getBoolean("motion", true);
    root.addView(surface);
    root.addView(panel);
    setContentView(root);
    surface.getHolder().addCallback(this);
    audio = getSystemService(AudioManager.class);
    focus =
        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener(
                change -> {
                  if (change < 0 && !stopped) {
                    setMute(true);
                    notice("已暂停摄像头声音");
                  }
                })
            .build();
    hasFocus = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    hide = Feed.now() + 8500;
    active = this;
    if (Watch.instance != null) Watch.instance.dismiss();
    startForegroundService(new Intent(this, Watch.class));
    h.post(check);
  }

  void openSetup() {
    startActivity(new Intent(this, Setup.class));
    finish();
  }

  void setMute(boolean mute) {
    if (!mute) hasFocus = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    panel.muted = mute || !hasFocus;
    if (!mute && !hasFocus) notice("暂时无法播放声音");
    if (feed != null) feed.mute = panel.muted;
    panel.invalidate();
  }

  public void surfaceCreated(SurfaceHolder holder) {
    ready = true;
    play(panel.auto);
  }

  public void surfaceChanged(SurfaceHolder holder, int fmt, int w, int h) {
    Log.i("Nursery", "Surface " + w + "x" + h);
  }

  public void surfaceDestroyed(SurfaceHolder holder) {
    ready = false;
    stopFeed();
  }

  void stopFeed() {
    if (pending != null) {
      pending.cancel();
      pending = null;
    }
    if (feed != null) {
      feed.cancel();
      feed = null;
    }
  }

  void resize() {
    int w = root.getWidth(), hh = root.getHeight();
    if (w == 0 || hh == 0) return;
    double f =
        panel.crop
            ? Math.max(w / (double) sw, hh / (double) sh)
            : Math.min(w / (double) sw, hh / (double) sh);
    surface.setLayoutParams(
        new FrameLayout.LayoutParams(
            (int) Math.round(sw * f), (int) Math.round(sh * f), Gravity.CENTER));
  }

  void selectSurface(boolean u) {
    high = u;
    sw = u ? 3840 : 848;
    sh = u ? 2160 : 480;
    panel.status = u ? "正在切换 4K" : "正在连接流畅画面";
    panel.quality = u ? "4K · 连接中" : "流畅 · 连接中";
    panel.invalidate();
    surface.getHolder().setFixedSize(sw, sh);
    resize();
  }

  void play(boolean prefer) {
    stopFeed();
    if (!ready || stopped) return;
    selectSurface(false);
    feed = create(false);
    feed.start();
    if (prefer) {
      pending = create(true);
      pending.start();
    }
  }

  Feed create(boolean u) {
    Feed next =
        new Feed(
            Setup.host(this),
            Setup.stream(this, false, u),
            surface.getHolder().getSurface(),
            u,
            new Feed.Listener() {
              public void beforeDecoder(Feed source) throws Exception {
                if (!u) return;
                java.util.concurrent.CountDownLatch latch =
                    new java.util.concurrent.CountDownLatch(1);
                Feed[] old = new Feed[1];
                h.post(
                    () -> {
                      try {
                        if (stopped || pending != source || !ready) {
                          source.cancel();
                          return;
                        }
                        old[0] = feed;
                        if (feed != null) feed.cancel();
                        pending = null;
                        feed = source;
                        feed.mute = panel.muted;
                        upgradeAt = Feed.now();
                        selectSurface(true);
                      } finally {
                        latch.countDown();
                      }
                    });
                if (!latch.await(2, java.util.concurrent.TimeUnit.SECONDS))
                  throw new java.io.IOException("surface timeout");
                if (old[0] != null) old[0].join(500);
              }

              public void image(Image i, long n) {}

              public void format(int w, int hh) {
                Thread owner = Thread.currentThread();
                h.post(
                    () -> {
                      if (stopped || feed != owner) return;
                      panel.quality = w + " × " + hh;
                      panel.invalidate();
                      Log.i("Nursery", "Video format " + panel.quality);
                    });
              }

              public void ended(Feed f) {
                h.post(
                    () -> {
                      if (pending == f) {
                        pending = null;
                        notice("4K 暂不可用，保留流畅画面");
                        return;
                      }
                      retry(f);
                    });
              }
            });
    next.mute = panel.muted;
    return next;
  }

  void retry(Feed f) {
    if (feed != f || stopped) return;
    f.cancel();
    feed = null;
    panel.status = "画面中断，正在重连";
    panel.invalidate();
    if (high) notice("4K 暂不可用，正在切换流畅画面");
    h.postDelayed(
        () -> {
          if (feed == null && ready && !stopped) {
            selectSurface(false);
            feed = create(false);
            feed.start();
          }
        },
        900);
  }

  void showDialog(AlertDialog.Builder builder) {
    if (stopped || isFinishing()) return;
    if (dialog != null) dialog.dismiss();
    dialog = builder.create();
    dialog.setOnDismissListener(
        d -> {
          if (dialog == d) dialog = null;
          if (!stopped) {
            panel.controls = true;
            hide = Feed.now() + 8000;
            panel.invalidate();
          }
        });
    dialog.show();
  }

  void systemSettings(String action) {
    try {
      startActivity(new Intent(action));
    } catch (ActivityNotFoundException | SecurityException e) {
      notice("请在电视系统设置中手动授权");
    }
  }

  void overlaySettings() {
    showDialog(
        new AlertDialog.Builder(this)
            .setTitle(Settings.canDrawOverlays(this) ? "已允许悬浮窗" : "小窗需要悬浮窗权限")
            .setMessage("在系统设置中允许宝宝守护显示在其他应用上层，再打开应用选择「切到小窗」。全屏观看无需此权限。")
            .setNegativeButton("取消", null)
            .setPositiveButton(
                "去设置", (d, w) -> systemSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)));
  }

  void toPreview() {
    if (stopped || isFinishing()) return;
    if (!Settings.canDrawOverlays(this)) {
      overlaySettings();
      return;
    }
    Watch service = Watch.instance;
    if (service == null || !service.present(Watch.NORMAL, true)) {
      notice("暂时无法打开小窗，请稍后重试");
      return;
    }
    setMute(true);
    finish();
  }

  void remoteSettings() {
    String[] options = new String[RemoteKey.LABELS.length + 1];
    options[0] = "关闭内置快捷键";
    System.arraycopy(RemoteKey.LABELS, 0, options, 1, RemoteKey.LABELS.length);
    showDialog(
        new AlertDialog.Builder(this)
            .setTitle("选一个闲置键 · 可选")
            .setSingleChoiceItems(
                options,
                RemoteKey.selection(this) + 1,
                (d, w) -> {
                  if (w == 0) {
                    RemoteKey.select(this, -1);
                    d.dismiss();
                    notice("已关闭内置快捷键");
                    return;
                  }
                  int index = w - 1;
                  showDialog(
                      new AlertDialog.Builder(this)
                          .setTitle(RemoteKey.LABELS[index] + " · 单击将失效")
                          .setMessage(
                              "长按开关静音小窗，双击打开全屏。请先停用其他改键工具的同键映射。无障碍服务可接收按键，只处理选定键，不读取屏幕或保存按键。可在此关闭。")
                          .setNegativeButton("取消", null)
                          .setPositiveButton(
                              RemoteKey.instance == null ? "选择并前往无障碍设置" : "启用",
                              (dlg, which) -> {
                                RemoteKey.select(this, index);
                                if (RemoteKey.instance == null)
                                  systemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                                else notice("已选择 " + RemoteKey.LABELS[index]);
                              }));
                })
            .setNegativeButton("取消", null));
  }

  void more() {
    int index = RemoteKey.selection(this);
    String remote =
        index < 0 ? "关闭" : RemoteKey.LABELS[index] + (RemoteKey.instance == null ? " · 待授权" : "");
    showDialog(
        new AlertDialog.Builder(this)
            .setTitle("更多设置")
            .setItems(
                new String[] {
                  panel.motion ? "活动提醒 · 开" : "活动提醒 · 关",
                  "重新连接",
                  "连接设置",
                  "悬浮窗权限" + (Settings.canDrawOverlays(this) ? " · 已允许" : " · 未允许"),
                  "遥控器快捷键 · " + remote
                },
                (d, w) -> {
                  switch (w) {
                    case 0:
                      panel.motion = !panel.motion;
                      getSharedPreferences("prefs", 0)
                          .edit()
                          .putBoolean("motion", panel.motion)
                          .apply();
                      notice(panel.motion ? "床内持续活动时提醒" : "已关闭活动提醒，保留哭声提醒");
                      break;
                    case 1:
                      play(panel.auto);
                      break;
                    case 2:
                      openSetup();
                      break;
                    case 3:
                      overlaySettings();
                      break;
                    case 4:
                      remoteSettings();
                      break;
                  }
                }));
  }

  public boolean dispatchKeyEvent(KeyEvent event) {
    if (panel == null) return super.dispatchKeyEvent(event);
    int k = event.getKeyCode();
    if (k == 4) {
      if (event.getAction() == 0) finish();
      return true;
    }
    if ((k < 19 || k > 23) && k != 66) return super.dispatchKeyEvent(event);
    if (event.getAction() != 0 || event.getRepeatCount() > 0) return true;
    boolean visible = panel.controls;
    panel.controls = true;
    hide = Feed.now() + 8000;
    if (k == 21 || k == 22)
      panel.selected = (panel.selected + (k == 21 ? Panel.COUNT - 1 : 1)) % Panel.COUNT;
    if (visible && (k == 23 || k == 66))
      switch (panel.selected) {
        case 0:
          setMute(!panel.muted);
          break;
        case 1:
          toPreview();
          break;
        case 2:
          panel.pinned = !panel.pinned;
          getSharedPreferences("prefs", 0).edit().putBoolean("pinned", panel.pinned).apply();
          notice(panel.pinned ? "常驻小窗 · 重新打开应用回到全屏" : "手动小窗将在 30 秒后关闭");
          break;
        case 3:
          if (Setup.stream(this, false, true).isEmpty()) {
            notice("仅有流畅画面，请在连接设置中填写 4K 流名");
            break;
          }
          panel.auto = !panel.auto;
          getSharedPreferences("prefs", 0).edit().putBoolean("high", panel.auto).apply();
          play(panel.auto);
          break;
        case 4:
          panel.crop = !panel.crop;
          resize();
          break;
        case 5:
          more();
          break;
        case 6:
          finish();
      }
    panel.invalidate();
    return true;
  }

  protected void onStop() {
    stopped = true;
    if (dialog != null) dialog.dismiss();
    if (active == this) active = null;
    stopFeed();
    h.removeCallbacksAndMessages(null);
    if (audio != null && focus != null) audio.abandonAudioFocusRequest(focus);
    super.onStop();
    finish();
  }
}
