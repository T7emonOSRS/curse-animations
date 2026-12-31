package com.curseanimations;

import java.util.Random;
import javax.annotation.Nullable;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;

/**
 * What Soul Split does to someone who you've damaged. A soul flies over to them and brings back what it took, while wisps
 * rise from the floor around them.
 */
class Drain
{
	private static final int HALF_TILE = Perspective.LOCAL_HALF_TILE_SIZE;
	/** Where the soul leaves the player and comes back, above the floor. */
	private static final float CHEST = 105;
	/** How far up it goes on its way around someone, compared with how tall they are. */
	private static final float MIDDLE = 0.4f;
	private static final float LOWEST = 40;
	private static final float HIGHEST = 110;
	/** How far the soul stays away from the middle of someone who takes up one tile, and of someone larger. */
	private static final float CLOSE = 46;
	private static final float WIDE = 70;
	/** How long the flight takes, in client ticks, and how much further it gets in each tick that it takes longer. */
	private static final float SHORTEST_FLIGHT = 40;
	private static final float LONGEST_FLIGHT = 85;
	private static final float SPEED = 45;
	/** The wisps start at this point of the flight. */
	private static final float ARRIVAL = 0.38f;

	private static final float[] GLOW_SPREAD = {8, 18, 38};
	private static final float[] GLOW_STRENGTH = {0.35f, 0.25f, 0.12f};
	private static final int WISP_GLOW_POINTS = 6;
	private static final float WISP_GLOW_SPREAD = 13;
	/** This is for every tile that someone takes up, because the wisps are further apart around someone larger. */
	private static final float WISP_GLOW_STRENGTH = 0.07f;
	/** The wisps start just above the floor, or it could show through them. */
	private static final int ABOVE_FLOOR = 4;
	/** How far someone sticks out to both sides, for every tile that they take up. */
	private static final float BODY = 40;

	private final Client client;
	private final Actor target;
	private final int worldView;
	private final int size;
	private final Soul soul;
	private final Wisps wisps;
	/** Whether it goes around them clockwise or the other way. */
	private final int side = new Random().nextBoolean() ? 1 : -1;
	private float flight;
	private int time;

	private Drain(Client client, Player player, Actor target, int size, Soul soul, Wisps wisps)
	{
		this.client = client;
		this.target = target;
		this.worldView = player.getLocalLocation().getWorldView();
		this.size = size;
		this.soul = soul;
		this.wisps = wisps;
	}

	/** @return null if the game is still loading what's needed */
	@Nullable
	static Drain start(Client client, Player player, Actor target)
	{
		int size = Math.max(1, target.getWorldArea().getWidth());
		Soul soul = Soul.create(client);
		Wisps wisps = Wisps.create(client, size);
		if (soul == null || wisps == null)
		{
			return null;
		}

		Drain drain = new Drain(client, player, target, size, soul, wisps);
		float[] from = drain.getChest(player);
		float length = Soul.getLength(from, drain.getTurningPoint(from), drain.getRadius());
		drain.flight = Math.min(LONGEST_FLIGHT, SHORTEST_FLIGHT + length / SPEED);
		drain.update(player);
		soul.setActive(true);
		return drain;
	}

	/**
	 * Moves on by one client tick.
	 *
	 * @return false if it's over
	 */
	boolean tick()
	{
		time++;
		Player player = client.getLocalPlayer();
		if (player == null
			|| player.getLocalLocation().getWorldView() != worldView // stepped onto a boat
			|| target.getLocalLocation().getWorldView() != worldView
			|| time >= Math.max(flight, flight * ARRIVAL + Wisps.LENGTH))
		{
			return false;
		}

		update(player);
		return true;
	}

	private void update(Player player)
	{
		int level = player.getWorldView().getPlane();
		float progress = time / flight;
		if (progress < 1)
		{
			float[] from = getChest(player);
			// it starts and ends a bit slower than it goes in between
			float eased = progress + (Act.ease(progress) - progress) * 0.6f;
			soul.fly(from, getTurningPoint(from), getRadius(), worldView, level, eased);
		}
		else
		{
			soul.setActive(false);
		}

		float risen = time - flight * ARRIVAL;
		if (risen >= 0)
		{
			wisps.setLocation(target.getLocalLocation(), level);
			wisps.setZ(getFloor(client, target) - ABOVE_FLOOR);
			wisps.update(risen);
			wisps.setActive(risen < Wisps.LENGTH);
		}
	}

	private float[] getChest(Player player)
	{
		LocalPoint location = player.getLocalLocation();
		return new float[]{location.getX(), location.getY(), getFloor(client, player) - CHEST};
	}

	/**
	 * @return the middle of the circle that the soul makes. With someone large, that's on the near side, because it
	 * would be out of sight behind them.
	 */
	private float[] getTurningPoint(float[] from)
	{
		LocalPoint location = target.getLocalLocation();
		float x = from[0] - location.getX();
		float y = from[1] - location.getY();
		float distance = Math.max(1, (float) Math.hypot(x, y));
		float near = Math.min((size - 1) * HALF_TILE / distance, 0.7f);
		float height = Math.max(LOWEST, Math.min(HIGHEST, target.getLogicalHeight() * MIDDLE));
		return new float[]{location.getX() + x * near, location.getY() + y * near, getFloor(client, target) - height};
	}

	private float getRadius()
	{
		return side * (size == 1 ? CLOSE : WIDE);
	}

	/** @return the height that the game draws someone at */
	static int getFloor(Client client, Actor actor)
	{
		int level = client.getLocalPlayer().getWorldView().getPlane();
		return Perspective.getFootprintTileHeight(client, actor.getLocalLocation(), level, actor.getFootprintSize())
			- actor.getAnimationHeightOffset();
	}

	void addLight(Player player, View view, Glow glow)
	{
		LocalPoint body = target.getLocalLocation();
		if (soul.isActive())
		{
			int[][] middle = view.project(soul, new float[]{0, -10, -10});
			float visibility = view.getVisibility(player.getLocalLocation(), BODY, soul.getX(), soul.getY())
				* view.getVisibility(body, BODY * size, soul.getX(), soul.getY());
			for (int layer = 0; layer < GLOW_SPREAD.length && View.isOnScreen(middle[0][0]); layer++)
			{
				glow.add(middle[0][0], middle[1][0], GLOW_SPREAD[layer] * view.getScale() * soul.getScale(),
					GLOW_STRENGTH[layer] * visibility);
			}
		}
		if (wisps.isActive())
		{
			float[][] points = wisps.getPoints(WISP_GLOW_POINTS);
			int[][] canvas = view.project(wisps, points);
			for (int i = 0; i < points.length; i++)
			{
				if (View.isOnScreen(canvas[0][i]))
				{
					// this never turns, so its model is the same way around as the world
					float x = wisps.getX() + points[i][0];
					float y = wisps.getY() + points[i][2];
					glow.add(canvas[0][i], canvas[1][i], WISP_GLOW_SPREAD * view.getScale() * wisps.getScale(),
						WISP_GLOW_STRENGTH * size * points[i][3] * view.getVisibility(body, BODY * size, x, y));
				}
			}
		}
	}

	void stop()
	{
		soul.setActive(false);
		wisps.setActive(false);
	}
}
