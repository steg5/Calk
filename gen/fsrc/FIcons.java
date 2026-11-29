package com.example.gryntsivgames.farm;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

// Тварини «Ферми люкс», намальовані кодом. Види: 0 качка, 1 коза, 2 свиня, 3 кінь, 4 корова, 5 малий пес, 6 великий пес, 7 лисиця, 8 ведмідь.
public class FIcons {
    public static final int SMALL_DOG = 5, BIG_DOG = 6, FOX = 7, BEAR = 8;
    public static final String[] TITLES = {"Качка", "Коза", "Свиня", "Кінь", "Корова", "Малий пес", "Великий пес", "Лисиця", "Ведмідь"};
    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF R = new RectF();
    private static final Path PA = new Path();

    // грань кубика рушія (0..4 тварини, 5 лисиця, 6 ведмідь) -> вид малюнка
    public static int faceKind(int f) {
        if (f == FEngine.FOX) return FOX;
        if (f == FEngine.BEAR) return BEAR;
        return f;
    }

    private static void fill(Canvas c, int col) {
        P.setStyle(Paint.Style.FILL);
        P.setColor(col);
    }

    private static void circ(Canvas c, float x, float y, float r, int col) {
        fill(c, col);
        c.drawCircle(x, y, r, P);
    }

    private static void oval(Canvas c, float x, float y, float rx, float ry, int col) {
        fill(c, col);
        R.set(x - rx, y - ry, x + rx, y + ry);
        c.drawOval(R, P);
    }

    private static void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        fill(c, col);
        PA.reset();
        PA.moveTo(x1, y1);
        PA.lineTo(x2, y2);
        PA.lineTo(x3, y3);
        PA.close();
        c.drawPath(PA, P);
    }

    private static void eyes(Canvas c, float x, float y, float dx, float r) {
        circ(c, x - dx, y, r, 0xFF212121);
        circ(c, x + dx, y, r, 0xFF212121);
        circ(c, x - dx + r * 0.3f, y - r * 0.3f, r * 0.35f, 0xFFFFFFFF);
        circ(c, x + dx + r * 0.3f, y - r * 0.3f, r * 0.35f, 0xFFFFFFFF);
    }

    private static void arcLine(Canvas c, float cx, float cy, float rx, float ry, float a0, float sw, float w, int col) {
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeWidth(w);
        P.setColor(col);
        R.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawArc(R, a0, sw, false, P);
        P.setStyle(Paint.Style.FILL);
    }

    // s - розмір (діаметр області малювання), центр (cx, cy)
    public static void draw(Canvas c, int kind, float cx, float cy, float s) {
        float r = s * 0.5f;
        if (kind == 0) {
            // качка
            oval(c, cx - r * 0.05f, cy + r * 0.35f, r * 0.78f, r * 0.5f, 0xFFFFD54F);
            oval(c, cx - r * 0.2f, cy + r * 0.4f, r * 0.4f, r * 0.26f, 0xFFFFB300);
            circ(c, cx + r * 0.3f, cy - r * 0.3f, r * 0.42f, 0xFFFFD54F);
            tri(c, cx + r * 0.62f, cy - r * 0.38f, cx + r * 1.05f, cy - r * 0.2f, cx + r * 0.62f, cy - r * 0.08f, 0xFFFF7043);
            circ(c, cx + r * 0.38f, cy - r * 0.42f, r * 0.07f, 0xFF212121);
        } else if (kind == 1) {
            // коза
            arcLine(c, cx - r * 0.4f, cy - r * 0.55f, r * 0.3f, r * 0.45f, 180f, 200f, r * 0.14f, 0xFF8D6E63);
            arcLine(c, cx + r * 0.4f, cy - r * 0.55f, r * 0.3f, r * 0.45f, 160f, -200f, r * 0.14f, 0xFF8D6E63);
            tri(c, cx - r * 0.5f, cy - r * 0.1f, cx - r * 1.05f, cy - r * 0.05f, cx - r * 0.55f, cy + r * 0.25f, 0xFFCFD8DC);
            tri(c, cx + r * 0.5f, cy - r * 0.1f, cx + r * 1.05f, cy - r * 0.05f, cx + r * 0.55f, cy + r * 0.25f, 0xFFCFD8DC);
            oval(c, cx, cy + r * 0.05f, r * 0.55f, r * 0.7f, 0xFFF5F5F5);
            oval(c, cx, cy + r * 0.5f, r * 0.3f, r * 0.2f, 0xFFE0E0E0);
            tri(c, cx - r * 0.12f, cy + r * 0.62f, cx + r * 0.12f, cy + r * 0.62f, cx, cy + r * 1.0f, 0xFFF5F5F5);
            eyes(c, cx, cy - r * 0.1f, r * 0.26f, r * 0.09f);
        } else if (kind == 2) {
            // свиня
            tri(c, cx - r * 0.75f, cy - r * 0.35f, cx - r * 0.3f, cy - r * 0.8f, cx - r * 0.1f, cy - r * 0.4f, 0xFFF48FB1);
            tri(c, cx + r * 0.75f, cy - r * 0.35f, cx + r * 0.3f, cy - r * 0.8f, cx + r * 0.1f, cy - r * 0.4f, 0xFFF48FB1);
            circ(c, cx, cy, r * 0.82f, 0xFFF8BBD0);
            oval(c, cx, cy + r * 0.2f, r * 0.42f, r * 0.3f, 0xFFF06292);
            circ(c, cx - r * 0.15f, cy + r * 0.2f, r * 0.06f, 0xFF880E4F);
            circ(c, cx + r * 0.15f, cy + r * 0.2f, r * 0.06f, 0xFF880E4F);
            eyes(c, cx, cy - r * 0.22f, r * 0.34f, r * 0.09f);
        } else if (kind == 3) {
            // кінь
            tri(c, cx - r * 0.3f, cy - r * 0.95f, cx - r * 0.05f, cy - r * 0.45f, cx - r * 0.55f, cy - r * 0.45f, 0xFF6D4C41);
            oval(c, cx - r * 0.15f, cy - r * 0.05f, r * 0.62f, r * 0.8f, 0xFF4E342E);
            oval(c, cx + r * 0.05f, cy + r * 0.05f, r * 0.55f, r * 0.8f, 0xFF8D6E63);
            oval(c, cx + r * 0.22f, cy + r * 0.62f, r * 0.42f, r * 0.34f, 0xFFA1887F);
            circ(c, cx + r * 0.1f, cy + r * 0.66f, r * 0.05f, 0xFF3E2723);
            circ(c, cx + r * 0.36f, cy + r * 0.66f, r * 0.05f, 0xFF3E2723);
            circ(c, cx + r * 0.22f, cy - r * 0.18f, r * 0.09f, 0xFF212121);
            tri(c, cx + r * 0.1f, cy - r * 0.95f, cx + r * 0.4f, cy - r * 0.45f, cx - r * 0.05f, cy - r * 0.5f, 0xFF8D6E63);
        } else if (kind == 4) {
            // корова
            tri(c, cx - r * 0.85f, cy - r * 0.55f, cx - r * 0.6f, cy - r * 0.9f, cx - r * 0.4f, cy - r * 0.55f, 0xFFFFF59D);
            tri(c, cx + r * 0.85f, cy - r * 0.55f, cx + r * 0.6f, cy - r * 0.9f, cx + r * 0.4f, cy - r * 0.55f, 0xFFFFF59D);
            oval(c, cx - r * 0.85f, cy - r * 0.15f, r * 0.3f, r * 0.17f, 0xFFF5F5F5);
            oval(c, cx + r * 0.85f, cy - r * 0.15f, r * 0.3f, r * 0.17f, 0xFFF5F5F5);
            oval(c, cx, cy - r * 0.05f, r * 0.6f, r * 0.78f, 0xFFFAFAFA);
            oval(c, cx - r * 0.32f, cy - r * 0.35f, r * 0.2f, r * 0.26f, 0xFF37474F);
            oval(c, cx, cy + r * 0.45f, r * 0.45f, r * 0.3f, 0xFFF8BBD0);
            circ(c, cx - r * 0.15f, cy + r * 0.45f, r * 0.06f, 0xFF880E4F);
            circ(c, cx + r * 0.15f, cy + r * 0.45f, r * 0.06f, 0xFF880E4F);
            eyes(c, cx, cy - r * 0.1f, r * 0.28f, r * 0.09f);
        } else if (kind == 5) {
            // малий пес
            oval(c, cx - r * 0.6f, cy + r * 0.05f, r * 0.25f, r * 0.5f, 0xFF5D4037);
            oval(c, cx + r * 0.6f, cy + r * 0.05f, r * 0.25f, r * 0.5f, 0xFF5D4037);
            circ(c, cx, cy, r * 0.6f, 0xFFD7A86E);
            oval(c, cx, cy + r * 0.25f, r * 0.3f, r * 0.22f, 0xFFF5E6CC);
            circ(c, cx, cy + r * 0.2f, r * 0.1f, 0xFF212121);
            eyes(c, cx, cy - r * 0.15f, r * 0.24f, r * 0.08f);
        } else if (kind == 6) {
            // великий пес
            tri(c, cx - r * 0.75f, cy - r * 0.85f, cx - r * 0.2f, cy - r * 0.55f, cx - r * 0.75f, cy - r * 0.1f, 0xFF455A64);
            tri(c, cx + r * 0.75f, cy - r * 0.85f, cx + r * 0.2f, cy - r * 0.55f, cx + r * 0.75f, cy - r * 0.1f, 0xFF455A64);
            circ(c, cx, cy, r * 0.72f, 0xFF78909C);
            oval(c, cx, cy + r * 0.3f, r * 0.4f, r * 0.3f, 0xFFECEFF1);
            oval(c, cx, cy + r * 0.2f, r * 0.14f, r * 0.1f, 0xFF212121);
            eyes(c, cx, cy - r * 0.18f, r * 0.3f, r * 0.09f);
            fill(c, 0xFFD32F2F);
            R.set(cx - r * 0.55f, cy + r * 0.72f, cx + r * 0.55f, cy + r * 0.92f);
            c.drawRoundRect(R, r * 0.1f, r * 0.1f, P);
        } else if (kind == 7) {
            // лисиця
            tri(c, cx - r * 0.8f, cy - r * 0.9f, cx - r * 0.1f, cy - r * 0.45f, cx - r * 0.85f, cy - r * 0.1f, 0xFFE64A19);
            tri(c, cx + r * 0.8f, cy - r * 0.9f, cx + r * 0.1f, cy - r * 0.45f, cx + r * 0.85f, cy - r * 0.1f, 0xFFE64A19);
            tri(c, cx - r * 0.9f, cy - r * 0.1f, cx + r * 0.9f, cy - r * 0.1f, cx, cy + r * 0.95f, 0xFFFF7043);
            tri(c, cx - r * 0.9f, cy + r * 0.1f, cx, cy + r * 0.95f, cx - r * 0.2f, cy + r * 0.2f, 0xFFFFFFFF);
            tri(c, cx + r * 0.9f, cy + r * 0.1f, cx, cy + r * 0.95f, cx + r * 0.2f, cy + r * 0.2f, 0xFFFFFFFF);
            circ(c, cx, cy + r * 0.88f, r * 0.1f, 0xFF212121);
            eyes(c, cx, cy + r * 0.1f, r * 0.3f, r * 0.08f);
        } else {
            // ведмідь
            circ(c, cx - r * 0.62f, cy - r * 0.62f, r * 0.28f, 0xFF4E342E);
            circ(c, cx + r * 0.62f, cy - r * 0.62f, r * 0.28f, 0xFF4E342E);
            circ(c, cx, cy, r * 0.8f, 0xFF6D4C41);
            oval(c, cx, cy + r * 0.3f, r * 0.4f, r * 0.32f, 0xFFD7B48B);
            oval(c, cx, cy + r * 0.2f, r * 0.14f, r * 0.1f, 0xFF212121);
            eyes(c, cx, cy - r * 0.2f, r * 0.3f, r * 0.09f);
        }
    }
}
