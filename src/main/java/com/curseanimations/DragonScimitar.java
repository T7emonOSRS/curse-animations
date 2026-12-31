package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * The looks that the dragon scimitar has had.
 */
@RequiredArgsConstructor
public enum DragonScimitar
{
	OFF("Off"),
	/** Until November 2010. */
	YEAR_2010("2010"),
	/** From December 2010 on. */
	YEAR_2012("2012");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
