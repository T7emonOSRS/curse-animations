package com.curseanimations;

import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * How the player's surroundings end up on the screen, at one moment.
 */
class View
{
	/** The game uses this for points that are behind the camera. */
	private static final int NOWHERE = Integer.MIN_VALUE;
	private static final int RULER = 64;
	/** How far behind the middle of the player something has to be before their body hides most of it. */
	private static final float BODY_DEPTH = 30;
	private static final float HIDDEN = 0.35f;
	private static final float HEAD_HEIGHT = -185;

	private final Client client;
	private final WorldView worldView;
	private final LocalPoint player;
	/** How many pixels a model unit is, where the player is. */
	@Getter
	private final float scale;

	private View(Client client, Player player)
	{
		this.client = client;
		this.worldView = player.getWorldView();
		this.player = player.getLocalLocation();
		this.scale = measure(Perspective.getTileHeight(client, this.player, worldView.getPlane()));
	}

	/** @return null if the player isn't in view */
	static View of(Client client, Player player)
	{
		View view = new View(client, player);
		return view.scale > 0 ? view : null;
	}

	/**
	 * Three equally long rulers at right angles look shorter the more they point away from you. But the squares of
	 * their lengths always add up to the same, from every side.
	 */
	private float measure(int ground)
	{
		float x = player.getX();
		float y = player.getY();
		int[][] ends = project(0, 0, 0, 0,
			new float[]{x, x + RULER, x, x},
			new float[]{ground, ground, ground - RULER, ground},
			new float[]{y, y, y, y + RULER});
		double sum = 0;
		for (int i = 1; i < 4; i++)
		{
			if (ends[0][0] == NOWHERE || ends[0][i] == NOWHERE)
			{
				return 0;
			}
			sum += Math.pow(ends[0][i] - ends[0][0], 2) + Math.pow(ends[1][i] - ends[1][0], 2);
		}
		return (float) Math.sqrt(sum / 2) / RULER;
	}

	/**
	 * @param points x, y and z of each point in the object's model
	 * @return the x of every point on the screen, and the y
	 */
	int[][] project(RuneLiteObject object, float[]... points)
	{
		return project(object.getX(), object.getZ(), object.getY(), object.getOrientation(),
			axis(points, 0), axis(points, 1), axis(points, 2));
	}

	/** @param points x, y and z of each point in the world, with y as the height */
	int[][] project(float[]... points)
	{
		return project(0, 0, 0, 0, axis(points, 0), axis(points, 1), axis(points, 2));
	}

	private int[][] project(int x, int height, int y, int orientation, float[] xs, float[] heights, float[] ys)
	{
		int[][] canvas = new int[2][xs.length];
		Perspective.modelToCanvas(client, worldView, xs.length, x, y, height, orientation, xs, ys, heights, canvas[0], canvas[1]);
		return canvas;
	}

	private static float[] axis(float[][] points, int axis)
	{
		float[] values = new float[points.length];
		for (int i = 0; i < points.length; i++)
		{
			values[i] = points[i][axis];
		}
		return values;
	}

	/**
	 * @param point somewhere in the object's model
	 * @return the same spot in the world: x, height and y
	 */
	static float[] getPlace(RuneLiteObject object, float[] point)
	{
		double sine = Math.sin(object.getOrientation() * Perspective.UNIT);
		double cosine = Math.cos(object.getOrientation() * Perspective.UNIT);
		return new float[]{
			object.getX() + (float) (point[0] * cosine + point[2] * sine),
			object.getZ() + point[1],
			object.getY() + (float) (point[2] * cosine - point[0] * sine)
		};
	}

	static boolean isOnScreen(int x)
	{
		return x != NOWHERE;
	}

	/**
	 * What's painted over the game also covers what should be in front of it. So light from behind the player has to be
	 * weaker, or it would shine right through them.
	 *
	 * @param height in the player's model, so up is negative
	 * @return from 0 to 1, which is in plain sight
	 */
	float getVisibility(RuneLiteObject object, float height)
	{
		if (height < HEAD_HEIGHT || !worldView.isTopLevel())
		{
			return 1;
		}

		float x = player.getX() - client.getCameraX();
		float y = player.getY() - client.getCameraY();
		float distance = Math.max(1, (float) Math.hypot(x, y));
		float behind = ((object.getX() - player.getX()) * x + (object.getY() - player.getY()) * y) / distance;
		return Math.max(HIDDEN, 1 - Math.max(0, behind) / BODY_DEPTH * (1 - HIDDEN));
	}

	/**
	 * The same, but for light that isn't close to the player, so other things can be in front of it.
	 *
	 * @param body the middle of whatever can be in front of it
	 * @param width how far that sticks out to both sides
	 * @param x where the light is
	 * @param y where the light is
	 * @return from 0 to 1, which is in plain sight
	 */
	float getVisibility(LocalPoint body, float width, float x, float y)
	{
		if (!worldView.isTopLevel())
		{
			return 1;
		}

		float ahead = body.getX() - client.getCameraX();
		float aside = body.getY() - client.getCameraY();
		float distance = Math.max(1, (float) Math.hypot(ahead, aside));
		float behind = ((x - body.getX()) * ahead + (y - body.getY()) * aside) / distance;
		float next = Math.abs((x - body.getX()) * aside - (y - body.getY()) * ahead) / distance;
		float isBehind = Math.max(0, Math.min(1, behind / BODY_DEPTH));
		float isInLine = Math.max(0, Math.min(1, 1 - (next - width) / BODY_DEPTH));
		return 1 - isBehind * isInLine * (1 - HIDDEN);
	}
}
