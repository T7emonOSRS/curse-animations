package com.curseanimations;

/**
 * The OpenRS2 Archive has a copy of the whole game from almost every month. That's for everything that isn't in the other
 * archive, because it's from a bit earlier or later. Models from there have the number of the copy in front of their own.
 */
final class OpenRs2
{
	/** The copy from 25 February 2010. */
	static final int EARLY_2010 = 261;
	/** The copy from 2 April 2012. */
	static final int SPRING_2012 = 298;
	/** The copy from 7 November 2012. */
	static final int AUTUMN_2012 = 544;

	/** What all paths of this archive start with. */
	static final String PREFIX = "openrs2/";
	private static final String MODEL = PREFIX + "%d/archives/7/groups/%d.dat";
	private static final int MILLION = 1_000_000;

	private OpenRs2()
	{
	}

	/**
	 * @param copy which copy of the game
	 * @param model the number that the model had in it
	 * @return the number that this plugin uses for it
	 */
	static int model(int copy, int model)
	{
		return copy * MILLION + model;
	}

	/** @return whether a model comes from here */
	static boolean isFrom(int model)
	{
		return model >= MILLION;
	}

	static String getPath(int model)
	{
		return String.format(MODEL, model / MILLION, model % MILLION);
	}
}
