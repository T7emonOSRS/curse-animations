package com.curseanimations;

import com.curseanimations.Pose.Part;
import lombok.RequiredArgsConstructor;

/**
 * Where the joints of a body are in its resting model. Up is negative, forwards is negative, and the left is positive.
 * Anything that comes in pairs is on the left here.
 */
@RequiredArgsConstructor
class Joints
{
	static final int LEFT = 1;
	static final int RIGHT = -1;
	private static final int MIDDLE = 0;

	/** The top of the head. */
	final float[] top;
	final float[] neck;
	final float[] waist;
	final float[] shoulder;
	final float[] elbow;
	final float[] fist;
	final float[] hip;
	final float[] knee;
	final float[] ankle;

	/**
	 * @param part what the point belongs to
	 * @param point somewhere on this body
	 * @return the same spot on another body
	 */
	float[] fit(Part part, float[] point, Joints other)
	{
		int side = part.isOnTheLeft() ? LEFT : RIGHT;
		switch (part)
		{
			case HEAD:
				return fit(point, neck, top, other.neck, other.top, MIDDLE);
			case LEFT_ARM:
			case RIGHT_ARM:
				return fit(point, shoulder, elbow, other.shoulder, other.elbow, side);
			case LEFT_FOREARM:
			case RIGHT_FOREARM:
				return fit(point, elbow, fist, other.elbow, other.fist, side);
			case SHIELD:
			case WEAPON:
				return shift(point, fist, other.fist, side);
			case HIPS:
				return fit(point, waist, hip, other.waist, other.hip, MIDDLE);
			case LEFT_THIGH:
			case RIGHT_THIGH:
				return fit(point, hip, knee, other.hip, other.knee, side);
			case LEFT_SHIN:
			case RIGHT_SHIN:
				return fit(point, knee, ankle, other.knee, other.ankle, side);
			case LEFT_FOOT:
			case RIGHT_FOOT:
				return shift(point, ankle, other.ankle, side);
			case FLOOR:
				return shift(point, ankle, other.ankle, MIDDLE);
			default:
				return fit(point, waist, neck, other.waist, other.neck, MIDDLE);
		}
	}

	/** For a part between two joints. What's further along than the second one keeps going the same way. */
	private static float[] fit(float[] point, float[] from, float[] to, float[] newFrom, float[] newTo, int side)
	{
		float along = (point[1] - from[1]) / (to[1] - from[1]);
		float between = Math.max(0, Math.min(1, along));
		float x = newFrom[0] - from[0] + (newTo[0] - to[0] - newFrom[0] + from[0]) * between;
		float z = newFrom[2] - from[2] + (newTo[2] - to[2] - newFrom[2] + from[2]) * between;
		return new float[]{point[0] + x * side, newFrom[1] + (newTo[1] - newFrom[1]) * along, point[2] + z};
	}

	private static float[] shift(float[] point, float[] from, float[] to, int side)
	{
		return new float[]{point[0] + (to[0] - from[0]) * side, point[1] + to[1] - from[1], point[2] + to[2] - from[2]};
	}
}
