package com.curseanimations;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.SpritePixels;

/**
 * One of the small pictures that the game had in 2012, like the icon of a prayer.
 */
class OldPicture
{
	private static final int ALPHA_BITS = 24;
	private static final int RGB = 0xFFFFFF;
	private static final int CHANNEL = 0xFF;

	@Getter
	private final BufferedImage image;
	private final int width;
	private final int height;
	/** The colours, or 0 where it's see-through. */
	private final int[] pixels;

	OldPicture(byte[] file) throws IOException
	{
		image = ImageIO.read(new ByteArrayInputStream(file));
		if (image == null)
		{
			throw new IOException("This isn't a picture");
		}

		width = image.getWidth();
		height = image.getHeight();
		pixels = image.getRGB(0, 0, width, height, null, 0, width);
		for (int i = 0; i < pixels.length; i++)
		{
			pixels[i] = pixels[i] >>> ALPHA_BITS == 0 ? 0 : Math.max(1, pixels[i] & RGB);
		}
	}

	/**
	 * @param cells how many columns and rows the picture is divided into
	 * @return how light one of those is, from 0 to 1. See-through is dark.
	 */
	float getLight(int column, int row, int cells)
	{
		int left = column * width / cells;
		int right = (column + 1) * width / cells;
		int top = row * height / cells;
		int bottom = (row + 1) * height / cells;
		float sum = 0;
		for (int y = top; y < bottom; y++)
		{
			for (int x = left; x < right; x++)
			{
				int pixel = pixels[y * width + x];
				sum += (pixel >> 16 & CHANNEL) + (pixel >> 8 & CHANNEL) + (pixel & CHANNEL);
			}
		}
		return sum / (3 * CHANNEL * (right - left) * (bottom - top));
	}

	SpritePixels toSprite(Client client)
	{
		return client.createSpritePixels(pixels.clone(), width, height);
	}
}
