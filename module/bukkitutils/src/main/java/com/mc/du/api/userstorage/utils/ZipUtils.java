package com.mc.du.api.userstorage.utils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class ZipUtils {

    public static byte[] compress(String str) throws IOException {
        if (str == null || str.isEmpty()) return null;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(str.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    public static String decompress(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) return null;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPInputStream ungzip = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
            byte[] buffer = new byte[256];
            int n;
            while ((n = ungzip.read(buffer)) >= 0) {
                out.write(buffer, 0, n);
            }
        }
        return out.toString(String.valueOf(StandardCharsets.UTF_8));
    }

}
