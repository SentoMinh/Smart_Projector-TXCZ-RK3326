package com.sentominh.qrremote;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Minimal ADB client that talks to the projector's own adbd on 127.0.0.1:5555.
 * This firmware is userdebug with ro.adb.secure=0, so no authentication is needed.
 * Commands run as the shell user (uid 2000) - used for text input, media keys and fallbacks.
 */
public final class LocalAdb {
    private static final int A_CNXN = 0x4e584e43;
    private static final int A_AUTH = 0x48545541;
    private static final int A_OPEN = 0x4e45504f;
    private static final int A_OKAY = 0x4f4b4159;
    private static final int A_CLSE = 0x45534c43;
    private static final int A_WRTE = 0x45545257;

    private LocalAdb() {
    }

    private static void sendPacket(OutputStream os, int cmd, int a0, int a1, byte[] data) throws Exception {
        int checksum = 0;
        for (byte b : data) checksum += (b & 0xff);
        ByteBuffer hdr = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        hdr.putInt(cmd);
        hdr.putInt(a0);
        hdr.putInt(a1);
        hdr.putInt(data.length);
        hdr.putInt(checksum);
        hdr.putInt(cmd ^ 0xFFFFFFFF);
        os.write(hdr.array());
        if (data.length > 0) os.write(data);
        os.flush();
    }

    private static void readFully(InputStream is, byte[] buf) throws Exception {
        int off = 0;
        while (off < buf.length) {
            int n = is.read(buf, off, buf.length - off);
            if (n <= 0) throw new Exception("eof");
            off += n;
        }
    }

    private static Object[] readPacket(InputStream is) throws Exception {
        byte[] h = new byte[24];
        readFully(is, h);
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        int cmd = b.getInt();
        int a0 = b.getInt();
        int a1 = b.getInt();
        int len = b.getInt();
        /* int checksum = */ b.getInt();
        /* int magic = */ b.getInt();
        byte[] data = new byte[Math.max(0, Math.min(len, 1024 * 1024))];
        if (data.length > 0) readFully(is, data);
        return new Object[]{cmd, a0, a1, data};
    }

    /** Run a shell command on the device's own adbd. Returns output or null on failure. */
    public static String exec(String command) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress("127.0.0.1", 5555), 2500);
            s.setSoTimeout(12000);
            OutputStream os = s.getOutputStream();
            InputStream is = s.getInputStream();
            sendPacket(os, A_CNXN, 0x01000001, 4096, "host::\0".getBytes("UTF-8"));
            while (true) {
                Object[] p = readPacket(is);
                int cmd = (Integer) p[0];
                if (cmd == A_CNXN) break;
                if (cmd == A_AUTH) return null;
            }
            byte[] payload = ("shell:" + command + "\0").getBytes("UTF-8");
            sendPacket(os, A_OPEN, 1, 0, payload);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            while (true) {
                Object[] p = readPacket(is);
                int cmd = (Integer) p[0];
                int a0 = (Integer) p[1];
                if (cmd == A_WRTE) {
                    byte[] d = (byte[]) p[3];
                    out.write(d);
                    sendPacket(os, A_OKAY, 1, a0, new byte[0]);
                } else if (cmd == A_CLSE) {
                    break;
                }
            }
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (s != null) {
                try {
                    s.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
