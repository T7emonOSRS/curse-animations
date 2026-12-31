package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * What the TokHaar-Kal looked like.
 */
@RequiredArgsConstructor
public enum KilnCape
{
	OFF("Off"),
	NO_LAVA("Without lava"),
	LAVA("With lava");

	private final String name;

	/** This is what it's called in the settings. */
	@Override
	public String toString()
	{
		return name;
	}
}
