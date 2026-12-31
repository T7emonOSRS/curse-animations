package com.curseanimations;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.util.ColorUtil;

/**
 * A pool of light on the floor under the player. It's a stack of flat, see-through discs, each a bit larger than the
 * one before. Together they fade out towards the edge.
 */
class FloorLight
{
	/** A bit less than a tile in every direction. */
	private static final float RADIUS = 122;
	/** How much of the floor the light covers in the middle. */
	private static final float OPACITY = 0.5f;
	/** With fewer than this, you can see their edges on a dark floor. */
	private static final int DISCS = 12;
	/** How white the smallest disc is. The larger half isn't white at all. */
	private static final float WHITE = 0.3f;

	private final List<Disc> discs = new ArrayList<>();

	private FloorLight()
	{
	}

	/** @return null if the game is still loading the model */
	static FloorLight create(Client client, Supplier<Player> who, Color colour)
	{
		FloorLight light = new FloorLight();
		for (int i = 0; i < DISCS; i++)
		{
			ModelData surface = client.loadModelData(Disc.MODEL);
			if (surface == null)
			{
				return null;
			}
			float white = WHITE * Math.max(0, 1 - 2f * i / DISCS);
			light.discs.add(new Disc(client, who, surface, ColorUtil.colorLerp(colour, Color.WHITE, white), i));
		}
		return light;
	}

	/** @param strength from 0 to 1 */
	void update(Player player, float strength)
	{
		for (Disc disc : discs)
		{
			disc.setStrength(strength);
			disc.setVisible(player, strength > 0);
		}
	}

	void stop()
	{
		discs.forEach(disc -> disc.setActive(false));
	}

	/**
	 * How far light has to get through at a distance from the middle, so that several layers together give the opacity
	 * that's needed there.
	 */
	private static float getDepth(float distance)
	{
		float nearness = Math.max(0, 1 - distance / RADIUS);
		return -(float) Math.log(1 - OPACITY * nearness * nearness * (3 - 2 * nearness));
	}

	private static class Disc extends PlayerObject
	{
		/** The wine in a fermenting vat: a flat, round surface that's made of three rings. Models have no gameval constants. */
		private static final int MODEL = 7779;
		private static final short MODEL_COLOUR = 13518;
		/** Between the middle and the first ring, between the first and the second, and between the second and the third. */
		private static final float[] MODEL_RINGS = {40, 88, 99};
		private static final int RINGS = MODEL_RINGS.length;
		/** How far it floats above the floor. If it's any lower, the floor shows through. */
		private static final int LIFT = 2;
		/** Next to a cliff, it doesn't go further down or up than this. */
		private static final int STEEPEST = 48;
		/** The game uses this for something else. Nobody can tell it apart from completely see-through. */
		private static final int RESERVED_TRANSPARENCY = 254;

		private final Client client;
		/** Where each point is, as seen from above. */
		private final float[] x;
		private final float[] z;
		/** Which ring each face ends at. */
		private final int[] faceRings;
		/** How far light has to get through inside each ring. */
		private final float[] depths = new float[RINGS + 1];
		private final byte[] transparencies;

		private Disc(Client client, Supplier<Player> who, ModelData surface, Color colour, int number)
		{
			super(client, who);
			this.client = client;
			ModelData own = surface.cloneVertices()
				.cloneTransparencies(true)
				.cloneColors()
				.recolor(MODEL_COLOUR, JagexColor.rgbToHSL(colour.getRGB(), 1.0d));

			// every ring makes it a bit lighter from there on, halfway between its own distance and the next
			float step = RADIUS / (DISCS * RINGS);
			for (int ring = RINGS; ring > 0; ring--)
			{
				float edge = (number * RINGS + ring) * step;
				float next = ring < RINGS ? depths[ring + 1] : 0;
				depths[ring] = next + getDepth(edge - step / 2) - getDepth(edge + step / 2);
			}

			int points = own.getVerticesCount();
			int[] pointRings = new int[points];
			x = new float[points];
			z = new float[points];
			for (int i = 0; i < points; i++)
			{
				float distance = (float) Math.hypot(own.getVerticesX()[i], own.getVerticesZ()[i]);
				while (pointRings[i] < RINGS && distance > MODEL_RINGS[pointRings[i]])
				{
					pointRings[i]++;
				}
				// the model isn't exactly round, so only the direction is used
				float radius = pointRings[i] == 0 ? 0 : (number * RINGS + pointRings[i]) * step;
				x[i] = distance == 0 ? 0 : own.getVerticesX()[i] / distance * radius;
				z[i] = distance == 0 ? 0 : own.getVerticesZ()[i] / distance * radius;
			}

			faceRings = new int[own.getFaceCount()];
			for (int i = 0; i < faceRings.length; i++)
			{
				faceRings[i] = Math.max(pointRings[own.getFaceIndices1()[i]],
					Math.max(pointRings[own.getFaceIndices2()[i]], pointRings[own.getFaceIndices3()[i]]));
			}

			// the model that this makes uses the same arrays, so it can be changed later
			transparencies = own.getFaceTransparencies();
			// as bright as it gets, because it's light and not an object
			setModel(own.light(ModelData.DEFAULT_AMBIENT + 64, ModelData.DEFAULT_CONTRAST + 2000,
				ModelData.DEFAULT_X, ModelData.DEFAULT_Y, ModelData.DEFAULT_Z));
		}

		private void setStrength(float strength)
		{
			for (int i = 0; i < transparencies.length; i++)
			{
				int transparency = (int) Math.round(255 * Math.exp(-depths[faceRings[i]] * strength));
				transparencies[i] = (byte) (transparency == RESERVED_TRANSPARENCY ? 255 : transparency);
			}
		}

		/** Lays every point on the floor, so it also works on a slope. */
		@Override
		public Model getModel()
		{
			Model model = super.getModel();
			WorldView worldView = client.getWorldView(getWorldView());
			if (worldView == null)
			{
				return null;
			}

			double sine = Math.sin(getOrientation() * Perspective.UNIT);
			double cosine = Math.cos(getOrientation() * Perspective.UNIT);
			for (int i = 0; i < x.length; i++)
			{
				LocalPoint point = getLocation().plus(
					(int) Math.round(x[i] * cosine + z[i] * sine),
					(int) Math.round(z[i] * cosine - x[i] * sine));
				int up = 0;
				if (point.getSceneX() >= 0 && point.getSceneX() < worldView.getSizeX()
					&& point.getSceneY() >= 0 && point.getSceneY() < worldView.getSizeY())
				{
					up = Perspective.getTileHeight(client, point, getLevel()) - getZ();
				}
				model.getVerticesX()[i] = x[i];
				model.getVerticesY()[i] = Math.max(-STEEPEST, Math.min(STEEPEST, up)) - LIFT;
				model.getVerticesZ()[i] = z[i];
			}
			model.translate(0, 0, 0); // makes the game measure it again
			return model;
		}
	}
}
