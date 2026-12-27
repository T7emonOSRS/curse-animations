package com.curseanimations;

import com.curseanimations.Pose.Setting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.client.util.ColorUtil;

/**
 * Turmoil's electricity: a bright bolt between the fists, with thinner strands flickering around it.
 */
class Electricity implements Spell
{
	private static final int STRANDS = 3;
	/** How often the electricity jumps to another shape, in client ticks. */
	private static final int CRACKLE = 3;

	private final Random random = new Random();
	private final List<Lightning> strands = new ArrayList<>();

	private Electricity()
	{
	}

	/**
	 * @return null if the game is still loading the model
	 */
	static Electricity create(Client client, Color colour)
	{
		Electricity electricity = new Electricity();
		for (int i = 0; i < STRANDS; i++)
		{
			Lightning strand = Lightning.create(client, i == 0 ? ColorUtil.colorLerp(colour, Color.WHITE, 0.4) : colour);
			if (strand == null)
			{
				return null;
			}
			electricity.strands.add(strand);
		}
		return electricity;
	}

	@Override
	public void update(Player player, int time, float[] settings, Pose pose)
	{
		float charge = Pose.get(settings, Setting.CHARGE);
		// while the arms are up, the electricity bows upwards to stay clear of the head
		float arc = Math.max(0, Pose.get(settings, Setting.SWING)) / 15;
		for (int i = 0; i < strands.size(); i++)
		{
			strands.get(i).connect(pose.getRightFist(), pose.getLeftFist(), arc);
			if ((time + i) % CRACKLE == 0)
			{
				crackle(player, strands.get(i), i, charge);
			}
		}
	}

	private void crackle(Player player, Lightning strand, int number, float charge)
	{
		if (number == 0)
		{
			strand.crackle(0.35f + charge * 0.7f, 0.3f + charge * 0.18f);
			strand.setVisible(player, charge > 0);
			return;
		}

		// these start flickering once there's enough charge
		float extra = charge - number * 0.35f;
		strand.crackle(0.25f + extra * 0.25f, 0.3f + charge * 0.2f);
		strand.setVisible(player, extra > 0 && random.nextFloat() < 0.35f + extra);
	}

	@Override
	public void stop()
	{
		strands.forEach(strand -> strand.setActive(false));
	}
}
