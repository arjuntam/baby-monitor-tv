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
          if (!ha.isEmpty() && !Lan.privateIp(ha)) {
            caller.setError("填写内网 IPv4 或留空");
            caller.requestFocus();
            return;
          }
          getSharedPreferences("prefs", 0)
              .edit()
              .putString("server", s)
              .putString("ha", ha)
              .apply();
          stopService(new Intent(this, Watch.class));
          startActivity(new Intent(this, MainActivity.class));
          finish();
        });
    setContentView(scroll);
    server.requestFocus();
  }
}
