package io.github.arjuntam.babymonitor;

public final class PreviewTest {
  static void check(boolean condition) {
    if (!condition) throw new AssertionError();
  }

  public static void main(String[] args) {
    check(PreviewTimer.DURATION == 30000);
    for (boolean pinned : new boolean[] {true, false})
      for (boolean preference : new boolean[] {true, false}) {
        check(PreviewTimer.pin(true, preference, pinned) == preference);
        check(PreviewTimer.pin(false, preference, pinned) == pinned);
      }
    Gesture g = new Gesture();
    g.down(0);
    check(g.up(60) == Gesture.Action.NONE);
    g.down(410);
    check(g.up(460) == Gesture.Action.FULL);
    g.down(500);
    check(g.up(540) == Gesture.Action.NONE);
    g.down(891);
    check(g.up(910) == Gesture.Action.NONE);
    g.down(1000);
    check(g.hold(1649) == Gesture.Action.NONE);
    check(g.hold(1650) == Gesture.Action.MINI);
    check(g.hold(1900) == Gesture.Action.NONE);
    check(g.up(1901) == Gesture.Action.NONE);
    g.down(2000);
    check(g.up(2690) == Gesture.Action.MINI);
    g.down(2800);
    g.reset();
    check(g.hold(3600) == Gesture.Action.NONE);
    check(g.up(3800) == Gesture.Action.NONE);
    System.out.println("Preview and remote tests passed");
  }
}
