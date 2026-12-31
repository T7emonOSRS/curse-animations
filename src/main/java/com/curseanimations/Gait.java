package com.curseanimations;

import java.util.Set;
import javax.annotation.Nullable;
import net.runelite.api.Player;
import net.runelite.api.gameval.AnimationID;

/**
 * What the player's legs are doing.
 */
enum Gait
{
	STAND, TURN, WALK, BACK, LEFT, RIGHT, RUN;

	/** The ways that people stand with a weapon in Old School. */
	private static final Set<Integer> NORMAL = Set.of(
		AnimationID.HUMAN_READY, AnimationID.HUMAN_READY_LOOP, AnimationID.HUMAN_READY_ALT, AnimationID.HUMAN_DS_READY,
		AnimationID.HUMAN_STAFFREADY, AnimationID.HUMAN_READY_DH, AnimationID.HUMAN_DH_WEAPON_READY,
		AnimationID.HUMAN_ELDER_MAUL_READY, AnimationID.HUMAN_READY_SCYTHE, AnimationID.XBOWS_HUMAN_READY,
		AnimationID.DH_SWORD_UPDATE_READY, AnimationID.BARROW_GUTHAN_READY, AnimationID.BARROW_DHAROK_READY,
		AnimationID.BARROWS_REPEATING_CROSSBOW_READY, AnimationID.BALLISTA_READY, AnimationID.BALLISTA02_READY,
		AnimationID.HUMAN_NIGHTMARE_STAFF_READY
	);

	/** @return null if it's something else, such as swimming, crawling or steering a boat */
	@Nullable
	static Gait of(Player player)
	{
		int pose = player.getPoseAnimation();
		if (!NORMAL.contains(player.getIdlePoseAnimation()))
		{
			return null;
		}
		if (pose == player.getIdlePoseAnimation())
		{
			return STAND;
		}
		if (pose == player.getRunAnimation())
		{
			return RUN;
		}
		if (pose == player.getWalkAnimation())
		{
			return WALK;
		}
		if (pose == player.getWalkRotate180())
		{
			return BACK;
		}
		if (pose == player.getWalkRotateLeft())
		{
			return LEFT;
		}
		if (pose == player.getWalkRotateRight())
		{
			return RIGHT;
		}
		return pose == player.getIdleRotateLeft() || pose == player.getIdleRotateRight() ? TURN : null;
	}

	/** @return whether the player goes anywhere, or turns around */
	static boolean isWalking(Player player)
	{
		return player.getPoseAnimation() != player.getIdlePoseAnimation();
	}
}
