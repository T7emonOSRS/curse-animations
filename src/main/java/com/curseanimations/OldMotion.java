package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * An old animation, played by the player in what they wear now.
 */
@RequiredArgsConstructor
class OldMotion implements Motion
{
	private final OldBody body;
	private final OldAnimation animation;
	/** Whether it goes on forever. */
	private final boolean repeats;
	/** Where everything with each label goes, at this time. */
	private Placement[] places;
	private float placesTime;

	@Override
	public float getLength()
	{
		return animation.getLength();
	}

	@Override
	public void move(Skeleton skeleton, float[][] points, float time, float strength, float walking)
	{
		if (places == null || placesTime != time)
		{
			float now = repeats ? time % animation.getLength() : time;
			places = body.pose(animation.at(now, repeats));
			placesTime = time;
		}
		skeleton.apply(points, places, strength, walking);
	}
}
