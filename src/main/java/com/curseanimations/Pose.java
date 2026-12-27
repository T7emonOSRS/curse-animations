package com.curseanimations;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the player stands at one moment. Distances are in model units (a player is about 200 tall), angles in degrees.
 */
class Pose
{
	/** What can be set. Both arms do the same, but the legs don't. */
	enum Setting
	{
		/** How far the hips drop. The knees bend by themselves. */
		CROUCH,
		/** How far the hips move forwards. */
		THRUST,
		/** Upper body, forwards. */
		LEAN,
		/** Upper body, to the right. */
		TWIST,
		/** Head, forwards, on top of LEAN. */
		NOD,
		/** Head, to the right, on top of TWIST. */
		TURN,
		/** Upper arms, forwards: 0 hangs down, 180 points straight up. */
		SWING,
		/** Upper arms, away from the body. */
		OUT,
		/** Turns the arms so that bent elbows bring the fists together. */
		INWARD,
		/** 0 is a straight arm. */
		ELBOW,
		/** How far the left foot is behind. The right foot stays where it is. */
		STEP_BACK,
		/** How far the left foot is off the ground while it steps. */
		STEP_UP,
		/** How far the heels are lifted, turning on the toes. */
		LEFT_HEEL,
		RIGHT_HEEL,
		/** How strong the electricity between the fists is. */
		CHARGE,
		/** How hard the player trembles. */
		TREMBLE;

		static final int COUNT = values().length;
	}

	/** Parts of the body that move as one piece. */
	enum Part
	{
		BODY, HEAD, CAPE, LEFT_ARM, LEFT_FOREARM, RIGHT_ARM, RIGHT_FOREARM,
		HIPS, LEFT_THIGH, LEFT_SHIN, LEFT_FOOT, RIGHT_THIGH, RIGHT_SHIN, RIGHT_FOOT;

		boolean isUpperBody()
		{
			return ordinal() < HIPS.ordinal();
		}
	}

	/** Where the joints are in the resting model. Up is negative, forwards is negative, and the left is positive. */
	enum Build
	{
		MALE(new float[]{0, -167, -3}, new float[]{0, -110, 0}, new float[]{24, -153, 0}, new float[]{27, -131, 1},
			new float[]{31, -96, 1}, new float[]{10, -94, 0}, new float[]{9, -53, -1}, new float[]{10, -9, 2}),
		FEMALE(new float[]{0, -166, 1}, new float[]{0, -117, -1}, new float[]{21, -148, 1}, new float[]{22, -127, 2},
			new float[]{26, -92, 1}, new float[]{9, -99, 1}, new float[]{8, -52, -1}, new float[]{8, -9, 2});

		private final float[] neck;
		private final float[] waist;
		private final float[] shoulder;
		private final float[] elbow;
		private final float[] fist;
		private final float[] hip;
		private final float[] knee;
		private final float[] ankle;

		Build(float[] neck, float[] waist, float[] shoulder, float[] elbow, float[] fist, float[] hip, float[] knee, float[] ankle)
		{
			this.neck = neck;
			this.waist = waist;
			this.shoulder = shoulder;
			this.elbow = elbow;
			this.fist = fist;
			this.hip = hip;
			this.knee = knee;
			this.ankle = ankle;
		}

		float getWaistHeight()
		{
			return waist[1];
		}
	}

	/** Where a cape folds, so that it keeps hanging down when the player leans. */
	private static final float[] CAPE_FOLD = {0, -113, 17};
	private static final float[] FOOT = {10, -1, 1};
	private static final float[] TOES = {10, -1, -13};

	private static final int LEFT = 1;
	private static final int RIGHT = -1;

	private final Map<Part, Placement> placements = new EnumMap<>(Part.class);
	private final float[] leftFist;
	private final float[] rightFist;

	/**
	 * @param settings the value of every {@link Setting}
	 * @param walking how much to follow the hips of the walking player instead, from 0 to 1
	 * @param walkingHips how far those are from where they are in the resting model
	 */
	Pose(float[] settings, Build build, float walking, float[] walkingHips)
	{
		Placement hips = Placement.AT_REST.move(
			walkingHips[0] * walking,
			walkingHips[1] * walking + get(settings, Setting.CROUCH) * (1 - walking),
			walkingHips[2] * walking - get(settings, Setting.THRUST) * (1 - walking));
		float lean = get(settings, Setting.LEAN);
		Placement body = hips.turn(build.waist, lean, 0, get(settings, Setting.TWIST));
		placements.put(Part.HIPS, hips);
		placements.put(Part.BODY, body);
		placements.put(Part.HEAD, body.turn(build.neck, get(settings, Setting.NOD), 0, get(settings, Setting.TURN)));
		placements.put(Part.CAPE, body.turn(CAPE_FOLD, 8 + walking * 20 - lean, 0, 0));

		leftFist = arm(settings, build, LEFT, Part.LEFT_ARM, Part.LEFT_FOREARM);
		rightFist = arm(settings, build, RIGHT, Part.RIGHT_ARM, Part.RIGHT_FOREARM);

		// where the feet are when standing still, apart from the step: one in front, both pointing outwards
		leg(build, LEFT, Part.LEFT_THIGH, Part.LEFT_SHIN, Part.LEFT_FOOT, Placement.AT_REST
			.move(2, -get(settings, Setting.STEP_UP), get(settings, Setting.STEP_BACK))
			.turn(mirror(FOOT, LEFT), 0, 0, -10)
			.turn(mirror(TOES, LEFT), get(settings, Setting.LEFT_HEEL), 0, 0));
		leg(build, RIGHT, Part.RIGHT_THIGH, Part.RIGHT_SHIN, Part.RIGHT_FOOT, Placement.AT_REST
			.move(-11, 0, -11)
			.turn(mirror(FOOT, RIGHT), 0, 0, 16)
			.turn(mirror(TOES, RIGHT), get(settings, Setting.RIGHT_HEEL), 0, 0));
	}

	private float[] arm(float[] settings, Build build, int side, Part arm, Part forearm)
	{
		float swing = get(settings, Setting.SWING);
		float shrug = Math.max(0, swing - 60) / 15; // raising your arms lifts your shoulders
		Placement upper = placements.get(Part.BODY).move(0, -shrug, 0).turn(mirror(build.shoulder, side),
			-swing, -side * get(settings, Setting.OUT), side * get(settings, Setting.INWARD));
		Placement lower = upper.turn(mirror(build.elbow, side), -get(settings, Setting.ELBOW), 0, 0);
		placements.put(arm, upper);
		placements.put(forearm, lower);
		return lower.apply(mirror(build.fist, side));
	}

	/**
	 * Bends the hip and knee so that the leg reaches the foot.
	 */
	private void leg(Build build, int side, Part thighPart, Part shinPart, Part footPart, Placement foot)
	{
		float[] hip = mirror(build.hip, side);
		float[] knee = mirror(build.knee, side);
		float[] ankle = mirror(build.ankle, side);

		Placement hips = placements.get(Part.HIPS);
		float[] from = hips.apply(hip);
		float[] to = foot.apply(ankle);
		float x = to[0] - from[0];
		float y = to[1] - from[1];
		float z = to[2] - from[2];

		// the knee angle at which hip and ankle are the right distance apart
		float sideways = ankle[0] - hip[0];
		float thigh = (float) Math.hypot(knee[1] - hip[1], knee[2] - hip[2]);
		float shin = (float) Math.hypot(ankle[1] - knee[1], ankle[2] - knee[2]);
		float reach = (float) Math.sqrt(Math.max(1, x * x + y * y + z * z - sideways * sideways));
		reach = Math.max(Math.abs(thigh - shin) + 1, Math.min(reach, (thigh + shin) * 0.999f));
		double inside = Math.acos((thigh * thigh + shin * shin - reach * reach) / (2 * thigh * shin));
		double atRest = Math.atan2(ankle[2] - knee[2], ankle[1] - knee[1]) - Math.atan2(knee[2] - hip[2], knee[1] - hip[1]);
		float bend = (float) Math.toDegrees(Math.PI - inside - atRest);

		// then swing the whole leg until the ankle is where it should be
		float[] bent = Placement.AT_REST.turn(knee, bend, 0, 0).apply(ankle);
		float down = (float) Math.sqrt(Math.max(1, x * x + y * y - sideways * sideways));
		float lean = (float) Math.toDegrees(Math.atan2(z, down) - Math.atan2(bent[2] - hip[2], bent[1] - hip[1]));
		float tilt = (float) Math.toDegrees(Math.atan2(y, x) - Math.atan2(down, sideways));

		Placement upper = hips.turn(hip, 0, tilt, 0).turn(hip, lean, 0, 0);
		placements.put(thighPart, upper);
		placements.put(shinPart, upper.turn(knee, bend, 0, 0));
		placements.put(footPart, foot);
	}

	Placement get(Part part)
	{
		return placements.get(part);
	}

	float[] getLeftFist()
	{
		return leftFist;
	}

	float[] getRightFist()
	{
		return rightFist;
	}

	static float get(float[] settings, Setting setting)
	{
		return settings[setting.ordinal()];
	}

	private static float[] mirror(float[] left, int side)
	{
		return new float[]{left[0] * side, left[1], left[2]};
	}
}
