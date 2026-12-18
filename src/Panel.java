package io.github.arjuntam.babymonitor;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

final class Panel extends View {
  static final int MINT = 0xffa4e8d2, INK = 0xff102337, PEACH = 0xffffc58a, WHITE = 0xfffafcff;
  final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  final Drawable logo;
  final boolean mini;
  String reason = "宝宝睡眠", status = "正在连接", quality = "流畅", notice = "";
  boolean muted = true, crop = false, auto = true, controls = true, motion = true;
  static final int COUNT = 7;
  int selected;
  volatile boolean pinned;
  long expires;
  Bitmap preview;

  Panel(Context c, boolean small) {
    super(c);
    mini = small;
    logo = c.getDrawable(R.drawable.moon);
    setWillNotDraw(false);
  }

  void label(Canvas c, String s, float x, float y, float size, int color, boolean center) {
    paint.setColor(color);
    paint.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
    paint.setTextSize(size);
    c.drawText(s, x, y, paint);
  }

  void pill(Canvas c, float x, float y, float w, float h, float radius, int color) {
    paint.setColor(color);
    c.drawRoundRect(x, y, x + w, y + h, radius, radius, paint);
  }

  void mark(Canvas c, int x, int y, int size) {
    logo.setBounds(x, y, x + size, y + size);
    logo.draw(c);
  }

  void shade(Canvas c, float a, float b, int start, int end) {
    paint.setShader(new LinearGradient(0, a, 0, b, start, end, Shader.TileMode.CLAMP));
    c.drawRect(0, a, 1920, b, paint);
    paint.setShader(null);
  }

  void spinner(Canvas c, float x, float y, float r) {
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(3);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setColor(MINT);
    c.drawArc(
        x - r,
        y - r,
        x + r,
        y + r,
        (SystemClock.elapsedRealtime() % 1400) * 360f / 1400,
        250,
        false,
        paint);
    paint.setStyle(Paint.Style.FILL);
    postInvalidateDelayed(50);
  }

  protected void onDraw(Canvas c) {
    super.onDraw(c);
    if (mini) {
      c.scale(getWidth() / 468f, getHeight() / 314f);
      pill(c, 0, 0, 468, 314, 24, 0xff12263b);
      if (status.isEmpty() && preview != null) {
        Path clip = new Path();
        clip.addRoundRect(4, 4, 464, 264, 20, 20, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        paint.setColor(WHITE);
        c.drawBitmap(preview, null, new Rect(4, 4, 464, 264), paint);
        c.restore();
      } else {
        pill(c, 4, 4, 460, 260, 20, 0xff0c1c2c);
        spinner(c, 234, 103, 17);
        label(c, status, 234, 164, 22, WHITE, true);
      }
      mark(c, 12, 268, 40);
      label(c, reason, 59, 296, 21, reason.equals("宝宝睡眠") ? WHITE : PEACH, false);
      label(c, pinned ? "常驻 · 静音" : "静音预览", 334, 296, 18, 0xffbfd0df, false);
      if (pinned) return;
      float remaining =
          Math.max(0, Math.min(1, (expires - Feed.now()) / (float) PreviewTimer.DURATION));
      pill(c, 24, 310, 420 * remaining, 3, 1.5f, MINT);
      postInvalidateDelayed(250);
      return;
    }
    c.scale(getWidth() / 1920f, getHeight() / 1080f);
    if (!status.isEmpty()) {
      c.drawColor(0xff091724);
      mark(c, 897, 375, 126);
      spinner(c, 960, 553, 20);
      label(c, status, 960, 636, 32, WHITE, true);
    }
    if (controls || !status.isEmpty()) {
      shade(c, 0, 220, 0xb3000813, 0);
      pill(c, 1310, 42, 538, 76, 38, 0xd4142637);
      mark(c, 1320, 48, 64);
      label(c, "宝宝睡眠", 1398, 91, 29, WHITE, false);
      label(c, quality, 1547, 90, 22, MINT, false);
      label(c, muted ? "静音" : "有声", 1762, 90, 21, WHITE, false);
      shade(c, 750, 1080, 0, 0xe5040c15);
      String[] buttons = {
        muted ? "打开声音" : "关闭声音",
        "切到小窗",
        pinned ? "时长 · 常驻" : "时长 · 30 秒",
        auto ? "优先 4K" : "流畅模式",
        crop ? "完整画面" : "铺满屏幕",
        "更多设置",
        "返回节目"
      };
      for (int i = 0; i < buttons.length; i++) {
        int x = 85 + i * 252;
        boolean hit = selected == i;
        pill(c, x, hit ? 892 : 898, 237, 80, 27, hit ? MINT : 0xe5193045);
        label(c, buttons[i], x + 118, hit ? 943 : 949, 28, hit ? INK : WHITE, true);
      }
      String hint =
          selected == 1
              ? "小窗静音显示     再次打开宝宝守护回到全屏"
              : selected == 2
                  ? "按确认切换手动小窗时长     自动提醒单独弹出时显示 30 秒"
                  : selected == 5
                      ? "活动提醒     重新连接     连接设置     悬浮窗     遥控器"
                      : "左右选择       确认切换       返回退出";
      label(c, hint, 960, 1036, 21, 0xffbdd0dd, true);
    }
    if (!notice.isEmpty()) {
      pill(c, 617, 152, 686, 70, 35, 0xe912263b);
      label(c, notice, 960, 198, 27, PEACH, true);
    }
  }
}
