package com.curseanimations;

/**
 * How the player moves during an attack.
 */
interface Motion
{
	/** @return how long it takes, in client ticks */
	float getLength();

	/**
	 * @param skeleton whose points these are
	 * @param points where all points of the player's own model are now, by axis. This moves them.
	 * @param time how long ago the attack started, in client ticks
	 * @param strength how much of it to use, from 0 to 1. The rest stays the way the game has it.
	 * @param walking how much the player is walking, from 0 to 1. The legs carry on with that.
	 */
	void move(Skeleton skeleton, float[][] points, float time, float strength, float walking);
}
