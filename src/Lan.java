package io.github.arjuntam.babymonitor;

// Restrict the cleartext client and optional HA caller to private IPv4 addresses.
final class Lan {
  static boolean privateIp(String value) {
    String[] parts = value.split("\\.", -1);
    if (parts.length != 4) return false;
    for (String part : parts)
      if (!part.matches("0|[1-9][0-9]{0,2}") || Integer.parseInt(part) > 255) return false;
    int first = Integer.parseInt(parts[0]), second = Integer.parseInt(parts[1]);
    return first == 10
        || (first == 172 && second >= 16 && second <= 31)
        || (first == 192 && second == 168);
  }

  static String endpoint(String value) {
    String[] parts = value.split(":", -1);
    if (parts.length > 2 || !privateIp(parts[0])) return "";
    if (parts.length == 1) return value + ":1984";
    if (!parts[1].matches("[1-9][0-9]{0,4}") || Integer.parseInt(parts[1]) > 65535) return "";
    return value;
  }
}
