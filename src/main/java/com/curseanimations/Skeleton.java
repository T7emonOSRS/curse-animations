package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.kit.KitType;

/**
 * The player's model with everything they wear, divided into body parts so that it can be posed.
 */
class Skeleton
{
	/**
	 * RuneLite doesn't tell which points of a model belong to which body part, and that depends on what the player
	 * wears. But some of the game's own animations have two frames between which only one part moves. Shaking your head
	 * only moves the head, for example. So whatever moves between those frames belongs to that part.
	 * <p>
	 * Points on the axis that a part turns around don't move, so most parts need a second pair of frames.
	 */
	private enum Clue
	{
		UPPER_BODY(
			AnimationID.EMOTE_SITUPS_5, 9, AnimationID.EMOTE_SITUPS_5, 13),
		HEAD(
			AnimationID.SOS_SECURITY_DOOR_APPEAR, 9, AnimationID.SOS_SECURITY_DOOR_APPEAR, 18,
			AnimationID.EMOTE_NO, 0, AnimationID.EMOTE_NO, 2),
		LOWER_CAPE(
			AnimationID.RABBIT_EMOTE, 30, AnimationID.RABBIT_EMOTE, 36),
		LEFT_ARM(
			AnimationID.EMOTE_JUMP_WITH_JOY, 4, AnimationID.EMOTE_JUMP_WITH_JOY, 8),
		RIGHT_ARM(
			AnimationID.EMOTE_THINK, 1, AnimationID.EMOTE_THINK, 7,
			AnimationID.EMOTE_PANIC, 0, AnimationID.EMOTE_JUMP_WITH_JOY, 0),
		FOREARMS(
			AnimationID.HUMAN_CASTENFEEBLE, 2, AnimationID.HUMAN_CASTENFEEBLE, 3,
			AnimationID.HUMAN_CAST_ENCHANTRING, 7, AnimationID.HUMAN_CAST_ENCHANTRING, 8,
			AnimationID.EMOTE_THINK, 7, AnimationID.EMOTE_THINK, 8),
		LEGS(
			AnimationID.EMOTE_PANIC, 4, AnimationID.EMOTE_PANIC, 6,
			AnimationID.HUMAN_WALK_F, 2, AnimationID.HUMAN_WALK_F, 6),
		LEFT_LEG(
			AnimationID.HUMAN_GETINBED, 0, AnimationID.HUMAN_GETINBED, 2),
		SHINS(
			AnimationID.TOURTRAP_QIP_CLIMB_CLIFF_FAIL_PT1, 9, AnimationID.TOURTRAP_QIP_CLIMB_CLIFF_FAIL_PT1, 11,
			AnimationID.HUMAN_WALK_F, 1, AnimationID.HUMAN_TURNONSPOT, 0,
			AnimationID.HUMAN_WALK_F, 5, AnimationID.HUMAN_TURNONSPOT, 2);

		/** An animation and one of its frames, then what to compare it with, and so on. */
		private final int[] frames;

		Clue(int... frames)
		{
			this.frames = frames;
		}
	}

	/** Points that move less than this between two frames are standing still. */
	private static final float STILL = 0.3f;
	/** The foot is everything on the lower leg that's below this height. */
	private static final float ANKLE_HEIGHT = 10;
	private static final int NO_NPC = -1;
	/**
	 * In this animation the player only fades away, without moving a muscle. That makes it the way to see how a model is
	 * before any animation: without a pose animation, the game falls back on the one for standing still.
	 */
	private static final int NEUTRAL_POSE = AnimationID.VMQ4_HUMAN_FADEOUT_WALKMERGE;

	/** With fewer points than this, there's no telling how a body part is turned. */
	private static final int ENOUGH_POINTS = 4;
	/** If nothing of a weapon is this close to the middle of the body, there's one in each hand. */
	private static final float BETWEEN = 8;

	@Getter
	private final Build build;
	private final Mesh rest;
	/** Which body part each point belongs to. */
	@Getter
	private final Part[] parts;
	/** The points of every body part. */
	private final Map<Part, int[]> points = new EnumMap<>(Part.class);
	/** Which label goes with each point in old animations, and where the point is in a resting model from back then. */
	@Nullable
	private final int[] labels;
	@Nullable
	private final float[][] oldPoints;
	/** The points of a weapon by label, because some of them have parts that move by themselves. */
	private final Map<Integer, int[]> weaponPoints = new HashMap<>();

	/**
	 * @param labels which label goes with each point in old animations, or null if those aren't there
	 * @param oldPoints where the points are in a resting model from back then
	 */
	Skeleton(Build build, Mesh rest, Part[] parts, @Nullable int[] labels, @Nullable float[][] oldPoints)
	{
		this.build = build;
		this.rest = rest;
		this.parts = parts;
		this.labels = labels;
		this.oldPoints = oldPoints;
		for (Part part : Part.values())
		{
			points.put(part, IntStream.range(0, parts.length).filter(i -> parts[i] == part).toArray());
		}
		if (labels != null)
		{
			Arrays.stream(points.get(Part.WEAPON)).map(i -> labels[i]).distinct().forEach(label -> weaponPoints.put(label,
				Arrays.stream(points.get(Part.WEAPON)).filter(i -> labels[i] == label).toArray()));
		}
	}

	/** @return false if the player looks like a monster at the moment */
	static boolean hasOne(Player player)
	{
		PlayerComposition composition = player.getPlayerComposition();
		return composition != null && composition.getTransformedNpcId() == NO_NPC;
	}

	/** Lets the player's model be the way it is before any animation, for as long as something takes. */
	static <T> T atRest(Player player, Supplier<T> something)
	{
		int poseAnimation = player.getPoseAnimation();
		int poseFrame = player.getPoseAnimationFrame();
		player.setPoseAnimation(NEUTRAL_POSE);
		player.setPoseAnimationFrame(0);
		try
		{
			return something.get();
		}
		finally
		{
			player.setPoseAnimation(poseAnimation);
			player.setPoseAnimationFrame(poseFrame);
		}
	}

	/**
	 * Lets the player wear other things, for as long as something takes. The game has to make a new model for that, and
	 * then the old one again, so this isn't for every frame.
	 */
	static <T> T wearing(Player player, Map<KitType, Integer> other, Supplier<T> something)
	{
		PlayerComposition composition = player.getPlayerComposition();
		int[] equipment = composition.getEquipmentIds();
		int[] own = equipment.clone();
		other.forEach((slot, id) -> equipment[slot.getIndex()] = id);
		composition.setHash();
		try
		{
			return something.get();
		}
		finally
		{
			System.arraycopy(own, 0, equipment, 0, own.length);
			composition.setHash();
		}
	}

	/** @return something that's the same for two points if they're in the same place */
	static List<Float> getPoint(float[][] points, int i)
	{
		return Arrays.asList(points[0][i], points[1][i], points[2][i]);
	}

	/**
	 * @param rest the points of the player's model at rest, as they are now
	 * @param loaded whether the animations for this are known to be there
	 * @return which body part each of them belongs to, or null if the game is still loading what's needed
	 */
	@Nullable
	static Part[] findParts(Client client, Player player, float[][] rest, boolean loaded)
	{
		Map<Clue, boolean[]> clues = new EnumMap<>(Clue.class);
		boolean complete = true;
		for (Clue clue : Clue.values())
		{
			boolean[] moves = new boolean[rest[0].length];
			clues.put(clue, moves);
			for (int f = 0; f < clue.frames.length; f += 4)
			{
				float[][] a = pose(client, player, clue.frames[f], clue.frames[f + 1], rest);
				float[][] b = pose(client, player, clue.frames[f + 2], clue.frames[f + 3], rest);
				if (a == null || b == null || !loaded && (!moved(a, rest) || !moved(b, rest)))
				{
					complete = false; // but carry on, so that everything that's missing loads at the same time
					continue;
				}

				for (int i = 0; i < moves.length; i++)
				{
					moves[i] |= moved(a, b, i);
				}
			}
		}

		if (!complete)
		{
			return null;
		}

		Part[] parts = new Part[rest[0].length];
		for (int i = 0; i < parts.length; i++)
		{
			parts[i] = findPart(clues, i, rest[1][i]);
		}
		return parts;
	}

	private static Part findPart(Map<Clue, boolean[]> clues, int point, float y)
	{
		if (clues.get(Clue.LEGS)[point] || clues.get(Clue.LEFT_LEG)[point])
		{
			boolean left = clues.get(Clue.LEFT_LEG)[point];
			if (!clues.get(Clue.SHINS)[point])
			{
				return left ? Part.LEFT_THIGH : Part.RIGHT_THIGH;
			}
			if (y <= -ANKLE_HEIGHT)
			{
				return left ? Part.LEFT_SHIN : Part.RIGHT_SHIN;
			}
			return left ? Part.LEFT_FOOT : Part.RIGHT_FOOT;
		}

		if (clues.get(Clue.LEFT_ARM)[point])
		{
			return clues.get(Clue.FOREARMS)[point] ? Part.LEFT_FOREARM : Part.LEFT_ARM;
		}
		if (clues.get(Clue.RIGHT_ARM)[point])
		{
			return clues.get(Clue.FOREARMS)[point] ? Part.RIGHT_FOREARM : Part.RIGHT_ARM;
		}
		if (clues.get(Clue.HEAD)[point])
		{
			return Part.HEAD;
		}
		if (clues.get(Clue.LOWER_CAPE)[point])
		{
			return Part.CAPE;
		}
		if (clues.get(Clue.UPPER_BODY)[point])
		{
			return Part.BODY;
		}
		return y > 0 ? Part.FLOOR : Part.HIPS;
	}

	/**
	 * @return where the points are in a frame of a stock animation, or null if the game is still loading that. It can also
	 * still be loading if none of them move.
	 */
	@Nullable
	static float[][] pose(Client client, Player player, int animationId, int frame, float[][] rest)
	{
		Animation animation = client.loadAnimation(animationId);
		Model model = player.getModel();
		if (animation == null || model == null || model.getVerticesCount() != rest[0].length)
		{
			return null;
		}

		return Mesh.copyPoints(client.applyTransformations(model, animation, frame, null, 0));
	}

	/** @return whether any of the points are in another place */
	static boolean moved(float[][] a, float[][] b)
	{
		return IntStream.range(0, a[0].length).anyMatch(i -> moved(a, b, i));
	}

	private static boolean moved(float[][] a, float[][] b, int i)
	{
		return Math.abs(a[0][i] - b[0][i]) + Math.abs(a[1][i] - b[1][i]) + Math.abs(a[2][i] - b[2][i]) > STILL;
	}

	/** @return a skeleton for another model of the same player */
	Skeleton with(Mesh mesh, Part[] parts)
	{
		return new Skeleton(build, mesh, parts, null, null);
	}

	/**
	 * @param oldBody someone from 2012 with the same gear, or an empty one without the old files
	 * @return the same skeleton, but now it can be moved by old animations
	 */
	Skeleton label(OldBody oldBody)
	{
		int[] labels = new int[parts.length];
		float[][] oldPoints = new float[3][parts.length];
		for (int i = 0; i < parts.length; i++)
		{
			float[] point = getOldPoint(i);
			labels[i] = oldBody.findLabel(parts[i], point);
			for (int axis = 0; axis < point.length; axis++)
			{
				oldPoints[axis][i] = point[axis];
			}
		}
		return new Skeleton(build, rest, parts, labels, oldPoints);
	}

	/** @return where a point would be if this was the body from 2012 */
	private float[] getOldPoint(int i)
	{
		float[] point = {rest.points[0][i], rest.points[1][i], rest.points[2][i]};
		return build.getJoints().fit(parts[i], point, build.getOldJoints());
	}

	/** Lets old animations know about a weapon that wasn't there back then. It can also be a pair, one in each hand. */
	void addWeapon(OldBody oldBody)
	{
		int[] own = points.get(Part.WEAPON);
		boolean pair = Arrays.stream(own).anyMatch(i -> rest.points[0][i] > BETWEEN)
			&& Arrays.stream(own).anyMatch(i -> rest.points[0][i] < -BETWEEN)
			&& Arrays.stream(own).noneMatch(i -> Math.abs(rest.points[0][i]) < BETWEEN);
		Arrays.stream(own).forEach(i -> oldBody.addWeapon(getOldPoint(i), pair && rest.points[0][i] > 0));
	}

	/** Lets old animations know about the player's shield. */
	void addShield(OldBody oldBody)
	{
		Arrays.stream(points.get(Part.SHIELD)).forEach(i -> oldBody.addShield(getOldPoint(i)));
	}

	/** @return this one with something extra. The points and faces of that come last. */
	Skeleton join(Gear gear)
	{
		Skeleton extra = new Skeleton(build, gear.getMesh(), gear.getParts(), gear.getLabels(), gear.getOldPoints());
		int count = parts.length;
		Part[] allParts = Arrays.copyOf(parts, count + extra.parts.length);
		System.arraycopy(extra.parts, 0, allParts, count, extra.parts.length);
		int[] allLabels = Arrays.copyOf(labels, allParts.length);
		System.arraycopy(extra.labels, 0, allLabels, count, extra.parts.length);
		float[][] allPoints = new float[oldPoints.length][];
		for (int axis = 0; axis < allPoints.length; axis++)
		{
			allPoints[axis] = Arrays.copyOf(oldPoints[axis], allParts.length);
			System.arraycopy(extra.oldPoints[axis], 0, allPoints[axis], count, extra.parts.length);
		}
		return new Skeleton(build, rest.join(extra.rest), allParts, allLabels, allPoints);
	}

	/**
	 * Whether this skeleton was made for this model. That changes when the player changes gear, but not always straight
	 * away: the game keeps showing the old model until it has loaded the new one.
	 */
	boolean fits(Model model)
	{
		return rest.hasSameFaces(model);
	}

	/**
	 * Puts the player into a pose.
	 *
	 * @param points where all points of the player's model are now. This changes them.
	 * @param strength how much of the pose to use, from 0 to 1. The rest stays the way the game has it.
	 * @param legStrength the same for the hips and legs
	 */
	void apply(float[][] points, Pose pose, float strength, float legStrength)
	{
		for (int i = 0; i < parts.length; i++)
		{
			float amount = parts[i].isUpperBody() ? strength : legStrength;
			if (amount > 0)
			{
				float[] now = {points[0][i], points[1][i], points[2][i]};
				float[] before = {rest.points[0][i], rest.points[1][i], rest.points[2][i]};
				float[] target = pose.place(parts[i], before, now);
				for (int axis = 0; axis < now.length; axis++)
				{
					points[axis][i] += (target[axis] - now[axis]) * amount;
				}
			}
		}
	}

	/**
	 * Moves the player the way an old animation does.
	 *
	 * @param points where all points of the player's model are now. This changes them.
	 * @param places where everything with each label goes
	 * @param strength how much of it to use, from 0 to 1. The rest stays the way the game has it.
	 * @param walking how much the player is walking, from 0 to 1. The legs carry on with that.
	 */
	void apply(float[][] points, Placement[] places, float strength, float walking)
	{
		if (labels == null || oldPoints == null)
		{
			return;
		}

		float[][] target = new float[points.length][labels.length];
		for (int i = 0; i < labels.length; i++)
		{
			float[] point = labels[i] == OldBody.NO_LABEL
				? new float[]{points[0][i], points[1][i], points[2][i]}
				: places[labels[i]].apply(oldPoints[0][i], oldPoints[1][i], oldPoints[2][i]);
			for (int axis = 0; axis < point.length; axis++)
			{
				target[axis][i] = point[axis];
			}
		}

		moveTowards(points, target, strength, walking);
	}

	/**
	 * @param points where all points of the player's model are now. This changes them.
	 * @param target where they should be
	 * @param strength how far to go, from 0 to 1
	 * @param walking how much the player is walking, from 0 to 1. The legs carry on with that.
	 */
	void moveTowards(float[][] points, float[][] target, float strength, float walking)
	{
		// the upper body goes along with the hips when those are walking
		float[] walkingHips = getWaistShift(points);
		float[] hips = getWaistShift(target);
		for (int axis = 0; axis < points.length; axis++)
		{
			float shift = (walkingHips[axis] - hips[axis]) * walking;
			for (int i = 0; i < parts.length; i++)
			{
				boolean upper = parts[i].isUpperBody();
				float to = target[axis][i] + (upper ? shift : 0);
				points[axis][i] += (to - points[axis][i]) * strength * (upper ? 1 : 1 - walking);
			}
		}
	}

	/**
	 * @param label the label of a part of the weapon
	 * @param now where all points of the player's model are now
	 * @return where that is, compared with the resting model
	 */
	Placement getWeaponPlace(int label, float[][] now)
	{
		int[] own = weaponPoints.get(label);
		return own == null || own.length < ENOUGH_POINTS
			? getPlace(Part.WEAPON, now)
			: Placement.between(pick(rest.points, own), pick(now, own));
	}

	/**
	 * @param now where all points of the player's model are now
	 * @return where a body part is, compared with the resting model
	 */
	Placement getPlace(Part part, float[][] now)
	{
		int[] own = points.get(part);
		if (own.length < ENOUGH_POINTS && part.getParent() != null)
		{
			return getPlace(part.getParent(), now);
		}
		return own.length < ENOUGH_POINTS ? Placement.AT_REST : Placement.between(pick(rest.points, own), pick(now, own));
	}

	private static float[][] pick(float[][] points, int[] which)
	{
		float[][] picked = new float[which.length][];
		for (int i = 0; i < which.length; i++)
		{
			picked[i] = new float[]{points[0][which[i]], points[1][which[i]], points[2][which[i]]};
		}
		return picked;
	}

	/**
	 * Walking and running make the body go up and down.
	 *
	 * @param now where all points of the player's model are now
	 * @return how far the waist is from where it is in the resting model
	 */
	float[] getWaistShift(float[][] now)
	{
		float[] shift = new float[3];
		int count = 0;
		for (int i : points.get(Part.BODY))
		{
			if (Math.abs(rest.points[1][i] - build.getJoints().waist[1]) < 12)
			{
				for (int axis = 0; axis < shift.length; axis++)
				{
					shift[axis] += now[axis][i] - rest.points[axis][i];
				}
				count++;
			}
		}
		return count == 0 ? shift : new float[]{shift[0] / count, shift[1] / count, shift[2] / count};
	}

	Joints getJoints()
	{
		return build.getJoints();
	}

	/** @return which label goes with a point in old animations */
	int getLabel(int point)
	{
		return labels == null ? OldBody.NO_LABEL : labels[point];
	}

	/** @return the player's model from before any animation */
	Mesh getMesh()
	{
		return rest;
	}
}
