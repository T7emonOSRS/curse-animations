package com.curseanimations;

import java.awt.Color;
import java.awt.Graphics2D;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;

/**
 * The light of a deflect curse. It appears on the player's right and sweeps along with their arm to the left, where it
 * splits into three streaks that fly off.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
class Streaks
{
	private static final int COUNT = 3;
	/** How wide a streak is where it's widest, from the middle to the edge. */
	private static final float HALF_WIDTH = 6;
	/**
	 * Where each streak goes, in the player's model. The first column is how far along it is, and then x, y and z.
	 * They're all together until they've passed the chest.
	 */
	private static final Curve[] PATHS = {
		new Curve(new float[][]{
			{0, -66, -131, -38}, {0.2f, -43, -143, -49}, {0.4f, -10, -155, -50}, {0.6f, 24, -167, -41},
			{0.75f, 44, -181, -24}, {0.9f, 55, -197, -3}, {1, 60, -209, 13}
		}),
		new Curve(new float[][]{
			{0, -67, -128, -39}, {0.2f, -44, -140, -51}, {0.4f, -10, -152, -52}, {0.6f, 28, -162, -43},
			{0.75f, 55, -171, -26}, {0.9f, 76, -181, -2}, {1, 87, -188, 16}
		}),
		new Curve(new float[][]{
			{0, -65, -125, -40}, {0.2f, -42, -137, -52}, {0.4f, -8, -148, -53}, {0.6f, 30, -157, -44},
			{0.75f, 58, -161, -27}, {0.9f, 80, -165, -4}, {1, 91, -168, 14}
		})
	};
	/** Which part of the path is lit at each tick: where the streaks end and where they begin. */
	private static final Curve LIT = new Curve(new float[][]{
		{8, 0, 0}, {11, 0, 0.12f}, {14, 0, 0.27f}, {18, 0, 0.42f}, {22, 0.06f, 0.54f}, {26, 0.26f, 0.74f},
		{30, 0.42f, 0.92f}, {34, 0.56f, 1}, {38, 0.7f, 1}, {42, 0.85f, 1}, {46, 1, 1}
	});
	private static final float START = 8;

	private static final float[] GLOW_SPREAD = {4, 11, 26};
	private static final float[] GLOW_STRENGTH = {0.1f, 0.05f, 0.018f};
	private static final float GLOW_LIMIT = 0.6f;
	/** The light on the floor is at its brightest when this much of the path is lit. */
	private static final float FULL_LIGHT = 0.5f;

	private final Blades blades;
	/** These are only there with HD effects. */
	private Glow glow;
	private FloorLight floorLight;

	/** @return null if the game is still loading the model */
	static Streaks create(Client client, Color colour, boolean hd)
	{
		Ribbons ribbons = Ribbons.create(client, COUNT, colour);
		if (ribbons == null)
		{
			return null;
		}

		Streaks streaks = new Streaks(new Blades(client, ribbons));
		if (hd)
		{
			streaks.glow = new Glow(colour, GLOW_LIMIT);
			streaks.floorLight = FloorLight.create(client, client::getLocalPlayer, colour);
			if (streaks.floorLight == null)
			{
				return null;
			}
		}
		return streaks;
	}

	void update(Player player, int time)
	{
		float[] lit = LIT.at(time);
		float length = time > START ? lit[1] - lit[0] : 0;
		for (int streak = 0; streak < COUNT; streak++)
		{
			float[][] middles = new float[Ribbons.JOINTS][];
			float[][] edges = new float[Ribbons.JOINTS][];
			for (int joint = 0; joint < Ribbons.JOINTS; joint++)
			{
				float along = joint / (Ribbons.JOINTS - 1f);
				middles[joint] = PATHS[streak].at(lit[0] + length * along);
				// like a blade: pointed at the back, and cut off at an angle at the front
				float width = Math.min(1, Math.min(0.15f + along * 2.2f, (1 - along) * 6));
				edges[joint] = new float[]{0, HALF_WIDTH * width * Math.min(1, length * 5), 0};
			}
			blades.ribbons.bend(streak, middles, edges);
		}
		blades.setVisible(player, length > 0);
		if (floorLight != null)
		{
			floorLight.update(player, Math.max(0, Math.min(1, length / FULL_LIGHT)));
		}
	}

	void paint(Graphics2D graphics, View view)
	{
		if (glow == null || !blades.isActive())
		{
			return;
		}

		for (int streak = 0; streak < COUNT; streak++)
		{
			float[][] joints = blades.ribbons.getJoints(streak);
			int[][] canvas = view.project(blades, joints);
			for (int i = 0; i < joints.length; i++)
			{
				if (View.isOnScreen(canvas[0][i]))
				{
					for (int layer = 0; layer < GLOW_SPREAD.length; layer++)
					{
						glow.add(canvas[0][i], canvas[1][i], GLOW_SPREAD[layer] * view.getScale(), GLOW_STRENGTH[layer]);
					}
				}
			}
		}
		glow.paint(graphics, view.getScale());
	}

	void stop()
	{
		blades.setActive(false);
		if (floorLight != null)
		{
			floorLight.stop();
		}
	}

	private static class Blades extends PlayerObject
	{
		private final Ribbons ribbons;

		private Blades(Client client, Ribbons ribbons)
		{
			super(client, client::getLocalPlayer);
			this.ribbons = ribbons;
		}

		@Override
		public Model getModel()
		{
			return ribbons.getModel();
		}
	}
}
