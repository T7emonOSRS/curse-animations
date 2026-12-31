package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The body that the game had in 2012, with old gear on it. Old animations need this to know where the joints are, and
 * which points go along with what.
 */
class OldBody
{
	/** Not part of anything. */
	static final int NO_LABEL = -1;
	/** One more than the highest one. */
	private static final int LABEL_COUNT = 256;
	private static final int SHIELD_LABEL = 161;
	private static final int WEAPON_LABEL = 50;
	/** Cloth that hangs down in front of the legs. */
	private static final Set<Integer> LOOSE_LABELS = Set.of(7, 99, 240);
	/** Which labels belong to which body part. Weapons have their own. */
	private static final Map<Part, int[]> LABELS = new EnumMap<>(Part.class);
	private static final Part[] PARTS = new Part[LABEL_COUNT];

	static
	{
		LABELS.put(Part.BODY, new int[]{2, 4, 5, 6, 8, 10, 11, 29, 30, 49, 58, 59, 60, 69, 86, 91, 92, 93, 94});
		LABELS.put(Part.HEAD, new int[]{1, 3});
		LABELS.put(Part.CAPE, new int[]{9, 12, 13, 14, 15, 16});
		LABELS.put(Part.LEFT_ARM, new int[]{23, 24, 25, 26});
		LABELS.put(Part.LEFT_FOREARM, new int[]{22, 28, 68, 194, 195, 204});
		LABELS.put(Part.SHIELD, new int[]{SHIELD_LABEL});
		LABELS.put(Part.RIGHT_ARM, new int[]{17, 18, 20, 21});
		LABELS.put(Part.RIGHT_FOREARM, new int[]{19, 27, 67, 196, 207, 209});
		LABELS.put(Part.HIPS, new int[]{41, 74, 79, 7, 99, 240});
		LABELS.put(Part.LEFT_THIGH, new int[]{35, 39, 40, 43, 57, 81, 167});
		LABELS.put(Part.LEFT_SHIN, new int[]{36, 37, 38, 76, 82});
		LABELS.put(Part.LEFT_FOOT, new int[]{46, 47});
		LABELS.put(Part.RIGHT_THIGH, new int[]{34, 42, 44, 80, 166});
		LABELS.put(Part.RIGHT_SHIN, new int[]{31, 32, 33, 77, 83});
		LABELS.put(Part.RIGHT_FOOT, new int[]{45, 48});
		LABELS.put(Part.FLOOR, new int[]{0});
		LABELS.forEach((part, labels) -> Arrays.stream(labels).forEach(label -> PARTS[label] = part));
	}

	/** The points of every body part: x, y, z and the label. */
	private final Map<Part, List<float[]>> points = new EnumMap<>(Part.class);
	/** How many points have each label, and the middle of those. */
	private final int[] counts = new int[LABEL_COUNT];
	private final float[][] middles = new float[LABEL_COUNT][3];

	/** @return which body part a label belongs to, if it's not part of a weapon */
	static Part getPart(int label)
	{
		return label == NO_LABEL || PARTS[label] == null ? Part.BODY : PARTS[label];
	}

	/** @return whether it's cloth that hangs down in front of the legs, and moves by itself */
	static boolean isLoose(int label)
	{
		return LOOSE_LABELS.contains(label);
	}

	/** Adds some more points of this body, or of something that it wears or holds. */
	void add(float[][] points, int[] labels, Part[] parts)
	{
		for (int i = 0; i < labels.length; i++)
		{
			if (labels[i] != NO_LABEL)
			{
				add(new float[]{points[0][i], points[1][i], points[2][i]}, labels[i], parts[i]);
			}
		}
	}

	/** Adds a weapon that was made for a man. */
	void addWeapon(OldModel model, Build build)
	{
		for (int i = 0; i < model.getPointCount(); i++)
		{
			float[] point = {model.points[0][i], model.points[1][i], model.points[2][i]};
			if (model.labels[i] != NO_LABEL)
			{
				add(build == Build.MALE ? point : OldGear.toWoman(Part.WEAPON, point), model.labels[i], Part.WEAPON);
			}
		}
	}

	/** Adds a point of a weapon that wasn't there in 2012. All old weapons that don't bend have the same label. */
	void addWeapon(float[] point, boolean inLeftHand)
	{
		add(point, inLeftHand ? SHIELD_LABEL : WEAPON_LABEL, Part.WEAPON);
	}

	/** Adds a point of the player's own shield. All old shields have the same label. */
	void addShield(float[] point)
	{
		add(point, SHIELD_LABEL, Part.SHIELD);
	}

	private void add(float[] point, int label, Part part)
	{
		counts[label]++;
		for (int axis = 0; axis < point.length; axis++)
		{
			middles[label][axis] += (point[axis] - middles[label][axis]) / counts[label];
		}
		points.computeIfAbsent(part, p -> new ArrayList<>()).add(new float[]{point[0], point[1], point[2], label});
	}

	/**
	 * @param point somewhere on this body, or on something that the player wears now
	 * @return which label goes with it: that of the nearest point of the same body part
	 */
	int findLabel(Part part, float[] point)
	{
		int label = NO_LABEL;
		float nearest = Float.MAX_VALUE;
		for (float[] other : points.getOrDefault(part, List.of()))
		{
			float x = other[0] - point[0];
			float y = other[1] - point[1];
			float z = other[2] - point[2];
			float distance = x * x + y * y + z * z;
			if (distance < nearest)
			{
				nearest = distance;
				label = (int) other[3];
			}
		}
		return label;
	}

	/**
	 * Works out where everything goes at some moment of an old animation.
	 *
	 * @return a placement for every label
	 */
	Placement[] pose(List<OldAnimation.Step> steps)
	{
		Placement[] places = new Placement[LABEL_COUNT];
		Arrays.fill(places, Placement.AT_REST);
		float[] joint = new float[3];
		for (OldAnimation.Step step : steps)
		{
			if (step.type == OldAnimation.JOINT)
			{
				joint = getMiddle(step.labels, places);
				for (int axis = 0; axis < joint.length; axis++)
				{
					joint[axis] += step.amount[axis];
				}
				continue;
			}

			Placement change = getChange(step, joint);
			// most labels have been in the same place so far, so there's no need to work that out for each of them
			Map<Placement, Placement> changed = new IdentityHashMap<>();
			for (int label : step.labels)
			{
				places[label] = changed.computeIfAbsent(places[label], change::after);
			}
		}
		return places;
	}

	private static Placement getChange(OldAnimation.Step step, float[] joint)
	{
		switch (step.type)
		{
			case OldAnimation.MOVE:
				return Placement.AT_REST.move(step.amount[0], step.amount[1], step.amount[2]);
			case OldAnimation.TURN:
				return Placement.AT_REST.turn(joint, step.amount);
			case OldAnimation.STRETCH:
				return Placement.AT_REST.stretch(joint, step.amount);
			default:
				return Placement.AT_REST;
		}
	}

	/**
	 * @param places where everything is now
	 * @return the middle of everything with these labels
	 */
	private float[] getMiddle(int[] labels, Placement[] places)
	{
		float[] sum = new float[3];
		int count = 0;
		for (int label : labels)
		{
			if (counts[label] > 0)
			{
				float[] middle = places[label].apply(middles[label]);
				for (int axis = 0; axis < sum.length; axis++)
				{
					sum[axis] += middle[axis] * counts[label];
				}
				count += counts[label];
			}
		}
		return count == 0 ? sum : new float[]{sum[0] / count, sum[1] / count, sum[2] / count};
	}
}
