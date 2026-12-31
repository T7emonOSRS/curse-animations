package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * What godswords looked like.
 */
@RequiredArgsConstructor
public enum Godsword
{
	OFF("Off"),
	EARLY("Until September 2012"),
	LATE("From September 2012 on");

	private final String name;

	/** This is what it's called in the settings. */
	@Override
	public String toString()
	{
		return name;
	}
}
