package io.github.arjuntam.babymonitor;

import android.media.*;
import android.os.SystemClock;
import android.util.Log;
import android.view.Surface;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.Arrays;

final class Feed extends Thread {
  interface Listener {
    default void beforeDecoder(Feed f) throws Exception {}

    void image(Image frame, long now);

    void format(int w, int h);

    void ended(Feed f);
  }

  static long now() {
    return SystemClock.elapsedRealtime();
  }

  final String host;
  final Surface screen;
  final boolean ultra;
  final Listener sink;
  final long born = now();
  volatile long last, frames, pcm;
  volatile boolean done, mute = true;
  volatile HttpURLConnection conn;
  MediaCodec video, sound;
  AudioTrack out;
  int channels;

  Feed(String host, Surface s, boolean high, Listener l) {
    super(high ? "Nursery4K" : s == null ? "NurseryMotion" : "NurseryAVC");
    this.host = host;
    screen = s;
    ultra = high;
    sink = l;
  }

  void cancel() {
    if (done) return;
    done = true;
    interrupt();
    HttpURLConnection c = conn;
    if (c != null)
      new Thread(
              () -> {
                try {
                  c.disconnect();
                } catch (Exception ignored) {
                }
              })
          .start();
  }

  public void run() {
    String src =
        ultra
            ? "xiaomi_cam_4k&video=h265"
            : screen == null ? "xiaomi_cam_h264&video=h264" : "baby_camera_view&video=h264";
    try {
      conn =
          (HttpURLConnection)
              new URL(
                      "http://"
                          + host
                          + "/api/stream.mp4?src="
                          + src
                          + (screen == null ? "" : "&audio=opus"))
                  .openConnection();
      conn.setConnectTimeout(3500);
      conn.setReadTimeout(ultra ? 24000 : 8500);
      conn.setInstanceFollowRedirects(false);
      try (DataInputStream in =
          new DataInputStream(new BufferedInputStream(conn.getInputStream(), 65536))) {
        int track = 0, size = 0;
        long stamp = 0;
        while (!done) {
          int length = in.readInt() - 8, box = in.readInt();
          if (length < 0 || length > 4194304) throw new IOException("box size");
          byte[] b = new byte[length];
          in.readFully(b);
          if (box == 0x6d6f6f76) {
            sink.beforeDecoder(this);
            if (done) return;
            init(b);
          } else if (box == 0x6d6f6f66) {
            // go2rtc writes one sample per fragment, track 1 video, track 2 Opus
            ByteBuffer a = ByteBuffer.wrap(b);
            int t = find(b, "tfhd"), d = find(b, "tfdt");
            if (t < 0 || d < 0 || a.getInt(find(b, "trun") + 8) != 1)
              throw new IOException("fragment");
            track = a.getInt(t + 8);
            size = a.getInt(t + 16);
            stamp =
                (b[d + 4] == 1 ? a.getLong(d + 8) : a.getInt(d + 8) & 0xffffffffL)
                    * 1000000L
                    / (track == 1 ? 90000 : 48000);
          } else if (box == 0x6d646174) {
            if (length != size) throw new IOException("sample size");
            if (track == 1) {
              ByteBuffer a = ByteBuffer.wrap(b);
              for (int j = 0; j < b.length; ) {
                int n = a.getInt(j);
                if (n < 1 || n > b.length - j - 4) throw new IOException("NAL");
                a.putInt(j, 1);
                j += 4 + n;
              }
              decode(video, b, stamp, true);
            } else if (track == 2 && sound != null) decode(sound, b, stamp, false);
          }
          if (now() - (last == 0 ? born : last) > (last == 0 && ultra ? 27000 : 12000))
            throw new IOException("no frames");
        }
      }
    } catch (Exception e) {
      if (!done) Log.w("Nursery", getName() + " " + e.getClass().getSimpleName());
    } finally {
      try {
        if (conn != null) conn.disconnect();
      } catch (Exception ignored) {
      }
      for (MediaCodec c : new MediaCodec[] {video, sound})
        if (c != null)
          try {
            c.release();
          } catch (Exception ignored) {
          }
      if (out != null)
        try {
          out.release();
        } catch (Exception ignored) {
        }
      if (!done) sink.ended(this);
    }
  }

  static int find(byte[] a, String type) {
    outer:
    for (int i = 0; i <= a.length - 4; i++) {
      for (int j = 0; j < 4; j++) if (a[i + j] != type.charAt(j)) continue outer;
      return i;
    }
    return -1;
  }

  static ByteBuffer sets(ByteBuffer b, int count) {
    ByteBuffer dst = ByteBuffer.allocate(b.remaining() + 128);
    for (int j = 0; j < count; j++) {
      int n = b.getShort() & 65535;
      dst.putInt(1);
      while (n-- > 0) dst.put(b.get());
    }
    dst.flip();
    return dst;
  }

  void init(byte[] data) throws Exception {
    if (video != null) throw new IOException("changed init");
    int pos = find(data, ultra ? "hvcC" : "avcC");
    if (pos < 0) throw new IOException("no config");
    String mime = ultra ? "video/hevc" : "video/avc";
    MediaFormat fmt = MediaFormat.createVideoFormat(mime, ultra ? 3840 : 848, ultra ? 2160 : 480);
    ByteBuffer b = ByteBuffer.wrap(data);
    if (ultra) {
      b.position(pos + 26);
      int arrays = b.get() & 255;
      ByteBuffer cs = ByteBuffer.allocate(data.length + 256);
      for (int i = 0; i < arrays; i++) {
        b.get();
        cs.put(sets(b, b.getShort() & 65535));
      }
      cs.flip();
      fmt.setByteBuffer("csd-0", cs);
      fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 3145728);
    } else {
      fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1048576);
      b.position(pos + 9);
      fmt.setByteBuffer("csd-0", sets(b, b.get() & 31));
      fmt.setByteBuffer("csd-1", sets(b, b.get() & 255));
    }
    if (screen == null) {
      fmt.setInteger(
          MediaFormat.KEY_COLOR_FORMAT,
          MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
      for (MediaCodecInfo info :
          new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
        if (!info.isEncoder()
            && info.isSoftwareOnly()
            && Arrays.asList(info.getSupportedTypes()).contains(mime)) {
          video = MediaCodec.createByCodecName(info.getName());
          break;
        }
      }
    }
    if (video == null) video = MediaCodec.createDecoderByType(mime);
    Log.i("Nursery", getName() + " " + video.getName());
    video.configure(fmt, screen, null, 0);
    video.start();
    int opus = find(data, "dOps");
    if (screen == null || opus < 0) return;
    channels = data[opus + 5] & 255;
    if (channels != 1 && channels != 2) return;
    MediaFormat af = MediaFormat.createAudioFormat("audio/opus", 48000, channels);
    ByteBuffer head = ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN);
    head.put("OpusHead".getBytes("US-ASCII"))
        .put((byte) 1)
        .put((byte) channels)
        .putShort((short) 0)
        .putInt(48000)
        .putShort((short) 0)
        .put((byte) 0);
    head.flip();
    af.setByteBuffer("csd-0", head);
    af.setByteBuffer("csd-1", ByteBuffer.allocate(8));
    af.setByteBuffer("csd-2", ByteBuffer.allocate(8));
    sound = MediaCodec.createDecoderByType("audio/opus");
    sound.configure(af, null, null, 0);
    sound.start();
  }

  final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();

  void decode(MediaCodec codec, byte[] b, long time, boolean isVideo) throws Exception {
    int slot = codec.dequeueInputBuffer(10000);
    for (int n = 0; slot < 0 && n < 40 && !done; n++) {
      drain(codec, isVideo);
      slot = codec.dequeueInputBuffer(15000);
    }
    if (done) return;
    if (slot < 0) throw new IOException("decoder stalled");
    ByteBuffer buf = codec.getInputBuffer(slot);
    buf.clear();
    buf.put(b);
    codec.queueInputBuffer(slot, 0, b.length, time, 0);
    drain(codec, isVideo);
  }

  void drain(MediaCodec c, boolean isVideo) throws Exception {
    while (!done) {
      int i = c.dequeueOutputBuffer(bi, 0);
      if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        MediaFormat f = c.getOutputFormat();
        if (isVideo) sink.format(f.getInteger("width"), f.getInteger("height"));
        else channels = f.getInteger("channel-count");
        continue;
      }
      if (i < 0) break;
      try {
        if (isVideo) {
          if (screen == null) {
            try (Image img = c.getOutputImage(i)) {
              if (img == null) throw new IOException("no YUV");
              sink.image(img, now());
            }
          }
          last = now();
          frames++;
        } else if (!mute && last > 0 && now() - last < 1200) {
          if (out == null) {
            int mask =
                channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
            out =
                new AudioTrack.Builder()
                    .setAudioAttributes(
                        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                    .setAudioFormat(
                        new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(48000)
                            .setChannelMask(mask)
                            .build())
                    .setBufferSizeInBytes(
                        Math.max(24576, AudioTrack.getMinBufferSize(48000, mask, 2)))
                    .build();
            out.play();
          }
          int n = out.write(c.getOutputBuffer(i), bi.size, AudioTrack.WRITE_NON_BLOCKING);
          if (n > 0) pcm += n;
        } else if (out != null) {
          out.pause();
          out.flush();
          out.release();
          out = null;
        }
      } finally {
        c.releaseOutputBuffer(i, isVideo && screen != null && !done);
      }
    }
  }
}
