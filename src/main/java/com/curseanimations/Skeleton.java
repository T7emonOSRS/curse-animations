package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.kit.KitType;

/**
 * The player's model, divided into body parts so that it can be posed.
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
	private static final int NO_ANIMATION = -1;
	private static final int NOTHING = 0;

	private final Pose.Build build;
	private final int[] faces;
	private final float[][] rest;
	private final Part[] parts;

	private Skeleton(Pose.Build build, int[] faces, float[][] rest, Part[] parts)
	{
		this.build = build;
		this.faces = faces;
		this.rest = rest;
		this.parts = parts;
	}

	/**
	 * @return null if the game is still loading what's needed, which it does in the background
	 */
	static Skeleton find(Client client, Player player)
	{
		// without a pose animation, the game leaves the model as it is before any animation
		int poseAnimation = player.getPoseAnimation();
		int poseFrame = player.getPoseAnimationFrame();
		player.setPoseAnimation(NO_ANIMATION);
		try
		{
			Model model = modelWithEmptyHands(player);
			if (model == null)
			{
				return null;
			}

			Pose.Build build = player.getPlayerComposition().getGender() == 0 ? Pose.Build.MALE : Pose.Build.FEMALE;
			int[] faces = Arrays.copyOf(model.getFaceIndices1(), model.getFaceCount());
			float[][] rest = copyPoints(model, model.getVerticesCount());
			Part[] parts = findParts(client, player, rest);
			return parts == null ? null : new Skeleton(build, faces, rest, parts);
		}
		finally
		{
			player.setPoseAnimation(poseAnimation);
			player.setPoseAnimationFrame(poseFrame);
		}
	}

	private static Part[] findParts(Client client, Player player, float[][] rest)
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
				if (a == null || b == null)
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
		return clues.get(Clue.UPPER_BODY)[point] ? Part.BODY : Part.HIPS;
	}

	/**
	 * @return where the points are in a frame of a stock animation, or null if that animation isn't loaded yet
	 */
	private static float[][] pose(Client client, Player player, int animationId, int frame, float[][] rest)
	{
		Animation animation = client.loadAnimation(animationId);
		Model model = modelWithEmptyHands(player);
		if (animation == null || model == null || model.getVerticesCount() != rest[0].length)
		{
			return null;
		}

		Model posed = client.applyTransformations(model, animation, frame, null, 0);
		float[][] points = copyPoints(posed, rest[0].length);
		for (int i = 0; i < rest[0].length; i++)
		{
			if (moved(points, rest, i))
			{
				return points;
			}
		}
		return null; // an animation that isn't loaded yet leaves the model untouched
	}

	private static boolean moved(float[][] a, float[][] b, int i)
	{
		return Math.abs(a[0][i] - b[0][i]) + Math.abs(a[1][i] - b[1][i]) + Math.abs(a[2][i] - b[2][i]) > STILL;
	}

	/** The game reuses the arrays of a posed model for the next one, so they have to be copied to compare them. */
	private static float[][] copyPoints(Model model, int count)
	{
		return new float[][]{
			Arrays.copyOf(model.getVerticesX(), count),
			Arrays.copyOf(model.getVerticesY(), count),
			Arrays.copyOf(model.getVerticesZ(), count)
		};
	}

	/**
	 * The player as they stand there now, but without weapon and shield. The original animation didn't show those.
	 */
	static Model modelWithEmptyHands(Player player)
	{
		PlayerComposition composition = player.getPlayerComposition();
		int[] equipment = composition.getEquipmentIds();
		int weapon = equipment[KitType.WEAPON.getIndex()];
		int shield = equipment[KitType.SHIELD.getIndex()];
		equipment[KitType.WEAPON.getIndex()] = NOTHING;
		equipment[KitType.SHIELD.getIndex()] = NOTHING;
		composition.setHash();
		try
		{
			return player.getModel();
		}
		finally
		{
			equipment[KitType.WEAPON.getIndex()] = weapon;
			equipment[KitType.SHIELD.getIndex()] = shield;
			composition.setHash();
		}
	}

	/**
	 * Whether this skeleton was made for this model. That changes when the player changes gear, but not always straight
	 * away: the game keeps showing the old model until it has loaded the new one.
	 */
	boolean fits(Model model)
	{
		// spell effects on the player are added to the end of their model, so only look at the first part
		return model.getVerticesCount() >= parts.length
			&& model.getFaceCount() >= faces.length
			&& Arrays.equals(faces, 0, faces.length, model.getFaceIndices1(), 0, faces.length);
	}

	/**
	 * Puts the player's model into a pose.
	 *
	 * @param model the player as the game would draw them now
	 * @param strength how much of the pose to use, from 0 to 1. The rest stays the way the game has it.
	 * @param legStrength the same for the hips and legs
	 */
	void apply(Model model, Pose pose, float strength, float legStrength)
	{
		float[] x = model.getVerticesX();
		float[] y = model.getVerticesY();
		float[] z = model.getVerticesZ();
		for (int i = 0; i < parts.length; i++)
		{
			float amount = parts[i].isUpperBody() ? strength : legStrength;
			if (amount > 0)
			{
				float[] target = pose.get(parts[i]).apply(rest[0][i], rest[1][i], rest[2][i]);
				x[i] += (target[0] - x[i]) * amount;
				y[i] += (target[1] - y[i]) * amount;
				z[i] += (target[2] - z[i]) * amount;
			}
		}
	}

	/**
	 * Walking and running make the body go up and down.
	 *
	 * @return how far the waist is from where it is in the resting model
	 */
	float[] getWaistShift(Model model)
	{
		float[] shift = new float[3];
		int points = 0;
		for (int i = 0; i < parts.length; i++)
		{
			if (parts[i] == Part.BODY && Math.abs(rest[1][i] - build.getWaistHeight()) < 12)
			{
				shift[0] += model.getVerticesX()[i] - rest[0][i];
				shift[1] += model.getVerticesY()[i] - rest[1][i];
				shift[2] += model.getVerticesZ()[i] - rest[2][i];
				points++;
			}
		}
		return points == 0 ? shift : new float[]{shift[0] / points, shift[1] / points, shift[2] / points};
	}

	Pose.Build getBuild()
	{
		return build;
	}
}
