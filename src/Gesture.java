package io.github.arjuntam.babymonitor;

final class Gesture {
  static final long HOLD = 650, DOUBLE = 350;

  enum Action {
    NONE,
    MINI,
    FULL
  }

  private long pressed = -1, previousUp = -1;
  private boolean second;

  void reset() {
    pressed = previousUp = -1;
    second = false;
  }

  void down(long now) {
    if (pressed >= 0) return;
    second = previousUp >= 0 && now >= previousUp && now - previousUp <= DOUBLE;
    previousUp = -1;
    pressed = now;
  }

  Action hold(long now) {
    if (pressed < 0 || now - pressed < HOLD) return Action.NONE;
    reset();
    return Action.MINI;
  }

  Action up(long now) {
    if (pressed < 0) return Action.NONE;
    if (now - pressed >= HOLD) return hold(now);
    pressed = -1;
    if (second) {
      reset();
      return Action.FULL;
    }
    previousUp = now;
    return Action.NONE;
  }
}
