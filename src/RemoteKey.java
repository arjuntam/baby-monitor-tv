package io.github.arjuntam.babymonitor;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class RemoteKey extends AccessibilityService {
  static final int[] CODES = {
    KeyEvent.KEYCODE_TV_NUMBER_ENTRY,
    KeyEvent.KEYCODE_PROG_RED,
    KeyEvent.KEYCODE_PROG_GREEN,
    KeyEvent.KEYCODE_PROG_YELLOW,
    KeyEvent.KEYCODE_PROG_BLUE,
    KeyEvent.KEYCODE_BOOKMARK
  };
  static final String[] LABELS = {"123 · 数字面板", "红色键", "绿色键", "黄色键", "蓝色键", "收藏键"};
  static RemoteKey instance;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Gesture gesture = new Gesture();
  private final Runnable hold = () -> execute(gesture.hold(SystemClock.uptimeMillis()));

  static int selection(Context context) {
    int code = context.getSharedPreferences("prefs", 0).getInt("remote", 0);
    for (int i = 0; i < CODES.length; i++) if (code == CODES[i]) return i;
    return -1;
  }

  static void select(Context context, int index) {
    context
        .getSharedPreferences("prefs", 0)
        .edit()
        .putInt("remote", index < 0 ? 0 : CODES[index])
        .apply();
    if (instance != null) {
      instance.reset();
      if (index < 0) instance.disableSelf();
    }
  }

  protected void onServiceConnected() {
    instance = this;
  }

  private void reset() {
    handler.removeCallbacks(hold);
    gesture.reset();
  }

  public void onInterrupt() {
    reset();
  }

  public void onAccessibilityEvent(AccessibilityEvent event) {}

  public boolean onUnbind(Intent intent) {
    reset();
    if (instance == this) instance = null;
    return super.onUnbind(intent);
  }

  protected boolean onKeyEvent(KeyEvent event) {
    int index = selection(this);
    if (index < 0 || event.getKeyCode() != CODES[index]) return false;
    if (event.isCanceled()) {
      reset();
      return true;
    }
    if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
      gesture.down(event.getEventTime());
      handler.removeCallbacks(hold);
      handler.postAtTime(hold, event.getEventTime() + Gesture.HOLD);
    } else if (event.getAction() == KeyEvent.ACTION_UP) {
      handler.removeCallbacks(hold);
      execute(gesture.up(event.getEventTime()));
    }
    return true;
  }

  private void execute(Gesture.Action action) {
    if (action == Gesture.Action.NONE || !getSystemService(PowerManager.class).isInteractive())
      return;
    MainActivity full = MainActivity.active;
    Watch service = Watch.instance;
    if (action == Gesture.Action.MINI && full != null) {
      full.toPreview();
      return;
    }
    if (action == Gesture.Action.FULL && full != null) return;
    if (action == Gesture.Action.MINI && service != null && service.popup != null) {
      service.dismiss();
      return;
    }
    try {
      if (action == Gesture.Action.MINI
          && Setup.configured(this)
          && Settings.canDrawOverlays(this)) {
        startForegroundService(new Intent(this, Watch.class).setAction(Watch.PREVIEW));
      } else {
        if (action == Gesture.Action.MINI)
          Toast.makeText(this, "请先设置连接并允许悬浮窗", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      }
    } catch (RuntimeException unavailable) {
      Toast.makeText(this, "请从电视桌面打开宝宝守护", Toast.LENGTH_SHORT).show();
    }
  }
}
