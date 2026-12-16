package io.github.arjuntam.babymonitor;

public class LanTest {
  public static void main(String[] args) {
    if (!Lan.endpoint("10.0.0.2").equals("10.0.0.2:1984")) throw new AssertionError();
    for (String valid : new String[] {"172.16.2.1:8554", "172.31.0.4:1", "192.168.1.10:65535"})
      if (!Lan.endpoint(valid).equals(valid)) throw new AssertionError(valid);
    for (String invalid :
        new String[] {
          "",
          "::1",
          "localhost",
          "127.0.0.1",
          "192.0.2.1",
          "172.32.1.1",
          "172.15.1.1",
          "192.168.1.300",
          "10.1.1.02",
          "10.0.0.1:0",
          "10.1.2.3:65536",
          "10.0.0.1:",
          "10.0.0.1/",
          "10.0.0.1@other",
          "10.0.0.1:8080:8080",
          "https://10.0.0.1"
        }) if (!Lan.endpoint(invalid).isEmpty()) throw new AssertionError(invalid);
    for (String bad :
        new String[] {
          "a&video=x",
          "rtsp://user@cam",
          "../../a",
          "name?x",
          "with space",
          "a#x",
          "a%0a",
          "a".repeat(65)
        }) {
      if (Lan.validStream(bad)) throw new AssertionError(bad);
    }
    for (boolean preview : new boolean[] {true, false}) {
      if (!Lan.stream("cam-1.a_2", "", preview, false).equals("cam-1.a_2"))
        throw new AssertionError();
      if (!Lan.stream("cam", "", preview, true).isEmpty()) throw new AssertionError("wrong camera");
      if (!Lan.stream("cam", "main", preview, true).equals("main")) throw new AssertionError();
    }
    if (!Lan.stream("", "", true, false).equals("xiaomi_cam_h264")
        || !Lan.stream("", "", false, false).equals("baby_camera_view")
        || !Lan.stream("", "", false, true).equals("xiaomi_cam_4k")) throw new AssertionError();
    System.out.println("LAN input and stream selection tests passed");
  }
}
