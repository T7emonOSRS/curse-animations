package com.curseanimations;

import net.runelite.api.Player;

/**
 * What appears around the player during a curse.
 */
interface Spell
{
	/**
	 * @param time how long the curse has been playing, in client ticks
	 * @param settings how the player stands, as in {@link Pose.Setting}
	 */
	void update(Player player, int time, float[] settings, Pose pose);

	void stop();
}
