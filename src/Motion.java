package io.github.arjuntam.babymonitor;

// 80 x 45 luminance grid, sampled four times per second. Never retain images on disk.
final class Motion {
  private int[] previous;
  private long last, start, lastHit, cooldown;
  private int count, energy;
  private static final int W = 80;

  boolean sample(int[] grid, long now) {
    int[] old = previous;
    previous = grid;
    boolean gap = now - last > 950;
    last = now;
    if (old == null || gap || now < cooldown) {
      reset();
      return false;
    }
    int changed = 0, all = 0, delta = 0, peak = 0;
    int[] tiles = new int[48];
    for (int y = 5; y < 43; y++)
      for (int x = 2; x < 78; x++) {
        int k = y * W + x, d = grid[k] - old[k];
        delta += d;
        if (Math.abs(d) < 20) continue;
        all++;
        // Bed in lower left/centre. Exclude timestamp, top of room and right side.
        if (y >= 13 && x <= 65) {
          changed++;
          peak = Math.max(peak, ++tiles[(y / 8) * 8 + x / 10]);
        }
      }
    if (all > 1000 || Math.abs(delta) > 28880) {
      reset();
      cooldown = now + 2200;
      return false;
    }
    if (now - lastHit > 950) reset();
    if (changed < 26 || peak < 9) return false;
    if (count == 0) start = now;
    lastHit = now;
    count++;
    energy += Math.min(120, changed);
    if (now - start >= 4500 && count >= 12 && energy >= 540) {
      reset();
      cooldown = now + 120000;
      return true;
    }
    return false;
  }

  private void reset() {
    count = energy = 0;
    start = 0;
  }
}
