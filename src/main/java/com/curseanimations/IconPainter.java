package com.curseanimations;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Draws the picture of an item the way the game does it: from a model, with a black line around it. In these pictures, 0
 * is see-through.
 */
@RequiredArgsConstructor
class IconPainter
{
	static final int WIDTH = 36;
	static final int HEIGHT = 32;
	/** As close to black as it gets without being see-through. */
	static final int BLACK = 1;
	private static final int WHITE = 0xFFFFFF;

	/** Where the game has the middle of the picture. */
	private static final float MIDDLE = 16;
	private static final float ZOOM = 512;
	private static final double FULL_TURN = 2048;
	/** Every pixel is the average of this many by this many, and it takes this many of those to see anything there. */
	private static final int DETAIL = 3;
	private static final int ENOUGH = 5;
	/** How much closer every next layer of a model seems to be, for details on top of something. */
	private static final float LAYER = 0.0004f;
	private static final int OPAQUE = 255;

	/** The game's setting for that. */
	@Getter
	private final double brightness;
	/** The colours with every lightness, by hue and saturation. */
	private final Map<Integer, int[]> colours = new HashMap<>();

	/**
	 * @param further how much further away it is than usual
	 * @return the picture, without a line around it
	 */
	int[] draw(Mesh mesh, IconView view, float further)
	{
		float[][] points = project(mesh, view, view.distance * further);
		int size = WIDTH * DETAIL * HEIGHT * DETAIL;
		float[] depths = new float[size];
		int[] picture = new int[size];
		boolean[] filled = new boolean[size];
		for (int face = 0; face < mesh.getFaceCount(); face++)
		{
			if (mesh.transparencies[face] == 0)
			{
				fill(mesh, face, points, picture, depths, filled);
			}
		}

		// whatever you can see through goes on top of that, layer by layer and from the back to the front
		IntStream.range(0, mesh.getFaceCount())
			.filter(face -> mesh.transparencies[face] != 0)
			.boxed()
			.sorted(Comparator.<Integer>comparingInt(face -> mesh.layers[face])
				.thenComparing(face -> getNearness(mesh, face, points)))
			.forEach(face -> fill(mesh, face, points, picture, depths, filled));
		return shrink(picture, filled);
	}

	/** @return where every point is in the picture, and how near it is */
	private static float[][] project(Mesh mesh, IconView view, float distance)
	{
		float height = 0;
		for (float y : mesh.points[1])
		{
			height = Math.max(height, -y);
		}

		double roll = 2 * Math.PI * view.roll / FULL_TURN;
		double turn = 2 * Math.PI * view.turn / FULL_TURN;
		double pitch = 2 * Math.PI * view.pitch / FULL_TURN;
		double up = height / 2 + distance * Math.sin(pitch) + view.down;
		double away = distance * Math.cos(pitch) + view.down;
		float[][] projected = new float[3][mesh.getPointCount()];
		for (int i = 0; i < projected[0].length; i++)
		{
			double x = mesh.points[0][i];
			double y = mesh.points[1][i];
			double z = mesh.points[2][i];
			double rolled = y * Math.sin(roll) + x * Math.cos(roll);
			y = y * Math.cos(roll) - x * Math.sin(roll) + up;
			x = z * Math.sin(turn) + rolled * Math.cos(turn) + view.right;
			z = z * Math.cos(turn) - rolled * Math.sin(turn) + away;
			double far = y * Math.sin(pitch) + z * Math.cos(pitch);
			projected[0][i] = (float) (MIDDLE + x * ZOOM / far) * DETAIL;
			projected[1][i] = (float) (MIDDLE + (y * Math.cos(pitch) - z * Math.sin(pitch)) * ZOOM / far) * DETAIL;
			projected[2][i] = (float) (1 / far);
		}
		return projected;
	}

	private static float getNearness(Mesh mesh, int face, float[][] points)
	{
		return points[2][mesh.corners[0][face]] + points[2][mesh.corners[1][face]] + points[2][mesh.corners[2][face]];
	}

	private void fill(Mesh mesh, int face, float[][] points, int[] picture, float[] depths, boolean[] filled)
	{
		int a = mesh.corners[0][face];
		int b = mesh.corners[1][face];
		int c = mesh.corners[2][face];
		float[] xs = points[0];
		float[] ys = points[1];
		float area = (xs[b] - xs[a]) * (ys[c] - ys[a]) - (xs[c] - xs[a]) * (ys[b] - ys[a]);
		if (!(area < 0))
		{
			return; // this is the back of it
		}

		int[] colour = getColours(mesh.colours[0][face]);
		int transparency = mesh.transparencies[face] & 0xFF;
		int left = Math.max(0, (int) Math.min(xs[a], Math.min(xs[b], xs[c])));
		int right = Math.min(WIDTH * DETAIL - 1, (int) Math.max(xs[a], Math.max(xs[b], xs[c])));
		int top = Math.max(0, (int) Math.min(ys[a], Math.min(ys[b], ys[c])));
		int bottom = Math.min(HEIGHT * DETAIL - 1, (int) Math.max(ys[a], Math.max(ys[b], ys[c])));
		for (int y = top; y <= bottom; y++)
		{
			for (int x = left; x <= right; x++)
			{
				float px = x + 0.5f;
				float py = y + 0.5f;
				float inB = ((px - xs[a]) * (ys[c] - ys[a]) - (xs[c] - xs[a]) * (py - ys[a])) / area;
				float inC = ((xs[b] - xs[a]) * (py - ys[a]) - (px - xs[a]) * (ys[b] - ys[a])) / area;
				float inA = 1 - inB - inC;
				if (inA < 0 || inB < 0 || inC < 0)
				{
					continue;
				}

				int i = y * WIDTH * DETAIL + x;
				float depth = inA * points[2][a] + inB * points[2][b] + inC * points[2][c];
				depth *= 1 + LAYER * mesh.layers[face];
				if (depth < depths[i])
				{
					continue;
				}
				float lightness = inA * getLightness(mesh, 0, face) + inB * getLightness(mesh, 1, face)
					+ inC * getLightness(mesh, 2, face);
				int now = colour[Math.max(0, Math.min(Light.LIGHTNESS, Math.round(lightness)))];
				picture[i] = transparency == 0 ? now : mix(now, picture[i], transparency / (float) OPAQUE);
				depths[i] = transparency == 0 ? depth : depths[i];
				filled[i] = true;
			}
		}
	}

	private static int getLightness(Mesh mesh, int corner, int face)
	{
		return mesh.colours[corner][face] & Light.LIGHTNESS;
	}

	private int[] getColours(int colour)
	{
		return colours.computeIfAbsent(colour & 0xFFFF & ~Light.LIGHTNESS,
			hue -> IntStream.rangeClosed(0, Light.LIGHTNESS).map(light -> Light.toRgb(hue | light, brightness)).toArray());
	}

	private static int mix(int colour, int behind, float transparency)
	{
		int mixed = 0;
		for (int shift = 0; shift < 24; shift += 8)
		{
			float part = (colour >> shift & 0xFF) * (1 - transparency) + (behind >> shift & 0xFF) * transparency;
			mixed |= Math.round(part) << shift;
		}
		return mixed;
	}

	private static int[] shrink(int[] large, boolean[] filled)
	{
		int[] small = new int[WIDTH * HEIGHT];
		int[] counts = new int[small.length];
		int[][] sums = new int[small.length][3];
		for (int i = 0; i < large.length; i++)
		{
			if (filled[i])
			{
				int at = i / (WIDTH * DETAIL) / DETAIL * WIDTH + i % (WIDTH * DETAIL) / DETAIL;
				counts[at]++;
				for (int part = 0; part < 3; part++)
				{
					sums[at][part] += large[i] >> 8 * part & 0xFF;
				}
			}
		}
		for (int i = 0; i < small.length; i++)
		{
			if (counts[i] >= ENOUGH)
			{
				small[i] = Math.max(BLACK,
					sums[i][2] / counts[i] << 16 | sums[i][1] / counts[i] << 8 | sums[i][0] / counts[i]);
			}
		}
		return small;
	}

	/**
	 * @param border 1 for a black line around it, or 2 for a white one around that, as the game has it
	 * @param shadow its colour, or 0 for none
	 */
	static void finish(int[] picture, int border, int shadow)
	{
		if (border >= 1)
		{
			outline(picture, BLACK);
		}
		if (border >= 2)
		{
			outline(picture, WHITE);
		}
		// from the end, so that a shadow doesn't have a shadow of its own
		for (int i = picture.length - 1; i > WIDTH && shadow != 0; i--)
		{
			if (picture[i] == 0 && i % WIDTH > 0 && picture[i - WIDTH - 1] != 0)
			{
				picture[i] = shadow;
			}
		}
	}

	private static void outline(int[] picture, int colour)
	{
		int[] before = Arrays.copyOf(picture, picture.length);
		for (int i = 0; i < picture.length; i++)
		{
			int x = i % WIDTH;
			boolean next = x > 0 && before[i - 1] != 0
				|| x < WIDTH - 1 && before[i + 1] != 0
				|| i >= WIDTH && before[i - WIDTH] != 0
				|| i < before.length - WIDTH && before[i + WIDTH] != 0;
			if (before[i] == 0 && next)
			{
				picture[i] = colour;
			}
		}
	}

	/** Puts one picture on top of another. */
	static void cover(int[] picture, int[] top)
	{
		for (int i = 0; i < picture.length; i++)
		{
			picture[i] = top[i] == 0 ? picture[i] : top[i];
		}
	}
}
