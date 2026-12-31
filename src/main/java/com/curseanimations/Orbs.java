package com.curseanimations;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * Berserker's orbs. Two strings of them wind upwards around the player, on opposite sides. The orbs appear one after
 * the other, and then swell up and fade away while they drift on.
 */
class Orbs implements Spell
{
	/** How many orbs there are in each string. */
	private static final int[] STRINGS = {7, 6};
	/** When the first orb appears, how much later the second string starts, and the time between orbs, in client ticks. */
	private static final int START = 5;
	private static final int STRING_DELAY = 10;
	private static final int ORB_DELAY = 4;
	/** How long each orb takes to appear, and how long it exists. */
	private static final float FADE_IN = 4;
	private static final float LIFETIME = 36;

	/** How far the glow spreads outside an orb, in model units, and how strong each of those layers is. */
	private static final float[] GLOW_SPREAD = {3.5f, 10, 23.5f};
	private static final float[] GLOW_STRENGTH = {0.4f, 0.6f, 0.65f};
	/** How much of what's behind the glow it can cover. */
	private static final float GLOW_LIMIT = 0.5f;
	/** The light on the floor is at its brightest with this much orb around, seen from the front, in square model units. */
	private static final float FULL_LIGHT = 750;

	private final List<List<Orb>> strings = new ArrayList<>();
	/** These are only there with HD effects. */
	private Glow glow;
	private FloorLight floorLight;

	private Orbs()
	{
	}

	/** @return null if the game is still loading the model */
	static Orbs create(Client client, Supplier<Player> who, Color colour, boolean hd)
	{
		Orbs orbs = new Orbs();
		for (int count : STRINGS)
		{
			List<Orb> string = new ArrayList<>();
			for (int i = 0; i < count; i++)
			{
				Orb orb = Orb.create(client, who, colour);
				if (orb == null)
				{
					return null;
				}
				string.add(orb);
			}
			orbs.strings.add(string);
		}

		if (hd)
		{
			orbs.glow = new Glow(getLightColour(colour), GLOW_LIMIT);
			orbs.floorLight = FloorLight.create(client, who, getLightColour(colour));
			if (orbs.floorLight == null)
			{
				return null;
			}
		}
		return orbs;
	}

	/** Light has to be brighter than the orbs themselves, or it looks like a stain. */
	private static Color getLightColour(Color colour)
	{
		float[] hsb = Color.RGBtoHSB(colour.getRed(), colour.getGreen(), colour.getBlue(), null);
		return Color.getHSBColor(hsb[0], hsb[1] * 0.7f, Math.min(1, hsb[2] * 1.65f));
	}

	@Override
	public void update(Player player, int time, float[] settings, Pose pose)
	{
		float light = 0;
		for (int string = 0; string < strings.size(); string++)
		{
			List<Orb> orbs = strings.get(string);
			for (int i = 0; i < orbs.size(); i++)
			{
				float age = time - START - string * STRING_DELAY - i * ORB_DELAY;
				boolean exists = age > 0 && age < LIFETIME;
				if (exists)
				{
					place(orbs.get(i), string, i, age);
					light += orbs.get(i).getLight() / FULL_LIGHT;
				}
				orbs.get(i).setVisible(player, exists);
			}
		}
		if (floorLight != null)
		{
			floorLight.update(player, Math.min(1, light));
		}
	}

	/** All of this was measured in recordings of the original. */
	private static void place(Orb orb, int string, int number, float age)
	{
		double angle = Math.toRadians(24 + string * 200 + number * 32 + age * 0.67); // clockwise from the front
		float distance = 43 + age * 0.09f;
		float height = 14 + string * 12 + number * 16 + age * 0.76f;
		float opacity = Math.min(age / FADE_IN, (LIFETIME - age) / (LIFETIME - FADE_IN));
		orb.set(new float[]{
			-distance * (float) Math.sin(angle),
			-height,
			-distance * (float) Math.cos(angle)
		}, 10.6f + age * 0.44f, opacity);
	}

	@Override
	public void paint(Graphics2D graphics, View view)
	{
		if (glow == null)
		{
			return;
		}

		for (List<Orb> string : strings)
		{
			for (Orb orb : string)
			{
				if (orb.isActive())
				{
					addGlow(orb, view);
				}
			}
		}
		glow.paint(graphics, view.getScale());
	}

	private void addGlow(Orb orb, View view)
	{
		int[][] middle = view.project(orb, new float[3]);
		if (!View.isOnScreen(middle[0][0]))
		{
			return;
		}

		float visibility = view.getVisibility(orb, orb.getMiddle()[1]);
		for (int layer = 0; layer < GLOW_SPREAD.length; layer++)
		{
			// a blurred ball: the same amount of light, but over a larger area
			float variance = orb.getSize() * orb.getSize() / 4 + GLOW_SPREAD[layer] * GLOW_SPREAD[layer];
			glow.add(middle[0][0], middle[1][0], (float) Math.sqrt(variance) * view.getScale(),
				visibility * GLOW_STRENGTH[layer] * orb.getLight() / (2 * variance));
		}
	}

	@Override
	public void stop()
	{
		strings.forEach(string -> string.forEach(orb -> orb.setActive(false)));
		if (floorLight != null)
		{
			floorLight.stop();
		}
	}
}
