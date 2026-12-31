package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * How something is held up for its picture in the inventory. These are the numbers that the game itself has for that.
 */
@RequiredArgsConstructor
class IconView
{
	/** How far away it is. */
	final int distance;
	/** How far it's turned, with 2048 for a full circle. */
	final int pitch;
	final int turn;
	final int roll;
	/** How far it's moved to the right and down. */
	final int right;
	final int down;
}
