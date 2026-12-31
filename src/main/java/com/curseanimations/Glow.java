package com.curseanimations;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * A soft glow that's painted over the game. It adds up the light of any number of points, so points that are close
 * together melt into one shape.
 */
@RequiredArgsConstructor
class Glow
{
	/** It's worked out in blocks of about this many model units, and then smoothed. That's a lot less work. */
	private static final float BLOCK = 2.5f;
	private static final int SMALLEST_BLOCK = 2;
	/** How far a point's light reaches, compared with its spread. */
	private static final float REACH = 3;
	/** How white the brightest part is. */
	private static final float WHITE = 0.35f;
	private static final float INVISIBLE = 1 / 255f;

	private final Color colour;
	/** How much of what's behind the glow it can cover. */
	private final float limit;
	private final List<float[]> points = new ArrayList<>();

	/** @param spread how far the light spreads, in pixels */
	void add(float x, float y, float spread, float strength)
	{
		points.add(new float[]{x, y, spread, strength});
	}

	/**
	 * Paints everything that was added since the last time.
	 *
	 * @param scale how many pixels a model unit is
	 */
	void paint(Graphics2D graphics, float scale)
	{
		Rectangle area = getArea(graphics.getClipBounds());
		int block = Math.max(SMALLEST_BLOCK, Math.round(scale * BLOCK));
		if (!area.isEmpty())
		{
			int width = (area.width + block - 1) / block;
			int height = (area.height + block - 1) / block;
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
			image.getRaster().setDataElements(0, 0, width, height, colour(addUp(area, block, width, height)));

			Object interpolation = graphics.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			graphics.drawImage(image, area.x, area.y, width * block, height * block, null);
			if (interpolation != null)
			{
				graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, interpolation);
			}
		}
		points.clear();
	}

	private Rectangle getArea(Rectangle clip)
	{
		Rectangle area = new Rectangle(-1, -1); // nothing yet
		for (float[] point : points)
		{
			int reach = (int) Math.ceil(point[2] * REACH);
			area.add(new Rectangle(Math.round(point[0]) - reach, Math.round(point[1]) - reach, 2 * reach, 2 * reach));
		}
		return clip == null ? area : area.intersection(clip);
	}

	private float[] addUp(Rectangle area, int block, int width, int height)
	{
		float[] light = new float[width * height];
		for (float[] point : points)
		{
			float x = point[0] - area.x;
			float y = point[1] - area.y;
			float reach = point[2] * REACH;
			int left = Math.max(0, (int) ((x - reach) / block));
			int right = Math.min(width, (int) ((x + reach) / block) + 1);
			int top = Math.max(0, (int) ((y - reach) / block));
			int bottom = Math.min(height, (int) ((y + reach) / block) + 1);
			if (left >= right || top >= bottom)
			{
				continue; // off the screen
			}

			float[] across = fade(x, point[2], block, left, right);
			float[] down = fade(y, point[2], block, top, bottom);
			for (int row = top; row < bottom; row++)
			{
				float strength = point[3] * down[row - top];
				for (int column = left; column < right; column++)
				{
					light[row * width + column] += strength * across[column - left];
				}
			}
		}
		return light;
	}

	/** How strong the light of a point is in some of the blocks along one axis. Multiplying both axes makes it round. */
	private static float[] fade(float middle, float spread, int block, int first, int last)
	{
		float[] strengths = new float[last - first];
		for (int i = first; i < last; i++)
		{
			float distance = ((i + 0.5f) * block - middle) / spread;
			strengths[i - first] = Math.abs(distance) < REACH ? (float) Math.exp(-distance * distance / 2) : 0;
		}
		return strengths;
	}

	private int[] colour(float[] light)
	{
		int[] pixels = new int[light.length];
		for (int i = 0; i < light.length; i++)
		{
			float covers = 1 - (float) Math.exp(-light[i] / limit);
			float opacity = covers * limit;
			if (opacity > INVISIBLE)
			{
				float white = covers * covers * covers * WHITE;
				pixels[i] = Math.round(opacity * 255) << 24
					| mix(colour.getRed(), white) << 16
					| mix(colour.getGreen(), white) << 8
					| mix(colour.getBlue(), white);
			}
		}
		return pixels;
	}

	private static int mix(int channel, float white)
	{
		return Math.round(channel + (255 - channel) * white);
	}
}
