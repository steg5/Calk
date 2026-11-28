package com.example.gryntsivgames.uno;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.HashMap;

// Кеш готових картинок карт: векторна карта малюється один раз на розмір, далі — drawBitmap
public final class CardCache {
    public interface Painter {
        void paint(Canvas c, float x, float y, float w, float h);
    }

    private static final HashMap<String, Bitmap> M = new HashMap<String, Bitmap>();
    private static final Paint BP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static boolean busy;
    private static final int PAD = 2;

    private CardCache() {
    }

    public static void draw(Canvas c, String key, float x, float y, float w, float h, Painter pt) {
        int iw = Math.round(w), ih = Math.round(h);
        if (busy || iw < 8 || ih < 8 || iw > 900 || ih > 1400) {
            pt.paint(c, x, y, w, h);
            return;
        }
        String k = key + "|" + iw + "x" + ih;
        Bitmap b = M.get(k);
        if (b == null) {
            if (M.size() > 220) M.clear();
            try {
                b = Bitmap.createBitmap(iw + PAD * 2, ih + PAD * 2, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(b);
                busy = true;
                pt.paint(bc, PAD, PAD, iw, ih);
            } catch (Throwable e) {
                b = null;
            } finally {
                busy = false;
            }
            if (b == null) {
                pt.paint(c, x, y, w, h);
                return;
            }
            M.put(k, b);
        }
        c.drawBitmap(b, x - PAD + (w - iw) / 2f, y - PAD + (h - ih) / 2f, BP);
    }

    public static void clear() {
        M.clear();
    }
}
