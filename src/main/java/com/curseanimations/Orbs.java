package com.curseanimations;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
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

	private final List<List<Orb>> strings = new ArrayList<>();

	private Orbs()
	{
	}

	/**
	 * @return null if the game is still loading the model
	 */
	static Orbs create(Client client, Color colour)
	{
		Orbs orbs = new Orbs();
		for (int count : STRINGS)
		{
			List<Orb> string = new ArrayList<>();
			for (int i = 0; i < count; i++)
			{
				Orb orb = Orb.create(client, colour);
				if (orb == null)
				{
					return null;
				}
				string.add(orb);
			}
			orbs.strings.add(string);
		}
		return orbs;
	}

	@Override
	public void update(Player player, int time, float[] settings, Pose pose)
	{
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
				}
				orbs.get(i).setVisible(player, exists);
			}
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
	public void stop()
	{
		strings.forEach(string -> string.forEach(orb -> orb.setActive(false)));
	}
}
