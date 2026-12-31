package com.curseanimations;

import java.util.Random;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObject;

/**
 * The wisps that rise from the floor around whoever Soul Split drains.
 */
class Wisps extends RuneLiteObject
{
	/** How long it takes until the last one is gone, in client ticks. */
	static final int LENGTH = 58;

	private static final int COUNT = SoulModel.WISPS;
	private static final int POINTS = SoulModel.WISP_POINTS;
	/** How far the wisps are from the middle in the model, and how much further out they go for every extra tile. */
	private static final float DISTANCE = 56;
	private static final float EXTRA_DISTANCE = 56;
	/** How much larger the wisps themselves are for every extra tile. */
	private static final float EXTRA_SIZE = 0.25f;
	/** The most that a wisp starts later than the first. */
	private static final float DELAY = 5;
	private static final float LIFETIME = LENGTH - DELAY;
	/** After this much of its life, a wisp has grown to its full height. */
	private static final float GROWN = 0.5f;
	/** And after this much, it comes off the floor. */
	private static final float LIFT_OFF = 0.52f;
	/** How far it floats up after that, compared with its height. */
	private static final float RISE = 0.22f;
	private static final float SWAY = 2.5f;
	private static final float SWAY_SPEED = 0.16f;

	private final float[] x;
	private final float[] y;
	private final float[] z;
	/** Where each wisp stands, and how tall it is. */
	private final float[][] places = new float[COUNT][3];
	private final float[] delays = new float[COUNT];
	/** How far out the wisps stand, compared with the model, and how large they are. */
	private final float spread;
	/** How large the wisps are, compared with the model. */
	@Getter
	private final float scale;
	private float time;

	private Wisps(Client client, Model model, int size)
	{
		super(client);
		setModel(model);
		x = model.getVerticesX().clone();
		y = model.getVerticesY().clone();
		z = model.getVerticesZ().clone();
		spread = 1 + EXTRA_DISTANCE * (size - 1) / DISTANCE;
		scale = 1 + EXTRA_SIZE * (size - 1);
		Random random = new Random();
		for (int wisp = 0; wisp < COUNT; wisp++)
		{
			delays[wisp] = random.nextFloat() * DELAY;
			for (int point = 0; point < POINTS; point++)
			{
				int i = SoulModel.FIRST_WISP + wisp * POINTS + point;
				places[wisp][0] += x[i] / POINTS;
				places[wisp][1] += z[i] / POINTS;
				places[wisp][2] = Math.max(places[wisp][2], -y[i]); // up is negative
			}
		}
	}

	/**
	 * @param size how many tiles wide the one in the middle is
	 * @return null if the game is still loading the model
	 */
	@Nullable
	static Wisps create(Client client, int size)
	{
		Model model = SoulModel.createWisps(client);
		return model == null ? null : new Wisps(client, model, size);
	}

	/** @param time how long ago the first one appeared, in client ticks */
	void update(float time)
	{
		this.time = time;
	}

	/**
	 * @param part how far up the wisp, from 0 to 1
	 * @return where that is in this object's model, and how long the wisp is, compared with how tall it gets
	 */
	private float[] getPoint(int wisp, float part)
	{
		float age = Math.max(0, Math.min(1, (time - delays[wisp]) / LIFETIME));
		float grown = Math.min(1, age / GROWN);
		float lifted = Math.max(0, (age - LIFT_OFF) / (1 - LIFT_OFF));
		float height = places[wisp][2] * scale;
		float top = height * (grown * (2 - grown) + RISE * lifted);
		float bottom = top * lifted * lifted;
		float sway = SWAY * (float) Math.sin(part * 5 + wisp - time * SWAY_SPEED);
		return new float[]{
			places[wisp][0] * spread + sway,
			-(bottom + (top - bottom) * part),
			places[wisp][1] * spread + sway,
			(top - bottom) / height
		};
	}

	/**
	 * @return some points on all the wisps, in this object's model, and how long the wisp is, compared with how tall it gets
	 */
	float[][] getPoints(int perWisp)
	{
		float[][] points = new float[COUNT * perWisp][];
		for (int i = 0; i < points.length; i++)
		{
			points[i] = getPoint(i / perWisp, (i % perWisp + 0.5f) / perWisp);
		}
		return points;
	}

	@Override
	public Model getModel()
	{
		Model model = super.getModel();
		for (int i = SoulModel.FIRST_WISP; i < SoulModel.FIRST_WISP + COUNT * POINTS; i++)
		{
			int wisp = (i - SoulModel.FIRST_WISP) / POINTS;
			float[] middle = getPoint(wisp, -y[i] / places[wisp][2]);
			model.getVerticesX()[i] = middle[0] + (x[i] - places[wisp][0]) * scale;
			model.getVerticesY()[i] = middle[1];
			model.getVerticesZ()[i] = middle[2] + (z[i] - places[wisp][1]) * scale;
		}
		model.translate(0, 0, 0); // makes the game measure it again
		return model;
	}
}
