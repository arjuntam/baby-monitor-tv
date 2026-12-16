package io.github.arjuntam.babymonitor;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;

public final class Setup extends Activity {
  static String host(Context context) {
    return Lan.endpoint(context.getSharedPreferences("prefs", 0).getString("server", ""));
  }

  static String stream(Context c, boolean preview, boolean ultra) {
    SharedPreferences prefs = c.getSharedPreferences("prefs", 0);
    return Lan.stream(
        prefs.getString("lowName", ""), prefs.getString("highName", ""), preview, ultra);
  }

  static boolean configured(Context context) {
    return !host(context).isEmpty();
  }

  private LinearLayout fields;

  private int dp(int v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }

  private void label(String text, int size, int color) {
    TextView v = new TextView(this);
    v.setText(text);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setPadding(0, dp(10), 0, dp(3));
    fields.addView(v);
  }

  private EditText input(String name, String hint) {
    EditText field = new EditText(this);
    field.setSingleLine();
    field.setHint(hint);
    field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
    field.setText(getSharedPreferences("prefs", 0).getString(name, ""));
    field.setTextSize(19);
    fields.addView(field);
    return field;
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(Panel.INK);
    fields = new LinearLayout(this);
    fields.setOrientation(LinearLayout.VERTICAL);
    int margin = getResources().getDisplayMetrics().widthPixels / 6;
    fields.setPadding(margin, dp(25), margin, dp(25));
    scroll.addView(fields);
    label("宝宝守护   /   连接设置", 26, Panel.MINT);
    label("go2rtc 内网 IPv4 · 可选端口，默认 1984", 17, Panel.WHITE);
    EditText server = input("server", "仅填 IP 或 IP:端口");
    label("H.264 流名 · 848 × 480，预览和全屏共用", 17, Panel.WHITE);
    EditText low = input("lowName", "如 nursery · 使用旧版预设时两项流名都留空");
    label("4K 流名 · 选填，同一摄像头的 HEVC 主流", 17, Panel.WHITE);
    EditText high = input("highName", "只填 H.264 时使用流畅模式");
    label("Home Assistant 来源 IPv4 · 选填", 17, Panel.WHITE);
    EditText caller = input("ha", "留空仅允许电视本机触发");
    label("仅在可信内网使用。填写 HA 地址将开放 7979 端口，按来源 IP 过滤。", 14, Panel.PEACH);
    Button save = new Button(this);
    save.setText("保存并查看");
    fields.addView(save);
    save.setOnClickListener(
        v -> {
          String s = server.getText().toString().trim(), ha = caller.getText().toString().trim();
          if (Lan.endpoint(s).isEmpty()) {
            server.setError("请输入内网 IPv4，可加端口");
            server.requestFocus();
            return;
          }
          String lo = low.getText().toString().trim(), hi = high.getText().toString().trim();
          if (!Lan.validStream(lo) || (lo.isEmpty() && !hi.isEmpty())) {
            low.setError("请填写 H.264 流名，使用英文、数字、横线、下划线或点，最多 64 位");
            low.requestFocus();
            return;
          }
          if (!Lan.validStream(hi)) {
            high.setError("请填写有效流名或留空");
            high.requestFocus();
            return;
          }
          if (!ha.isEmpty() && !Lan.privateIp(ha)) {
            caller.setError("填写内网 IPv4 或留空");
            caller.requestFocus();
            return;
          }
          getSharedPreferences("prefs", 0)
              .edit()
              .putString("server", s)
              .putString("ha", ha)
              .putString("lowName", lo)
              .putString("highName", hi)
              .apply();
          stopService(new Intent(this, Watch.class));
          startActivity(new Intent(this, MainActivity.class));
          finish();
        });
    setContentView(scroll);
    server.requestFocus();
  }
}
