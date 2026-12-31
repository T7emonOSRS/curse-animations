package com.curseanimations;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * How the player stands at one moment. Distances are in model units (a player is about 200 tall), angles in degrees.
 */
class Pose
{
	/** What can be set. If both arms move, they do the same. */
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
		BODY, HEAD, CAPE, LEFT_ARM, LEFT_FOREARM, SHIELD, RIGHT_ARM, RIGHT_FOREARM, WEAPON,
		HIPS, LEFT_THIGH, LEFT_SHIN, LEFT_FOOT, RIGHT_THIGH, RIGHT_SHIN, RIGHT_FOOT,
		/** Something between the feet that never moves. */
		FLOOR;

		boolean isUpperBody()
		{
			return ordinal() < HIPS.ordinal();
		}

		boolean isOnTheLeft()
		{
			return this == SHIELD || name().startsWith("LEFT");
		}

		/** @return the part that this one hangs on to, or null for the body itself */
		@Nullable
		Part getParent()
		{
			switch (this)
			{
				case BODY:
				case FLOOR:
					return null;
				case LEFT_FOREARM:
					return LEFT_ARM;
				case RIGHT_FOREARM:
					return RIGHT_ARM;
				case SHIELD:
					return LEFT_FOREARM;
				case WEAPON:
					return RIGHT_FOREARM;
				case LEFT_THIGH:
				case RIGHT_THIGH:
					return HIPS;
				case LEFT_SHIN:
					return LEFT_THIGH;
				case RIGHT_SHIN:
					return RIGHT_THIGH;
				case LEFT_FOOT:
					return LEFT_SHIN;
				case RIGHT_FOOT:
					return RIGHT_SHIN;
				default:
					return BODY;
			}
		}
	}

	/** Where a cape folds, so that it keeps hanging down when the player leans. */
	private static final float[] CAPE_FOLD = {0, -113, 17};
	private static final float[] FOOT = {10, -1, 1};
	private static final float[] TOES = {10, -1, -13};

	private static final int LEFT = Joints.LEFT;
	private static final int RIGHT = Joints.RIGHT;

	/** Where to put each part. If a part isn't in here, it stays the way the game has it. */
	private final Map<Part, Placement> placements = new EnumMap<>(Part.class);
	/** The parts that are moved from where the game has them now, instead of from the resting model. */
	private final Set<Part> alreadyPosed = EnumSet.noneOf(Part.class);
	@Getter
	private float[] leftFist;
	@Getter
	private float[] rightFist;

	private Pose()
	{
	}

	/**
	 * For a movement of the whole body, with nothing in the player's hands.
	 *
	 * @param settings the value of every {@link Setting}
	 * @param walking how much to follow the hips of the walking player instead, from 0 to 1
	 * @param walkingHips how far those are from where they are in the resting model
	 */
	static Pose emptyHanded(float[] settings, Joints joints, float walking, float[] walkingHips)
	{
		Pose pose = new Pose();
		Placement body = pose.body(settings, joints, walking, walkingHips);
		pose.leftFist = pose.arm(settings, joints, LEFT, body, Part.LEFT_ARM, Part.LEFT_FOREARM);
		pose.rightFist = pose.arm(settings, joints, RIGHT, body, Part.RIGHT_ARM, Part.RIGHT_FOREARM);
		return pose;
	}

	/**
	 * For a movement of only the left arm, with the shield if there is one. The rest of the upper body turns along with
	 * it, but otherwise carries on with what it was doing.
	 *
	 * @param body where the game has the upper body now, compared with the resting model
	 */
	static Pose leftArm(float[] settings, Joints joints, Placement body)
	{
		Pose pose = new Pose();
		Placement turn = Placement.AT_REST.turn(body.apply(joints.waist), 0, 0, get(settings, Setting.TWIST));
		pose.alreadyPosed.addAll(
			EnumSet.of(Part.BODY, Part.HEAD, Part.CAPE, Part.RIGHT_ARM, Part.RIGHT_FOREARM, Part.WEAPON));
		pose.alreadyPosed.forEach(part -> pose.placements.put(part, turn));
		pose.placements.put(Part.HEAD, turn.turn(body.apply(joints.neck), 0, 0, get(settings, Setting.TURN)));
		pose.leftFist = pose.arm(settings, joints, LEFT, turn.after(body), Part.LEFT_ARM, Part.LEFT_FOREARM);
		pose.placements.put(Part.SHIELD, pose.placements.get(Part.LEFT_FOREARM));
		return pose;
	}

	/**
	 * Everything but the arms.
	 *
	 * @return where the upper body is
	 */
	private Placement body(float[] settings, Joints joints, float walking, float[] walkingHips)
	{
		Placement hips = Placement.AT_REST.move(
			walkingHips[0] * walking,
			walkingHips[1] * walking + get(settings, Setting.CROUCH) * (1 - walking),
			walkingHips[2] * walking - get(settings, Setting.THRUST) * (1 - walking));
		float lean = get(settings, Setting.LEAN);
		Placement body = hips.turn(joints.waist, lean, 0, get(settings, Setting.TWIST));
		placements.put(Part.HIPS, hips);
		placements.put(Part.BODY, body);
		placements.put(Part.HEAD, body.turn(joints.neck, get(settings, Setting.NOD), 0, get(settings, Setting.TURN)));
		placements.put(Part.CAPE, body.turn(CAPE_FOLD, 8 + walking * 20 - lean, 0, 0));

		// where the feet are when standing still: one in front, both pointing outwards
		leg(joints, LEFT, Part.LEFT_THIGH, Part.LEFT_SHIN, Part.LEFT_FOOT, Placement.AT_REST
			.move(2, 0, 26)
			.turn(mirror(FOOT, LEFT), 0, 0, -10)
			.turn(mirror(TOES, LEFT), get(settings, Setting.LEFT_HEEL), 0, 0));
		leg(joints, RIGHT, Part.RIGHT_THIGH, Part.RIGHT_SHIN, Part.RIGHT_FOOT, Placement.AT_REST
			.move(-11, 0, -11)
			.turn(mirror(FOOT, RIGHT), 0, 0, 16)
			.turn(mirror(TOES, RIGHT), get(settings, Setting.RIGHT_HEEL), 0, 0));
		return body;
	}

	private float[] arm(float[] settings, Joints joints, int side, Placement body, Part arm, Part forearm)
	{
		float swing = get(settings, Setting.SWING);
		float shrug = Math.max(0, swing - 60) / 15; // raising your arms lifts your shoulders
		Placement upper = body.move(0, -shrug, 0).turn(mirror(joints.shoulder, side),
			-swing, -side * get(settings, Setting.OUT), side * get(settings, Setting.INWARD));
		Placement lower = upper.turn(mirror(joints.elbow, side), -get(settings, Setting.ELBOW), 0, 0);
		placements.put(arm, upper);
		placements.put(forearm, lower);
		return lower.apply(mirror(joints.fist, side));
	}

	/** Bends the hip and knee so that the leg reaches the foot. */
	private void leg(Joints joints, int side, Part thighPart, Part shinPart, Part footPart, Placement foot)
	{
		float[] hip = mirror(joints.hip, side);
		float[] knee = mirror(joints.knee, side);
		float[] ankle = mirror(joints.ankle, side);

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

	/**
	 * @param rest where a point of this part is in the resting model
	 * @param now where the game has it now
	 * @return where it should be
	 */
	float[] place(Part part, float[] rest, float[] now)
	{
		Placement placement = placements.get(part);
		if (placement == null)
		{
			return now;
		}
		return placement.apply(alreadyPosed.contains(part) ? now : rest);
	}

	/** @return how far the waist is from where it is in the resting model */
	float[] getWaistShift(Joints joints)
	{
		float[] waist = placements.get(Part.HIPS).apply(joints.waist);
		return new float[]{waist[0] - joints.waist[0], waist[1] - joints.waist[1], waist[2] - joints.waist[2]};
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
