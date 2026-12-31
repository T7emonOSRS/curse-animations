package com.curseanimations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The armour of 2012 is thicker than Old School's, and it doesn't have layers. So a cape has to move back a bit to stay on
 * top of it, and an amulet has to come forward.
 */
final class Room
{
	// where to compare them: behind the upper body
	private static final float TOP = -160;
	private static final float BOTTOM = -105;
	private static final float SIDE = 20;
	private static final float STEP = 4;
	/** How much of the cape has to be on top. There can be a strap around the neck, for example. */
	private static final float MOST = 0.8f;
	private static final float CAPE_SPACE = 1;
	private static final float FURTHEST_BACK = 12;
	private static final float NOWHERE = -Float.MAX_VALUE;

	/** How far in front of the armour it is. */
	private static final float AMULET_SPACE = 1.2f;
	/** The armour isn't flat, so this also looks a bit to the side of every point. */
	private static final float[][] AROUND = {{0, 0}, {-2, 0}, {2, 0}, {0, -2}, {0, 2}};
	/** Points that are this close together move together, or a gem would become flat. */
	private static final float TOGETHER = 6;
	/** More than this, and it's under something that sticks out. It would look strange on top of that. */
	private static final float FURTHEST_FORWARD = 24;

	private Room()
	{
	}

	/**
	 * @param mesh the player without what's swapped for something else
	 * @param withoutCape the same without their cape
	 * @param armour what's over their upper body
	 * @return how far backwards every point of the player goes, which is 0 for everything that isn't a cape
	 */
	static float[] forCape(Mesh mesh, Mesh withoutCape, Mesh armour)
	{
		float[] shifts = new float[mesh.getPointCount()];
		boolean[] isCape = findOnly(mesh, withoutCape);
		float shift = measure(mesh, isCape, armour);
		for (int i = 0; i < shifts.length; i++)
		{
			shifts[i] = isCape[i] ? shift : 0;
		}
		return shifts;
	}

	private static float measure(Mesh mesh, boolean[] isCape, Mesh armour)
	{
		List<Float> needed = new ArrayList<>();
		for (float x = -SIDE; x <= SIDE; x += STEP)
		{
			for (float y = TOP; y <= BOTTOM; y += STEP)
			{
				float cape = NOWHERE;
				for (int i = 0; i < mesh.getFaceCount(); i++)
				{
					if (isCape[mesh.corners[0][i]] && isCape[mesh.corners[1][i]] && isCape[mesh.corners[2][i]])
					{
						cape = Math.max(cape, getDepth(mesh, i, x, y));
					}
				}
				float back = NOWHERE;
				for (int i = 0; i < armour.getFaceCount() && cape != NOWHERE; i++)
				{
					back = Math.max(back, getDepth(armour, i, x, y));
				}
				if (back != NOWHERE)
				{
					needed.add(back + CAPE_SPACE - cape);
				}
			}
		}
		Collections.sort(needed);
		return needed.isEmpty() ? 0 : Math.max(0, Math.min(FURTHEST_BACK, needed.get((int) ((needed.size() - 1) * MOST))));
	}

	/** @return how far backwards a face is at this place, or NOWHERE if it isn't there */
	private static float getDepth(Mesh mesh, int face, float x, float y)
	{
		int a = mesh.corners[0][face];
		int b = mesh.corners[1][face];
		int c = mesh.corners[2][face];
		float[] xs = mesh.points[0];
		float[] ys = mesh.points[1];
		float size = (ys[b] - ys[c]) * (xs[a] - xs[c]) + (xs[c] - xs[b]) * (ys[a] - ys[c]);
		if (size == 0)
		{
			return NOWHERE;
		}
		float first = ((ys[b] - ys[c]) * (x - xs[c]) + (xs[c] - xs[b]) * (y - ys[c])) / size;
		float second = ((ys[c] - ys[a]) * (x - xs[c]) + (xs[a] - xs[c]) * (y - ys[c])) / size;
		float third = 1 - first - second;
		return first < 0 || second < 0 || third < 0 ? NOWHERE
			: first * mesh.points[2][a] + second * mesh.points[2][b] + third * mesh.points[2][c];
	}

	/**
	 * @param mesh the player without what's swapped for something else
	 * @param withoutAmulet the same without their amulet
	 * @param top what's over their upper body
	 * @return how far backwards every point of the player goes, which is less than 0 for an amulet that comes forward and 0
	 * for everything that isn't one
	 */
	static float[] forAmulet(Mesh mesh, Mesh withoutAmulet, Mesh top)
	{
		int count = mesh.getPointCount();
		boolean[] isAmulet = findOnly(mesh, withoutAmulet);
		float middle = getMiddle(top);
		boolean[] isFront = new boolean[count];
		float[] needed = new float[count];
		for (int i = 0; i < count; i++)
		{
			// the rest of the chain goes around the neck, so that stays there
			isFront[i] = mesh.points[2][i] < middle && isAmulet[i];
			needed[i] = isFront[i] ? measure(mesh, i, top) : 0;
		}

		float[] shifts = new float[count];
		for (int i = 0; i < count; i++)
		{
			for (int j = 0; j < count && isFront[i]; j++)
			{
				boolean near = isFront[j] && Math.hypot(mesh.points[0][i] - mesh.points[0][j],
					mesh.points[1][i] - mesh.points[1][j]) <= TOGETHER;
				shifts[i] = near ? Math.min(shifts[i], -needed[j]) : shifts[i];
			}
		}
		return shifts;
	}

	private static float getMiddle(Mesh mesh)
	{
		float front = Float.MAX_VALUE;
		float back = -Float.MAX_VALUE;
		for (float z : mesh.points[2])
		{
			front = Math.min(front, z);
			back = Math.max(back, z);
		}
		return (front + back) / 2;
	}

	/** @return how far forward a point has to go */
	private static float measure(Mesh mesh, int point, Mesh top)
	{
		float front = Float.MAX_VALUE;
		for (float[] around : AROUND)
		{
			for (int i = 0; i < top.getFaceCount(); i++)
			{
				float depth = getDepth(top, i, mesh.points[0][point] + around[0], mesh.points[1][point] + around[1]);
				front = depth == NOWHERE ? front : Math.min(front, depth);
			}
		}
		float distance = mesh.points[2][point] - front + AMULET_SPACE;
		return distance <= 0 || distance > FURTHEST_FORWARD ? 0 : distance;
	}

	/**
	 * @param without the same player without something
	 * @return which points belong to that
	 */
	private static boolean[] findOnly(Mesh mesh, Mesh without)
	{
		Set<List<Float>> others = new HashSet<>();
		for (int i = 0; i < without.getPointCount(); i++)
		{
			others.add(Skeleton.getPoint(without.points, i));
		}
		boolean[] only = new boolean[mesh.getPointCount()];
		for (int i = 0; i < only.length; i++)
		{
			only[i] = !others.contains(Skeleton.getPoint(mesh.points, i));
		}
		return only;
	}
}
