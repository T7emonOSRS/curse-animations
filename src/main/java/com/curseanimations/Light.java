package com.curseanimations;

/**
 * A light that shines on models the way the game does it.
 */
final class Light
{
	private static final int CONTRAST_BITS = 8;
	/** The light on people: it comes from above, and a bit from the right and the front. */
	static final Light OUTSIDE = new Light(64, 850, -30, -50, -30);
	/** The length of the arrow that says which way a face points. */
	private static final float ARROW = 256;
	private static final float FLAT = 1.5f;
	/** Colours have 6 bits of hue, 3 of saturation and 7 of lightness. */
	private static final int LIGHTNESS_BITS = 7;
	static final int LIGHTNESS = (1 << LIGHTNESS_BITS) - 1;
	private static final int DARKEST = 2;
	private static final int LIGHTEST = 126;

	private final int ambient;
	private final float brightness;
	/** Where the light comes from. */
	private final float[] direction;

	private Light(int ambient, int contrast, float... direction)
	{
		this.ambient = ambient;
		this.direction = direction;
		this.brightness = (int) length(direction) * contrast >> CONTRAST_BITS;
	}

	/**
	 * @param ambient how much lighter than usual it is everywhere
	 * @param contrast how much less than usual the direction matters
	 * @return the light for the picture of an item
	 */
	static Light forIcon(int ambient, int contrast)
	{
		return new Light(64 + ambient, 768 + contrast, -50, -10, -50);
	}

	/**
	 * @param points the x, y and z of every point
	 * @param corners the three points of every face
	 * @param colours the colour of every face without any light on it
	 * @param flat whether each face has sharp edges
	 * @return the colour of every face at each of its corners
	 */
	int[][] shade(float[][] points, int[][] corners, int[] colours, boolean[] flat)
	{
		float[][] faces = new float[colours.length][];
		float[][] sums = new float[points[0].length][3];
		int[] counts = new int[points[0].length];
		for (int i = 0; i < faces.length; i++)
		{
			faces[i] = getArrow(points, corners[0][i], corners[1][i], corners[2][i]);
			for (int corner = 0; corner < corners.length && !flat[i]; corner++)
			{
				int point = corners[corner][i];
				counts[point]++;
				for (int axis = 0; axis < 3; axis++)
				{
					sums[point][axis] += faces[i][axis];
				}
			}
		}

		int[][] shaded = new int[corners.length][colours.length];
		for (int i = 0; i < colours.length; i++)
		{
			for (int corner = 0; corner < corners.length; corner++)
			{
				int point = corners[corner][i];
				float light = flat[i] ? getLight(faces[i], FLAT) : getLight(sums[point], counts[point]);
				shaded[corner][i] = change(colours[i], light / (LIGHTNESS + 1));
			}
		}
		return shaded;
	}

	/** @return which way a face points */
	private static float[] getArrow(float[][] points, int a, int b, int c)
	{
		float ux = points[0][b] - points[0][a];
		float uy = points[1][b] - points[1][a];
		float uz = points[2][b] - points[2][a];
		float vx = points[0][c] - points[0][a];
		float vy = points[1][c] - points[1][a];
		float vz = points[2][c] - points[2][a];
		float[] arrow = {uy * vz - vy * uz, uz * vx - vz * ux, ux * vy - vx * uy};
		float length = Math.max(0.001f, length(arrow)) / ARROW;
		return new float[]{arrow[0] / length, arrow[1] / length, arrow[2] / length};
	}

	private float getLight(float[] arrow, float share)
	{
		float same = arrow[0] * direction[0] + arrow[1] * direction[1] + arrow[2] * direction[2];
		return ambient + same / (brightness * share);
	}

	private static float length(float[] arrow)
	{
		return (float) Math.sqrt(arrow[0] * arrow[0] + arrow[1] * arrow[1] + arrow[2] * arrow[2]);
	}

	/**
	 * @param colour in the game's format
	 * @param shaded the same colour, but lighter or darker
	 * @param amount how close to that it gets, from 0 to 1
	 */
	static int mix(int colour, int shaded, float amount)
	{
		int from = colour & LIGHTNESS;
		return change(colour, 1 + ((shaded & LIGHTNESS) - from) * amount / Math.max(1, from));
	}

	/**
	 * @param colour in the game's format
	 * @param times how much lighter it gets
	 */
	static int change(int colour, float times)
	{
		int lightness = (int) ((colour & LIGHTNESS) * times);
		return colour & 0xFFFF & ~LIGHTNESS | Math.max(DARKEST, Math.min(LIGHTEST, lightness));
	}

	/**
	 * @param colour in the game's format
	 * @param brightness the game's setting for that
	 * @return the red, green and blue of it
	 */
	static int toRgb(int colour, double brightness)
	{
		double hue = (colour >> 10 & 63) / 64.0 + 0.5 / 64;
		double saturation = (colour >> LIGHTNESS_BITS & 7) / 8.0 + 0.5 / 8;
		double lightness = (colour & LIGHTNESS) / 128.0;
		double most = lightness < 0.5 ? lightness * (1 + saturation) : lightness + saturation - lightness * saturation;
		double least = 2 * lightness - most;
		int rgb = 0;
		for (int part = 1; part >= -1; part--)
		{
			double at = hue + part / 3.0;
			at -= Math.floor(at);
			double amount = 6 * at < 1 ? least + (most - least) * 6 * at
				: 2 * at < 1 ? most
				: 3 * at < 2 ? least + (most - least) * (2 / 3.0 - at) * 6
				: least;
			rgb = rgb << 8 | Math.min(255, (int) (Math.pow(amount, brightness) * 256));
		}
		return rgb;
	}
}
