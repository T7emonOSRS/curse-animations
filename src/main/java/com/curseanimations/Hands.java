package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Model;
import net.runelite.api.kit.KitType;

/**
 * Where the player's own model is in what the game shows. For a lot of animations, the game takes the weapon and shield
 * out of their hands, like for eating, or puts something else in them, like an axe or a spade.
 */
class Hands
{
	private static final int NONE = -1;
	/** How many faces of two things have to be the same, before they count as the same thing. */
	private static final float SAME = 0.9f;
	private static final int OPAQUE = 255;
	private static final int WEAPON = KitType.WEAPON.getIndex();
	private static final int SHIELD = KitType.SHIELD.getIndex();

	/** The player's own model at rest. */
	private final Skeleton skeleton;
	/** What the game shows, to recognise it by. */
	private final Mesh shown;
	/** For every face of the player's own model, which one that is in there, or -1 if it's out of sight. */
	private final int[] faces;
	/** The same for its points. */
	private final int[] points;
	private final boolean weapon;
	private final boolean shield;
	/** Whatever the game put in the player's hands, or null. */
	@Getter
	@Nullable
	private final Mesh other;
	/** Which faces of what the game shows are whatever it put in the player's hands. */
	@Getter
	private final int[] otherFaces;
	private final int[] otherPoints;
	/** The arm that holds that. */
	@Getter
	private final Part arm;

	private Hands(Skeleton skeleton, Mesh shown, int[] faces, int[] points, boolean weapon, boolean shield,
		int[] otherFaces, Model model)
	{
		this.skeleton = skeleton;
		this.shown = shown;
		this.faces = faces;
		this.points = points;
		this.weapon = weapon;
		this.shield = shield;
		this.otherFaces = otherFaces;
		this.otherPoints = Arrays.stream(otherFaces)
			.flatMap(face -> Arrays.stream(shown.getPoints(face))).distinct().toArray();
		this.other = otherFaces.length == 0 ? null : shown.pick(otherFaces, otherPoints);
		this.arm = other == null ? Part.RIGHT_FOREARM : findArm(model);
	}

	/**
	 * @param skeleton the player's own model at rest
	 * @param starts where the faces of each slot start in that
	 * @param model what the game shows
	 * @return null if that isn't the player in this
	 */
	@Nullable
	static Hands find(Skeleton skeleton, int[] starts, Model model)
	{
		Mesh own = skeleton.getMesh();
		Mesh shown = new Mesh(model);
		if (skeleton.fits(model))
		{
			return new Hands(skeleton, shown, IntStream.range(0, own.getFaceCount()).toArray(),
				IntStream.range(0, own.getPointCount()).toArray(), true, true, new int[0], model);
		}

		// everything else is still there, in the same order, so whatever is left over must be in the player's hands
		int weapons = starts[WEAPON + 1] - starts[WEAPON];
		int shields = starts[SHIELD + 1] - starts[SHIELD];
		int left = shown.getFaceCount() - (own.getFaceCount() - weapons - shields);
		if (left < 0)
		{
			return null;
		}
		int inWeapon = countInWeapon(own, starts, shown, left);
		int shieldStart = starts[SHIELD] - weapons + inWeapon;
		boolean weapon = inWeapon == weapons && isSame(own, starts[WEAPON], shown, starts[WEAPON], weapons);
		boolean shield = left - inWeapon == shields && isSame(own, starts[SHIELD], shown, shieldStart, shields);

		int[] faces = new int[own.getFaceCount()];
		for (int i = 0; i < faces.length; i++)
		{
			if (i < starts[WEAPON])
			{
				faces[i] = i;
			}
			else if (i < starts[WEAPON + 1])
			{
				faces[i] = weapon ? i : NONE;
			}
			else if (i < starts[SHIELD])
			{
				faces[i] = i - weapons + inWeapon;
			}
			else if (i < starts[SHIELD + 1])
			{
				faces[i] = shield ? i - starts[SHIELD] + shieldStart : NONE;
			}
			else
			{
				faces[i] = i - faces.length + shown.getFaceCount();
			}
		}
		int[] points = findPoints(own, shown, faces);
		int[] otherFaces = IntStream.concat(
			IntStream.range(starts[WEAPON], starts[WEAPON] + (weapon ? 0 : inWeapon)),
			IntStream.range(shieldStart, shieldStart + (shield ? 0 : left - inWeapon))).toArray();
		return points == null ? null : new Hands(skeleton, shown, faces, points, weapon,
			shield, otherFaces, model);
	}

	/**
	 * Whatever is on the player's upper body comes after the weapon and before the shield.
	 *
	 * @param left how many faces there are in both hands
	 * @return how many of those come before the upper body
	 */
	private static int countInWeapon(Mesh own, int[] starts, Mesh shown, int left)
	{
		int first = starts[WEAPON + 1];
		int best = 0;
		int most = -1;
		for (int count = 0; count <= left; count++)
		{
			int same = 0;
			for (int i = first; i < starts[SHIELD]; i++)
			{
				same += isSame(own, i, shown, starts[WEAPON] + count + i - first) ? 1 : 0;
			}
			if (same > most)
			{
				most = same;
				best = count;
			}
		}
		return best;
	}

	private static boolean isSame(Mesh a, int first, Mesh b, int second)
	{
		return a.colours[0][first] == b.colours[0][second]
			&& a.colours[1][first] == b.colours[1][second]
			&& a.colours[2][first] == b.colours[2][second];
	}

	/**
	 * @return whether these faces have the same colours, except for some where two things touch and the light is different
	 */
	private static boolean isSame(Mesh a, int first, Mesh b, int second, int count)
	{
		return IntStream.range(0, count).filter(i -> isSame(a, first + i, b, second + i)).count() >= SAME * count;
	}

	/** @return where each point went, or null if some of the faces are different */
	@Nullable
	private static int[] findPoints(Mesh own, Mesh shown, int[] faces)
	{
		int[] points = new int[own.getPointCount()];
		Arrays.fill(points, NONE);
		for (int i = 0; i < faces.length; i++)
		{
			int[] from = own.getPoints(i);
			int[] to = faces[i] == NONE ? from : shown.getPoints(faces[i]);
			if (from.length != to.length)
			{
				return null;
			}
			for (int j = 0; j < from.length && faces[i] != NONE; j++)
			{
				if (points[from[j]] != NONE && points[from[j]] != to[j])
				{
					return null;
				}
				points[from[j]] = to[j];
			}
		}
		return points;
	}

	/** It doesn't say much whether the game put something in the slot of the weapon or in that of the shield. */
	private Part findArm(Model model)
	{
		float[][] now = getPoints(model);
		float[][] held = getOtherPoints(model);
		float[] fist = skeleton.getJoints().fist;
		float[] left = skeleton.getPlace(Part.LEFT_FOREARM, now).apply(fist);
		float[] right = skeleton.getPlace(Part.RIGHT_FOREARM, now).apply(-fist[0], fist[1], fist[2]);
		return getDistance(held, left) < getDistance(held, right) ? Part.LEFT_FOREARM : Part.RIGHT_FOREARM;
	}

	private static double getDistance(float[][] points, float[] from)
	{
		double nearest = Double.MAX_VALUE;
		for (int i = 0; i < points[0].length; i++)
		{
			nearest = Math.min(nearest,
				Math.hypot(Math.hypot(points[0][i] - from[0], points[1][i] - from[1]), points[2][i] - from[2]));
		}
		return nearest;
	}

	/** @return whether this still goes for what the game shows now */
	boolean fits(Model model)
	{
		return shown.hasSameFaces(model) && shown.hasSameColours(model, otherFaces);
	}

	/** @return where all points of the player's own model are now, by axis */
	float[][] getPoints(Model model)
	{
		float[][] now = getOwn(model, points);
		// whatever is out of sight goes along with the arm that would have held it
		Map<Part, Placement> places = new EnumMap<>(Part.class);
		float[][] rest = skeleton.getMesh().points;
		for (int i = 0; i < points.length; i++)
		{
			Part parent = points[i] == NONE ? skeleton.getParts()[i].getParent() : null;
			if (parent != null)
			{
				float[] point = places.computeIfAbsent(parent, part -> skeleton.getPlace(part, now))
					.apply(rest[0][i], rest[1][i], rest[2][i]);
				for (int axis = 0; axis < point.length; axis++)
				{
					now[axis][i] = point[axis];
				}
			}
		}
		return now;
	}

	/** @return where the points of whatever the game put in the player's hands are now */
	float[][] getOtherPoints(Model model)
	{
		return getOwn(model, otherPoints);
	}

	private static float[][] getOwn(Model model, int[] which)
	{
		float[][] all = {model.getVerticesX(), model.getVerticesY(), model.getVerticesZ()};
		float[][] now = new float[all.length][which.length];
		for (int axis = 0; axis < all.length; axis++)
		{
			for (int i = 0; i < which.length; i++)
			{
				now[axis][i] = which[i] == NONE ? 0 : all[axis][which[i]];
			}
		}
		return now;
	}

	/**
	 * Some animations make the player see-through, for a teleport for example.
	 *
	 * @param transparencies how see-through the faces of what the game shows are now
	 * @param face a face of the player's own model
	 * @return how see-through that is now, from 0 to 255
	 */
	int getTransparency(byte[] transparencies, int face)
	{
		return (faces[face] == NONE ? skeleton.getMesh().transparencies[face] : transparencies[faces[face]]) & 0xFF;
	}

	/** @return how much of some faces of the player's own model has faded away, from 0 to 1 */
	float getFade(byte[] transparencies, int from, int to)
	{
		byte[] rest = skeleton.getMesh().transparencies;
		float before = 0;
		float now = 0;
		for (int i = from; i < to; i++)
		{
			before += OPAQUE - (rest[i] & 0xFF);
			now += OPAQUE - getTransparency(transparencies, i);
		}
		return before == 0 ? 0 : Math.max(0, 1 - now / before);
	}

	/** @return whether the game shows the player's own weapon, if they have one */
	boolean hasWeapon()
	{
		return weapon;
	}

	/** @return the same for their shield */
	boolean hasShield()
	{
		return shield;
	}

	/**
	 * Takes over the light on some faces of the player's own model, because the game knows best how that falls where two
	 * things touch.
	 *
	 * @param colours the colours of each face at its corners
	 * @param own which faces of the player's own model those are
	 */
	void light(int[][] colours, int[] own)
	{
		for (int i = 0; i < own.length; i++)
		{
			for (int corner = 0; corner < colours.length && faces[own[i]] != NONE; corner++)
			{
				colours[corner][i] = shown.colours[corner][faces[own[i]]];
			}
		}
	}
}
