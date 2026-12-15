package io.github.arjuntam.babymonitor;

public class MotionTest {
  static int[] frame(int n, int kind) {
    int[] pixels = new int[3600];
    for (int y = 0; y < 45; y++)
      for (int x = 0; x < 80; x++) {
        int luma = 90 + (x * y + n) % 5;
        if (kind == 1 && x < 30 && y < 4) luma += 100 * (n % 2);
        if (kind == 2) luma += 60 * (n % 2);
        if ((kind == 3 || kind == 4)
            && y >= 20
            && y < 30
            && x >= 20 + n % 12 * 3
            && x < 30 + n % 12 * 3) luma += 75;
        pixels[y * 80 + x] = luma;
      }
    return pixels;
  }

  public static void main(String[] args) {
    for (int type = 0; type <= 4; type++) {
      Motion m = new Motion();
      int events = 0;
      for (int i = 0; i < 240; i++)
        if (m.sample(frame(i, type == 3 && i > 7 ? 0 : type), 10000 + i * 250L)) events++;
      System.out.println("case " + type + " -> " + events);
      if (events != (type == 4 ? 1 : 0)) throw new AssertionError();
    }
    Motion gap = new Motion();
    for (int i = 0; i < 26; i++)
      if (gap.sample(frame(i, 4), 10000 + 250 * i + (i > 12 ? 2000 : 0)))
        throw new AssertionError("gap");
  }
}
