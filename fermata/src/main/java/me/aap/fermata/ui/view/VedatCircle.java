package me.aap.fermata.ui.view;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Vedat: a circle that stays round whatever the shape of the button. */
class VedatCircle extends Drawable {
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

	VedatCircle(int color) {
		paint.setColor(color);
	}

	@Override
	public void draw(@NonNull Canvas canvas) {
		Rect b = getBounds();
		canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), Math.min(b.width(), b.height()) / 2f,
				paint);
	}

	@Override
	public void setAlpha(int alpha) {
		paint.setAlpha(alpha);
	}

	@Override
	public void setColorFilter(@Nullable ColorFilter filter) {
		paint.setColorFilter(filter);
	}

	@Override
	public int getOpacity() {
		return PixelFormat.TRANSLUCENT;
	}
}
