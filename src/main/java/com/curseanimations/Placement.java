package com.curseanimations;

/**
 * Where a body part is, compared with the player's resting model: turned and moved as one piece.
 */
final class Placement
{
	static final Placement AT_REST = new Placement(new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

	/** Three rows, one per axis: how much of x, y and z to take, and how far to move. */
	private final float[] m;

	private Placement(float[] m)
	{
		this.m = m;
	}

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

	/**
	 * @return where a point of the resting model ends up
	 */
	float[] apply(float x, float y, float z)
	{
		return new float[]{
			m[0] * x + m[1] * y + m[2] * z + m[3],
			m[4] * x + m[5] * y + m[6] * z + m[7],
			m[8] * x + m[9] * y + m[10] * z + m[11]
		};
	}

	float[] apply(float[] point)
	{
		return apply(point[0], point[1], point[2]);
	}
}
