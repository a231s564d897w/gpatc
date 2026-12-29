package dev.jason.gboardpatches.extension.toprowswipe;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Icon;
import android.util.DisplayMetrics;

/** Monochrome keyboard-grid icon for the custom keyboard profile switcher. */
public final class GboardCustomKeyboardSwitchIcon {
    private static final float ICON_SIZE_DP = 24f;
    private static final float VIEWPORT = 24f;

    private GboardCustomKeyboardSwitchIcon() {
    }

    public static Icon createIcon(Context context) {
        if (context == null) {
            return null;
        }
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int sizePx = Math.max(1, Math.round(ICON_SIZE_DP * metrics.density));
        Bitmap bitmap = renderBitmap(sizePx, metrics.densityDpi);
        return bitmap == null ? null : Icon.createWithBitmap(bitmap);
    }

    public static Bitmap renderBitmap(int sizePx, int densityDpi) {
        if (sizePx <= 0) {
            return null;
        }
        try {
            float scale = sizePx / VIEWPORT;
            Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            if (densityDpi > 0) {
                bitmap.setDensity(densityDpi);
            }
            Canvas canvas = new Canvas(bitmap);

            Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
            outline.setColor(Color.WHITE);
            outline.setStyle(Paint.Style.STROKE);
            outline.setStrokeWidth(1.7f * scale);

            Paint keys = new Paint(Paint.ANTI_ALIAS_FLAG);
            keys.setColor(Color.WHITE);
            keys.setStyle(Paint.Style.FILL);

            RectF body = new RectF(
                    2.1f * scale, 4.4f * scale, 21.9f * scale, 19.7f * scale);
            canvas.drawRoundRect(body, 2.7f * scale, 2.7f * scale, outline);

            float keyWidth = 2.45f * scale;
            float keyHeight = 2.1f * scale;
            float gapX = 1.0f * scale;
            float gapY = 1.05f * scale;
            float startX = 3.9f * scale;
            float startY = 7.0f * scale;
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 5; column++) {
                    float left = startX + column * (keyWidth + gapX);
                    float top = startY + row * (keyHeight + gapY);
                    RectF key = new RectF(
                            left, top, left + keyWidth, top + keyHeight);
                    canvas.drawRoundRect(key, 0.55f * scale, 0.55f * scale, keys);
                }
            }

            RectF space = new RectF(
                    7.6f * scale, 17.0f * scale, 16.4f * scale, 17.8f * scale);
            canvas.drawRoundRect(space, 0.4f * scale, 0.4f * scale, keys);
            return bitmap;
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}
