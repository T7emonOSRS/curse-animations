package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * What was to be seen around someone in 2012: a model and how it moved. All numbers are from the game's files of that year.
 */
@RequiredArgsConstructor
class OldEffect
{
	final int model;
	final int animation;
	/** When it starts, in client ticks. If that's less than 0, it's already on its way when it appears. */
	final int delay;
	/** How far above the ground it is, in the game's units. */
	final int height;

	OldEffect(int model, int animation)
	{
		this(model, animation, 0, 0);
	}
}
