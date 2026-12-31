package com.curseanimations;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

/**
 * What someone was hit with. That had its own icon next to the hitsplat.
 */
@RequiredArgsConstructor
enum HitStyle
{
	MELEE(4467), RANGED(4468), MAGIC(4469), CANNON(4472);

	private final int icon;

	/** @return where the icon is in the archive */
	String getIcon()
	{
		return HitBar.getPicture(icon);
	}

	static List<String> getPictures()
	{
		return Arrays.stream(values()).map(HitStyle::getIcon).collect(Collectors.toList());
	}
}
