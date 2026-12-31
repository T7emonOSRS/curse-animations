package com.curseanimations;

import java.util.Arrays;

/**
 * The storm of 2012 had a texture of clouds that moved. Old School can't show that, so this lets lighter and darker bands go
 * around it.
 */
class Clouds
{
	/** What the storm itself is made of, and the wisps around that. */
	private static final int CLOUD = 1154;
	private static final int WISP = 1283;
	private static final int INVISIBLE = 255;
	// how light they are, how much that varies, and how see-through they are
	private static final int LIGHTNESS = 54;
	private static final int VARIATION = 46;
	private static final int CLOUD_TRANSPARENCY = 25;
	private static final int WISP_LIGHTNESS = 118;
	private static final int WISP_TRANSPARENCY = 185;
	/** Bands on top of each other: how many there are, how steep they are, how fast they go, and how much they count. */
	private static final float[][] BANDS = {{2, 0.055f, 0.24f, 0.6f}, {3, 0.11f, 0.4f, 0.3f}, {1, -0.03f, 0.13f, 0.1f}};

	private final OldModel model;
	private final boolean there;

	Clouds(OldModel model)
	{
		this.model = model;
		this.there = Arrays.stream(model.materials).anyMatch(material -> material == CLOUD);
	}

	/**
	 * @param colours the lightness of every face changes in here, for each of its corners
	 * @param transparencies these change too
	 * @param time in client ticks
	 */
	void paint(int[][] colours, byte[] transparencies, int time)
	{
		for (int i = 0; there && i < transparencies.length; i++)
		{
			boolean wisp = model.materials[i] == WISP;
			float most = -1;
			for (int corner = 0; corner < colours.length; corner++)
			{
				float amount = getAmount(model.corners[corner][i], time);
				most = Math.max(most, amount);
				int lightness = wisp ? WISP_LIGHTNESS : Math.round(LIGHTNESS + VARIATION * amount);
				colours[corner][i] = colours[corner][i] & ~Light.LIGHTNESS | lightness;
			}

			// wisps added light to what's behind them, so black ones didn't do anything. The rest is where dust came from.
			boolean black = (model.colours[i] & Light.LIGHTNESS) == 0;
			int transparency = model.materials[i] == CLOUD ? CLOUD_TRANSPARENCY : INVISIBLE;
			if (wisp && !black && most > 0)
			{
				transparency = Math.round(INVISIBLE - (INVISIBLE - WISP_TRANSPARENCY) * most);
			}
			transparencies[i] = (byte) Math.max(transparencies[i] & INVISIBLE, transparency);
		}
	}

	/** @return how light a point is, from -1 to 1 */
	private float getAmount(int point, int time)
	{
		double angle = Math.atan2(model.points[2][point], model.points[0][point]);
		float amount = 0;
		for (float[] band : BANDS)
		{
			amount += band[3] * (float) Math.sin(band[0] * angle + band[1] * model.points[1][point] + band[2] * time);
		}
		return amount;
	}
}
