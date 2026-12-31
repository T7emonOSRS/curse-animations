package com.curseanimations;

import lombok.RequiredArgsConstructor;
import net.runelite.api.Model;

/**
 * Where an arrow has to go when the player shoots it differently: from the hand at the string to the hand at the bow.
 */
@RequiredArgsConstructor
class Grip
{
	/** How far the tip sticks out in front of the bow. */
	private static final float TIP = 14;
	/** How much the bow decides where the arrow points, for when both hands are close together. */
	private static final float AIM = 25;

	/** Where the bow is, compared with where the game would have it. */
	private final Placement bow;
	private final float[] leftHand;
	private final float[] rightHand;

	/** @param arrow the arrow the way the game has it. This moves it. */
	void move(Model arrow)
	{
		float[][] points = {arrow.getVerticesX(), arrow.getVerticesY(), arrow.getVerticesZ()};
		int count = arrow.getVerticesCount();
		for (int i = 0; i < count; i++)
		{
			float[] point = bow.apply(points[0][i], points[1][i], points[2][i]);
			set(points, i, point);
		}

		// from any point, the furthest one is at an end, and from there the furthest one is at the other end
		int end = getFurthest(arrow, 0);
		int tip = getFurthest(arrow, end);
		if (getDistance(arrow, end, leftHand) > getDistance(arrow, tip, leftHand))
		{
			int other = end;
			end = tip;
			tip = other;
		}
		float[] tail = {points[0][end], points[1][end], points[2][end]};
		float[] now = {points[0][tip] - tail[0], points[1][tip] - tail[1], points[2][tip] - tail[2]};
		float length = getLength(now);
		float[] wanted = new float[now.length];
		for (int axis = 0; axis < wanted.length; axis++)
		{
			wanted[axis] = rightHand[axis] - leftHand[axis] + now[axis] / length * AIM;
		}
		float newLength = getLength(wanted);
		float stretch = Math.max(1, (newLength - AIM + TIP) / length);
		for (int i = 0; i < count; i++)
		{
			// how far along the arrow this is, and how far from the middle of it
			float along = 0;
			for (int axis = 0; axis < now.length; axis++)
			{
				along += (points[axis][i] - tail[axis]) * now[axis] / length;
			}
			float[] point = new float[now.length];
			for (int axis = 0; axis < now.length; axis++)
			{
				float aside = points[axis][i] - tail[axis] - now[axis] / length * along;
				point[axis] = leftHand[axis] + wanted[axis] / newLength * along * stretch + aside;
			}
			set(points, i, point);
		}
	}

	private static void set(float[][] points, int i, float[] point)
	{
		for (int axis = 0; axis < point.length; axis++)
		{
			points[axis][i] = point[axis];
		}
	}

	private static float getLength(float[] direction)
	{
		return (float) Math.sqrt(direction[0] * direction[0] + direction[1] * direction[1] + direction[2] * direction[2]);
	}

	private static int getFurthest(Model model, int from)
	{
		float[] start = {model.getVerticesX()[from], model.getVerticesY()[from], model.getVerticesZ()[from]};
		int furthest = from;
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			if (getDistance(model, i, start) > getDistance(model, furthest, start))
			{
				furthest = i;
			}
		}
		return furthest;
	}

	private static double getDistance(Model model, int point, float[] from)
	{
		return Math.hypot(Math.hypot(model.getVerticesX()[point] - from[0], model.getVerticesY()[point] - from[1]),
			model.getVerticesZ()[point] - from[2]);
	}
}
