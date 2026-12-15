package io.github.arjuntam.babymonitor;

import android.content.*;

public final class Boot extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    if (!Setup.configured(c)) return;
    if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())
        || Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))
      c.startForegroundService(new Intent(c, Watch.class));
  }
}
