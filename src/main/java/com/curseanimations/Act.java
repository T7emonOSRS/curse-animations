package com.curseanimations;

/**
 * Something that the player's body does instead of what the game says.
 */
interface Act
{
	/**
	 * @param skeleton whose points these are
	 * @param points where all points of the player's own model are now, by axis. This moves them.
	 */
	void move(Skeleton skeleton, float[][] points);

	/** @return whether the player's weapon and shield are out of sight for as long as this takes */
	default boolean isEmptyHanded()
	{
		return false;
	}

	/** @return whether they stay in the player's hands, even if the game takes them out or swaps them for this */
	default boolean isArmed()
	{
		return false;
	}

	/** @return the same progress from 0 to 1, but starting and ending gently */
	static float ease(float progress)
	{
		return progress * progress * (3 - 2 * progress);
	}
}
