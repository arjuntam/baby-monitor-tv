package io.github.arjuntam.babymonitor;

final class PreviewTimer {
  static final long DURATION = 30000;

  // An automatic alert by itself is temporary; it must not evict a manual preview.
  static boolean pin(boolean manual, boolean preference, boolean alreadyPinned) {
    return manual ? preference : alreadyPinned;
  }
}
