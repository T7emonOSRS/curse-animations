package com.curseanimations;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.HeadIcon;

/**
 * The curses that show above your head, and the prayers that they stand in for.
 */
enum OverheadCurse
{
	DEFLECT_MELEE(HeadIcon.MELEE, HeadIcon.DEFLECT_MELEE, new Color(244, 78, 78), 12, 2328, 2354),
	DEFLECT_MISSILES(HeadIcon.RANGED, HeadIcon.DEFLECT_RANGE, new Color(60, 205, 40), 14, 2340, 2366),
	DEFLECT_MAGIC(HeadIcon.MAGIC, HeadIcon.DEFLECT_MAGE, new Color(36, 172, 192), 13, 2341, 2367),
	SOUL_SPLIT(HeadIcon.SMITE, HeadIcon.SOUL_SPLIT, new Color(150, 220, 255), 20, 2330, 2356);

	/** Where the icons of 2012 are in the archive: those above your head, and those in the prayer book. */
	private static final String OVERHEAD = "graphics/440/%d.png";
	private static final String BOOK = "graphics/%d/0.png";

	@Getter
	private final HeadIcon prayerIcon;
	/** The one that Old School has for this curse. It looks a bit different from the original. */
	@Getter
	private final HeadIcon icon;
	/** The colour of the light that goes with it. */
	@Getter
	private final Color light;
	/** Where the original is in the archive. */
	@Getter
	private final String oldIcon;
	private final String oldBookIcon;
	private final String oldBookIconOff;

	OverheadCurse(HeadIcon prayerIcon, HeadIcon icon, Color light, int oldIcon, int oldBookIcon, int oldBookIconOff)
	{
		this.prayerIcon = prayerIcon;
		this.icon = icon;
		this.light = light;
		this.oldIcon = String.format(OVERHEAD, oldIcon);
		this.oldBookIcon = String.format(BOOK, oldBookIcon);
		this.oldBookIconOff = String.format(BOOK, oldBookIconOff);
	}

	/**
	 * @param prayerIcon what the game shows above someone's head
	 * @return null if no curse stands in for that prayer
	 */
	@Nullable
	static OverheadCurse of(@Nullable HeadIcon prayerIcon)
	{
		for (OverheadCurse curse : values())
		{
			if (curse.prayerIcon == prayerIcon)
			{
				return curse;
			}
		}
		return null;
	}

	/**
	 * @param on whether the prayer is on
	 * @return where the icon for the prayer book is in the archive
	 */
	String getOldBookIcon(boolean on)
	{
		return on ? oldBookIcon : oldBookIconOff;
	}

	static List<String> getPictures()
	{
		return Arrays.stream(values())
			.flatMap(curse -> Stream.of(curse.oldIcon, curse.oldBookIcon, curse.oldBookIconOff))
			.collect(Collectors.toList());
	}

	boolean showsIcon(CurseAnimationsConfig config)
	{
		return this == SOUL_SPLIT ? config.soulSplitIcon() : config.deflectIcons();
	}
}
