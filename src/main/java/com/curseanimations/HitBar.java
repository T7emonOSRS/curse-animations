package com.curseanimations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import net.runelite.api.HitsplatID;

/**
 * The colours that hitsplats had in 2012. Each of them has two ends, a piece for in between that repeats, and the same
 * for the hits of other people, which are dimmed.
 */
@RequiredArgsConstructor
enum HitBar
{
	RED(new int[]{4481, 4474, 4482}, new int[]{4499, 4492, 4500},
		Set.of(HitsplatID.DAMAGE_ME, HitsplatID.DAMAGE_OTHER, HitsplatID.BLEED, HitsplatID.BURN, HitBar.DAMAGE_SHORT)),
	GREEN(new int[]{4483, 4475, 4484}, new int[]{4501, 4493, 4502}, Set.of(HitsplatID.POISON, HitsplatID.VENOM)),
	YELLOW(new int[]{4485, 4476, 4486}, new int[]{4503, 4494, 4504},
		Set.of(HitsplatID.DISEASE, HitsplatID.DISEASE_BLOCKED)),
	/** For healing. The game doesn't have a hitsplat for that. */
	PURPLE(new int[]{4489, 4478, 4490}, new int[]{4507, 4496, 4508}, Set.of()),
	/** For the highest hits, with numbers in another font. */
	ORANGE(new int[]{4479, 4473, 4480}, new int[]{4497, 4491, 4498},
		Set.of(HitsplatID.DAMAGE_MAX_ME, HitsplatID.DAMAGE_MAX_ME_CYAN, HitBar.DAMAGE_MAX_SHORT));

	/** The same as the normal ones, but they aren't there for as long. RuneLite doesn't have a name for them. */
	private static final int DAMAGE_MAX_SHORT = 77;
	private static final int DAMAGE_SHORT = 82;
	private static final String PICTURE = "graphics/%d/0.png";

	private final int[] pieces;
	private final int[] dimmed;
	private final Set<Integer> types;

	/** @return the one for a kind of hitsplat, or null if it stays the way it is */
	@Nullable
	static HitBar of(int type)
	{
		return Arrays.stream(values()).filter(bar -> bar.types.contains(type)).findFirst().orElse(null);
	}

	/** @return whether it's damage that the player did or took, and not a poison for example */
	static boolean isMine(int type)
	{
		return type == HitsplatID.DAMAGE_ME || type == DAMAGE_SHORT;
	}

	/** @return where the left end, the piece in between and the right end are in the archive */
	String[] getPieces(boolean dim)
	{
		return Arrays.stream(dim ? dimmed : pieces).mapToObj(HitBar::getPicture).toArray(String[]::new);
	}

	static String getPicture(int id)
	{
		return String.format(PICTURE, id);
	}

	static List<String> getPictures()
	{
		List<String> pictures = new ArrayList<>();
		for (HitBar bar : values())
		{
			pictures.addAll(List.of(bar.getPieces(false)));
			pictures.addAll(List.of(bar.getPieces(true)));
		}
		return pictures;
	}
}
