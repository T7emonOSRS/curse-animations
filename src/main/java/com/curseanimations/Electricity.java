package com.curseanimations;

import com.curseanimations.Pose.Setting;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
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

	/** How far the glow spreads around a bolt, in model units: a bright edge, a halo and a faint haze. */
	private static final float[] GLOW_SPREAD = {1.8f, 6, 18};
	/** How strong each of those is, for every point of light. */
	private static final float[] GLOW_STRENGTH = {0.2f, 0.035f, 0.006f};
	/** How much of what's behind the glow it can cover. */
	private static final float GLOW_LIMIT = 0.74f;
	/** How many points of light there are between two joints of a bolt. */
	private static final int GLOW_POINTS = 3;
	/** With this much charge, the light on the floor is at its brightest. */
	private static final float FULL_CHARGE = 0.6f;
	/** The sparks fly once the arms have swung up this far. */
	private static final float RELEASE = 140;

	private final Random random = new Random();
	private final List<Lightning> strands = new ArrayList<>();
	/** These are only there with HD effects. */
	private Glow glow;
	private FloorLight floorLight;
	private Sparks sparks;
	private boolean released;

	private Electricity()
	{
	}

	/** @return null if the game is still loading the model */
	static Electricity create(Client client, Supplier<Player> who, Color colour, boolean hd)
	{
		Electricity electricity = new Electricity();
		for (int i = 0; i < STRANDS; i++)
		{
			Lightning strand = Lightning.create(client, who,
				i == 0 ? ColorUtil.colorLerp(colour, Color.WHITE, 0.4) : colour);
			if (strand == null)
			{
				return null;
			}
			electricity.strands.add(strand);
		}

		if (hd)
		{
			electricity.glow = new Glow(colour, GLOW_LIMIT);
			electricity.sparks = new Sparks(colour);
			electricity.floorLight = FloorLight.create(client, who, colour);
			if (electricity.floorLight == null)
			{
				return null;
			}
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

		if (glow != null)
		{
			floorLight.update(player, Math.min(1, charge / FULL_CHARGE));
			sparks.update();
			Lightning bolt = strands.get(0);
			if (!released && Pose.get(settings, Setting.SWING) > RELEASE && bolt.isActive() && bolt.getJoints().length > 0)
			{
				released = true;
				sparks.burst(bolt, bolt.getJoints());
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
	public void paint(Graphics2D graphics, View view)
	{
		if (glow == null)
		{
			return;
		}

		for (Lightning strand : strands)
		{
			if (strand.isActive())
			{
				addGlow(strand, view);
			}
		}
		sparks.addLight(view, glow);
		glow.paint(graphics, view.getScale());
		sparks.paint(graphics, view);
	}

	private void addGlow(Lightning strand, View view)
	{
		float[][] joints = strand.getJoints();
		int[][] canvas = view.project(strand, joints);
		for (int i = 1; i < joints.length; i++)
		{
			if (!View.isOnScreen(canvas[0][i - 1]) || !View.isOnScreen(canvas[0][i]))
			{
				continue;
			}

			float visibility = view.getVisibility(strand, joints[i][1]);
			for (int point = 0; point < GLOW_POINTS; point++)
			{
				float along = (point + 0.5f) / GLOW_POINTS;
				float x = canvas[0][i - 1] + (canvas[0][i] - canvas[0][i - 1]) * along;
				float y = canvas[1][i - 1] + (canvas[1][i] - canvas[1][i - 1]) * along;
				for (int layer = 0; layer < GLOW_SPREAD.length; layer++)
				{
					glow.add(x, y, GLOW_SPREAD[layer] * view.getScale(), GLOW_STRENGTH[layer] * visibility);
				}
			}
		}
	}

	@Override
	public void stop()
	{
		strands.forEach(strand -> strand.setActive(false));
		if (floorLight != null)
		{
			floorLight.stop();
		}
	}
}
