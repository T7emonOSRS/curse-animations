package com.curseanimations;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * Where a body part is, compared with the player's resting model: turned and moved as one piece.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class Placement
{
	static final Placement AT_REST = new Placement(new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

	private static final int STEPS = 18;
	private static final double UPSIDE_DOWN = 0.01;
	/** In radians. */
	private static final double CLOSE_ENOUGH = 0.0005;
	/** Some teleports squash the player. Anything above this is only a joint that bends. */
	private static final float SQUASHED = 0.85f;

	/** Three rows, one per axis: how much of x, y and z to take, and how far to move. */
	private final float[] m;

	Placement move(float x, float y, float z)
	{
		return then(1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z);
	}

	/**
	 * Turns around a joint. All three are in degrees.
	 *
	 * @param lean forwards for what's above the joint, backwards for what hangs below it
	 * @param tilt sideways, towards the player's right for what hangs below the joint
	 * @param twist around the vertical axis
	 */
	Placement turn(float[] joint, float lean, float tilt, float twist)
	{
		float sl = (float) Math.sin(Math.toRadians(lean));
		float cl = (float) Math.cos(Math.toRadians(lean));
		float st = (float) Math.sin(Math.toRadians(tilt));
		float ct = (float) Math.cos(Math.toRadians(tilt));
		float sw = (float) Math.sin(Math.toRadians(twist));
		float cw = (float) Math.cos(Math.toRadians(twist));
		// twist first, then tilt, then lean
		return move(joint[0], joint[1], joint[2])
			.then(1, 0, 0, 0, 0, cl, -sl, 0, 0, sl, cl, 0)
			.then(ct, -st, 0, 0, st, ct, 0, 0, 0, 0, 1, 0)
			.then(cw, 0, sw, 0, 0, 1, 0, 0, -sw, 0, cw, 0)
			.move(-joint[0], -joint[1], -joint[2]);
	}

	/**
	 * Turns around a joint the way the game does in its animations: around the z axis first, then x, then y.
	 *
	 * @param angles in radians
	 */
	Placement turn(float[] joint, float[] angles)
	{
		float sx = (float) Math.sin(angles[0]);
		float cx = (float) Math.cos(angles[0]);
		float sy = (float) Math.sin(angles[1]);
		float cy = (float) Math.cos(angles[1]);
		float sz = (float) Math.sin(angles[2]);
		float cz = (float) Math.cos(angles[2]);
		return move(joint[0], joint[1], joint[2])
			.then(cy, 0, sy, 0, 0, 1, 0, 0, -sy, 0, cy, 0)
			.then(1, 0, 0, 0, 0, cx, -sx, 0, 0, sx, cx, 0)
			.then(cz, sz, 0, 0, -sz, cz, 0, 0, 0, 0, 1, 0)
			.move(-joint[0], -joint[1], -joint[2]);
	}

	/**
	 * Makes something larger or smaller, from the inside out.
	 *
	 * @param middle what stays where it is
	 */
	Placement stretch(float[] middle, float[] size)
	{
		return move(middle[0], middle[1], middle[2])
			.then(size[0], 0, 0, 0, 0, size[1], 0, 0, 0, 0, size[2], 0)
			.move(-middle[0], -middle[1], -middle[2]);
	}

	/** @param progress 0 for this one, 1 for the other one or something in between */
	Placement towards(Placement other, float progress)
	{
		float[] between = new float[m.length];
		for (int i = 0; i < m.length; i++)
		{
			between[i] = m[i] + (other.m[i] - m[i]) * progress;
		}
		return new Placement(between);
	}

	private Placement scale(float size)
	{
		return then(size, 0, 0, 0, 0, size, 0, 0, 0, 0, size, 0);
	}

	/** @return this placement of something that has already been moved by the other one */
	Placement after(Placement other)
	{
		return then(other.m);
	}

	/**
	 * Works out how a body part has moved, from where its points were to where they are now. It doesn't matter if some
	 * of them moved a bit differently.
	 *
	 * @param from the x, y and z of every point
	 * @param to the same points, now
	 */
	static Placement between(float[][] from, float[][] to)
	{
		float[] start = average(from);
		float[] end = average(to);
		// how much each axis of the points now goes along with each axis of the points before
		double[][] shared = new double[3][3];
		for (int i = 0; i < from.length; i++)
		{
			for (int row = 0; row < 3; row++)
			{
				for (int col = 0; col < 3; col++)
				{
					shared[row][col] += (to[i][row] - end[row]) * (from[i][col] - start[col]);
				}
			}
		}

		Placement turn = findTurn(shared);
		double size = Math.sqrt(getSpread(to, end) / Math.max(1, getSpread(from, start)));
		if (size < SQUASHED)
		{
			turn = turn.scale((float) size);
		}
		return AT_REST.move(end[0], end[1], end[2]).after(turn).move(-start[0], -start[1], -start[2]);
	}

	/**
	 * Finds the turn that fits best. This is Horn's method: the four numbers of a quaternion are the direction in which
	 * a certain table stretches things the most.
	 */
	private static Placement findTurn(double[][] s)
	{
		double[][] table = {
			{s[0][0] + s[1][1] + s[2][2], s[2][1] - s[1][2], s[0][2] - s[2][0], s[1][0] - s[0][1]},
			{s[2][1] - s[1][2], s[0][0] - s[1][1] - s[2][2], s[0][1] + s[1][0], s[2][0] + s[0][2]},
			{s[0][2] - s[2][0], s[0][1] + s[1][0], s[1][1] - s[0][0] - s[2][2], s[1][2] + s[2][1]},
			{s[1][0] - s[0][1], s[2][0] + s[0][2], s[1][2] + s[2][1], s[2][2] - s[0][0] - s[1][1]}
		};
		double most = 1;
		for (double[] row : table)
		{
			most = Math.max(most, Math.abs(row[0]) + Math.abs(row[1]) + Math.abs(row[2]) + Math.abs(row[3]));
		}
		for (int i = 0; i < 4; i++)
		{
			table[i][i] += most; // so that it never turns anything around
		}
		// doing it twice, then twice that and so on leaves only that one direction
		for (int step = 0; step < STEPS; step++)
		{
			table = twice(table);
		}

		int best = 0; // if there's more than one that fits, this is the smallest turn
		for (int i = 1; i < 4; i++)
		{
			best = table[best][best] < UPSIDE_DOWN && table[i][i] > table[best][best] ? i : best;
		}
		double[] q = table[best];
		double length = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);
		double half = Math.sqrt(q[1] * q[1] + q[2] * q[2] + q[3] * q[3]) / length;
		return half < CLOSE_ENOUGH ? AT_REST : around(
			q[1] / length / half, q[2] / length / half, q[3] / length / half, 2 * Math.atan2(half, q[0] / length));
	}

	/** @return the table for doing something two times, with everything made smaller so that the numbers don't explode */
	private static double[][] twice(double[][] table)
	{
		double[][] result = new double[4][4];
		double sum = 0;
		for (int row = 0; row < 4; row++)
		{
			for (int col = 0; col < 4; col++)
			{
				for (int i = 0; i < 4; i++)
				{
					result[row][col] += table[row][i] * table[i][col];
				}
			}
			sum += result[row][row];
		}
		for (double[] row : result)
		{
			for (int col = 0; col < 4; col++)
			{
				row[col] /= sum;
			}
		}
		return result;
	}

	private static double getSpread(float[][] points, float[] middle)
	{
		double spread = 0;
		for (float[] point : points)
		{
			for (int axis = 0; axis < 3; axis++)
			{
				spread += (point[axis] - middle[axis]) * (point[axis] - middle[axis]);
			}
		}
		return spread;
	}

	private static float[] average(float[][] points)
	{
		float[] sum = new float[3];
		for (float[] point : points)
		{
			for (int axis = 0; axis < 3; axis++)
			{
				sum[axis] += point[axis] / points.length;
			}
		}
		return sum;
	}

	/** Turns around any line through the origin. */
	private static Placement around(double x, double y, double z, double angle)
	{
		double s = Math.sin(angle);
		double c = Math.cos(angle);
		double r = 1 - c;
		return new Placement(new float[]{
			(float) (x * x * r + c), (float) (x * y * r - z * s), (float) (x * z * r + y * s), 0,
			(float) (y * x * r + z * s), (float) (y * y * r + c), (float) (y * z * r - x * s), 0,
			(float) (z * x * r - y * s), (float) (z * y * r + x * s), (float) (z * z * r + c), 0
		});
	}

	private Placement then(float... n)
	{
		float[] r = new float[12];
		for (int row = 0; row < 12; row += 4)
		{
			for (int col = 0; col < 4; col++)
			{
				r[row + col] = m[row] * n[col] + m[row + 1] * n[4 + col] + m[row + 2] * n[8 + col];
			}
			r[row + 3] += m[row + 3];
		}
		return new Placement(r);
	}

	/** @return where a point of the resting model ends up */
	float[] apply(float x, float y, float z)
	{
		return new float[]{
			m[0] * x + m[1] * y + m[2] * z + m[3],
			m[4] * x + m[5] * y + m[6] * z + m[7],
			m[8] * x + m[9] * y + m[10] * z + m[11]
		};
	}

	/** @param points the x, y and z of some points. This changes them. */
	void move(float[][] points)
	{
		for (int i = 0; i < points[0].length; i++)
		{
			float[] point = apply(points[0][i], points[1][i], points[2][i]);
			for (int axis = 0; axis < point.length; axis++)
			{
				points[axis][i] = point[axis];
			}
		}
	}

	/** @return what puts everything back to where it was before this. Only for placements without squashing. */
	Placement undo()
	{
		return new Placement(new float[]{m[0], m[4], m[8], 0, m[1], m[5], m[9], 0, m[2], m[6], m[10], 0})
			.move(-m[3], -m[7], -m[11]);
	}

	float[] apply(float[] point)
	{
		return apply(point[0], point[1], point[2]);
	}
}
