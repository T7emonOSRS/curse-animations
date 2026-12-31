package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * Puts the player into a pose, with nothing in their hands.
 */
@RequiredArgsConstructor
class PoseAct implements Act
{
	private final Pose pose;
	private final float strength;
	private final float legStrength;
	/** False if the player already needs their weapon again for something else @see Skeleton#apply. */
	private final boolean emptyHanded;

	@Override
	public void move(Skeleton skeleton, float[][] points)
	{
		skeleton.apply(points, pose, strength, legStrength);
	}

	@Override
	public boolean isEmptyHanded()
	{
		return emptyHanded;
	}
}
