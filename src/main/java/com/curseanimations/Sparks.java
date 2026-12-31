package com.curseanimations;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.runelite.api.RuneLiteObject;
import net.runelite.client.util.ColorUtil;

/**
 * Sparks that fly off in all directions and then fall. They stay where they are in the world if the player walks on.
 */
class Sparks
{
	private static final int COUNT = 24;
	/** All of these are in client ticks and model units. */
	private static final float LIFETIME = 29;
	private static final float SLOWEST = 1.1f;
	private static final float FASTEST = 3.8f;
	private static final float UPWARDS = 0.4f;
	private static final float DRAG = 0.956f;
	private static final float GRAVITY = 0.065f;
	/** A spark is drawn from where it is now to where it was this long ago. */
	private static final float TAIL = 2.1f;
	private static final float THICKNESS = 0.9f;
	private static final float GLOW_SPREAD = 2.6f;
	private static final float GLOW_STRENGTH = 0.3f;

	/** The first three are where it is: x, height and y in the world. The last three are its speed in each direction. */
	private final List<float[]> sparks = new ArrayList<>();
	private final Random random = new Random();
	private final Color colour;
	private float age;

	Sparks(Color colour)
	{
		this.colour = ColorUtil.colorLerp(colour, Color.WHITE, 0.45);
	}

	/** @param origins the points in the object's model that they can start from */
	void burst(RuneLiteObject object, float[][] origins)
	{
		age = 0;
		sparks.clear();
		for (int i = 0; i < COUNT; i++)
		{
			float[] from = View.getPlace(object, origins[random.nextInt(origins.length)]);
			// any direction is as likely as any other
			double height = random.nextDouble() * 2 - 1;
			double around = random.nextDouble() * 2 * Math.PI;
			double sideways = Math.sqrt(1 - height * height);
			float speed = SLOWEST + random.nextFloat() * (FASTEST - SLOWEST);
			sparks.add(new float[]{
				from[0],
				from[1],
				from[2],
				(float) (Math.cos(around) * sideways) * speed,
				(float) height * speed - UPWARDS,
				(float) (Math.sin(around) * sideways) * speed
			});
		}
	}

	/** Moves them on by one client tick. */
	void update()
	{
		age++;
		if (age >= LIFETIME)
		{
			sparks.clear();
		}
		for (float[] spark : sparks)
		{
			for (int axis = 0; axis < 3; axis++)
			{
				spark[axis] += spark[axis + 3];
				spark[axis + 3] *= DRAG;
			}
			spark[4] += GRAVITY;
		}
	}

	void addLight(View view, Glow glow)
	{
		for (float[] spark : sparks)
		{
			int[][] point = view.project(spark);
			if (View.isOnScreen(point[0][0]))
			{
				glow.add(point[0][0], point[1][0], GLOW_SPREAD * view.getScale(), GLOW_STRENGTH * getOpacity());
			}
		}
	}

	void paint(Graphics2D graphics, View view)
	{
		if (sparks.isEmpty())
		{
			return;
		}

		Stroke stroke = graphics.getStroke();
		Object antialiasing = graphics.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		float thickness = Math.max(1, view.getScale() * THICKNESS);
		graphics.setStroke(new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		graphics.setColor(ColorUtil.colorWithAlpha(colour, Math.round(getOpacity() * 255)));
		for (float[] spark : sparks)
		{
			float[] tail = {spark[0] - spark[3] * TAIL, spark[1] - spark[4] * TAIL, spark[2] - spark[5] * TAIL};
			int[][] line = view.project(spark, tail);
			if (View.isOnScreen(line[0][0]) && View.isOnScreen(line[0][1]))
			{
				graphics.drawLine(line[0][0], line[1][0], line[0][1], line[1][1]);
			}
		}
		graphics.setStroke(stroke);
		if (antialiasing != null)
		{
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
		}
	}

	private float getOpacity()
	{
		return 1 - age / LIFETIME;
	}
}
