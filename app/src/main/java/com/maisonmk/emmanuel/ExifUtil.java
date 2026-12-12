package com.maisonmk.emmanuel;

import java.io.IOException;
import java.io.InputStream;

/**
 * Reads the "orientation" flag a phone camera writes into a JPEG (EXIF), so a photo
 * taken sideways can be turned upright before it is uploaded. Plain Java, no Android classes.
 */
public class ExifUtil {

    /** Returns the EXIF orientation 1-8, or 1 (normal) if there is none or it can't be read. */
    public static int orientation(InputStream in) {
        try {
            if (in.read() != 0xFF || in.read() != 0xD8) return 1;   // not a JPEG
            while (true) {
                int b = in.read();
                while (b != 0xFF) {
                    if (b == -1) return 1;
                    b = in.read();
                }
                int marker = in.read();
                while (marker == 0xFF) marker = in.read();           // padding bytes
                if (marker == -1 || marker == 0xDA || marker == 0xD9) return 1;   // pixels start / end
                if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) continue;   // no length field

                int hi = in.read();
                int lo = in.read();
                if (hi < 0 || lo < 0) return 1;
                int len = (hi << 8) | lo;
                if (len < 2) return 1;

                if (marker == 0xE1) {                                // APP1: may hold EXIF
                    byte[] data = new byte[len - 2];
                    int got = 0;
                    while (got < data.length) {
                        int n = in.read(data, got, data.length - got);
                        if (n < 0) return 1;
                        got += n;
                    }
                    int o = parse(data);
                    if (o > 0) return o;                             // else keep looking (XMP also uses APP1)
                } else {
                    long left = len - 2;
                    while (left > 0) {
                        long n = in.skip(left);
                        if (n <= 0) {
                            if (in.read() < 0) return 1;
                            n = 1;
                        }
                        left -= n;
                    }
                }
            }
        } catch (IOException e) {
            return 1;
        }
    }

    /** Returns the orientation found in an APP1 block, or 0 if this block has none. */
    private static int parse(byte[] d) {
        if (d.length < 14) return 0;
        if (d[0] != 'E' || d[1] != 'x' || d[2] != 'i' || d[3] != 'f' || d[4] != 0 || d[5] != 0) return 0;
        boolean little;
        if (d[6] == 'I' && d[7] == 'I') little = true;
        else if (d[6] == 'M' && d[7] == 'M') little = false;
        else return 0;

        long offset = u32(d, 10, little);
        long ifd = 6 + offset;
        if (ifd < 0 || ifd + 2 > d.length) return 0;
        int count = u16(d, (int) ifd, little);
        for (int i = 0; i < count; i++) {
            long e = ifd + 2 + 12L * i;
            if (e + 12 > d.length) return 0;
            if (u16(d, (int) e, little) == 0x0112) {
                int v = u16(d, (int) e + 8, little);
                return (v >= 1 && v <= 8) ? v : 0;
            }
        }
        return 0;
    }

    private static int u16(byte[] d, int p, boolean little) {
        int a = d[p] & 0xFF;
        int b = d[p + 1] & 0xFF;
        return little ? (b << 8) | a : (a << 8) | b;
    }

    private static long u32(byte[] d, int p, boolean little) {
        long r = 0;
        for (int i = 0; i < 4; i++) {
            long v = d[p + (little ? 3 - i : i)] & 0xFF;
            r = (r << 8) | v;
        }
        return r;
    }
}
