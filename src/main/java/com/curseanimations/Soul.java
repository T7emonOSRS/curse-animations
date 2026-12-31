package com.curseanimations;

import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.AnimationController;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;

/**
 * The soul that Soul Split sends out. It flies to someone, circles around them and comes back.
 */
class Soul extends RuneLiteObject
{
	/** It's this small when it leaves and when it comes back. */
	private static final float SMALLEST = 0.3f;
	/** How much of the flight it takes to grow, and to shrink again. */
	private static final float GROWING = 0.14f;
	/** To find out which way it's going. */
	private static final float A_MOMENT = 0.005f;

	@Getter
	private float scale;

	private Soul(Client client, Model model)
	{
		super(client);
		setModel(model);
		setAnimationController(new AnimationController(client, AnimationID.NEX_SPOT_SOULSPLIT_PROJ));
	}

	/** @return null if the game is still loading the model */
	@Nullable
	static Soul create(Client client)
	{
		Model model = SoulModel.createSoul(client);
		return model == null ? null : new Soul(client, model);
	}

	/**
	 * @param from where it comes from: x, y and height
	 * @param to the middle of the circle
	 * @param radius of that circle. Negative is the other way around.
	 * @param progress from 0 to 1
	 */
	void fly(float[] from, float[] to, float radius, int worldView, int level, float progress)
	{
		float[] now = getPoint(from, to, radius, progress);
		float[] next = getPoint(from, to, radius, progress + A_MOMENT);
		setLocation(new LocalPoint(Math.round(now[0]), Math.round(now[1]), worldView), level);
		setZ(Math.round(now[2]));
		// it faces south by default
		setOrientation((int) Math.round(Math.atan2(next[0] - now[0], next[1] - now[1]) / Perspective.UNIT) + 1024 & 2047);
		scale = SMALLEST + (1 - SMALLEST) * Math.min(1, Math.min(progress, 1 - progress) / GROWING);
	}

	/** @return how far it is there and back */
	static float getLength(float[] from, float[] to, float radius)
	{
		float distance = getDistance(from, to, Math.abs(radius));
		double corner = Math.acos(Math.abs(radius) / distance);
		return (float) (2 * distance * Math.sin(corner) + Math.abs(radius) * 2 * (Math.PI - corner));
	}

	/** The circle has to be further away than its own size, or there'd be no way in. */
	private static float getDistance(float[] from, float[] to, float radius)
	{
		return Math.max(radius * 1.02f, (float) Math.hypot(from[0] - to[0], from[1] - to[1]));
	}

	/**
	 * It flies in a straight line until it touches the circle, follows that around the back, and leaves in a straight
	 * line on the other side.
	 */
	private static float[] getPoint(float[] from, float[] to, float radius, float progress)
	{
		int side = radius < 0 ? -1 : 1;
		radius = Math.abs(radius);
		float distance = getDistance(from, to, radius);
		double corner = Math.acos(radius / distance);
		double straight = distance * Math.sin(corner);
		double around = 2 * (Math.PI - corner);
		double travelled = getLength(from, to, radius) * progress;

		// as seen from the middle of the circle: ahead is towards where it came from
		double ahead;
		double aside;
		if (travelled < straight || travelled > straight + around * radius)
		{
			boolean leaving = travelled < straight;
			double left = leaving ? travelled : getLength(from, to, radius) - travelled;
			double part = left / straight;
			ahead = distance + (Math.cos(corner) * radius - distance) * part;
			aside = Math.sin(corner) * radius * part * (leaving ? 1 : -1);
		}
		else
		{
			double angle = corner + (travelled - straight) / radius;
			ahead = Math.cos(angle) * radius;
			aside = Math.sin(angle) * radius;
		}

		double direction = Math.atan2(from[1] - to[1], from[0] - to[0]);
		double x = Math.cos(direction);
		double y = Math.sin(direction);
		float near = (float) Math.max(0, Math.min(1, (ahead + radius) / (distance + radius)));
		return new float[]{
			to[0] + (float) (ahead * x - aside * side * y),
			to[1] + (float) (ahead * y + aside * side * x),
			to[2] + (from[2] - to[2]) * near * near
		};
	}

	@Override
	public Model getModel()
	{
		// the animated model is a fresh copy every time, so its points can be moved freely
		Model model = super.getModel();
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			model.getVerticesX()[i] *= scale;
			model.getVerticesY()[i] *= scale;
			model.getVerticesZ()[i] *= scale;
		}
		return model;
	}
}
