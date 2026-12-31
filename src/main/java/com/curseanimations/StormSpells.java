package com.curseanimations;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.SpotanimID;

/**
 * Which spells look like Storm of Armadyl, with everything that the game shows for them now.
 */
@RequiredArgsConstructor
public enum StormSpells
{
	OFF("Off", Set.of(), Set.of(), Set.of(), Set.of()),
	/** These don't fly to anyone, and there's nothing around whoever casts them. */
	GOD_SPELLS("God spells", Set.of(AnimationID.HUMAN_CASTING, AnimationID.HUMAN_TRANS_CASTING), Set.of(), Set.of(),
		Set.of(SpotanimID.SARADOMIN_LIGHTNING, SpotanimID.GUNTHIX_CLAW, SpotanimID.ZAMORAK_FLAME)),
	WAVES("Wave spells", Set.of(AnimationID.HUMAN_CASTWAVE, AnimationID.HUMAN_CASTWAVE_STAFF,
		AnimationID.HUMAN_CASTWAVE_WALKMERGE, AnimationID.HUMAN_CASTWAVE_STAFF_WALKMERGE),
		Set.of(SpotanimID.WINDWAVE_CASTING, SpotanimID.WATERWAVE_CASTING, SpotanimID.EARTHWAVE_CASTING,
		SpotanimID.FIREWAVE_CASTING),
		Set.of(SpotanimID.WINDWAVE_TRAVEL, SpotanimID.WATERWAVE_TRAVEL, SpotanimID.EARTHWAVE_TRAVEL,
		SpotanimID.FIREWAVE_TRAVEL),
		Set.of(SpotanimID.WINDWAVE_IMPACT, SpotanimID.WATERWAVE_IMPACT, SpotanimID.EARTHWAVE_IMPACT,
		SpotanimID.FIREWAVE_IMPACT)),
	SURGES("Surge spells", Set.of(AnimationID.HUMAN_CAST_SURGE, AnimationID.HUMAN_CAST_SURGE_WALKMERGE,
		AnimationID.HUMAN_CAST_SURGE_FAST),
		Set.of(SpotanimID.WINDSURGE_CASTING, SpotanimID.WATERSURGE_CASTING, SpotanimID.EARTHSURGE_CASTING,
		SpotanimID.FIRESURGE_CASTING, SpotanimID.WINDSURGE_CASTING_FAST, SpotanimID.WATERSURGE_CASTING_FAST,
		SpotanimID.EARTHSURGE_CASTING_FAST, SpotanimID.FIRESURGE_CASTING_FAST),
		Set.of(SpotanimID.WINDSURGE_TRAVEL, SpotanimID.WATERSURGE_TRAVEL, SpotanimID.EARTHSURGE_TRAVEL,
		SpotanimID.FIRESURGE_TRAVEL),
		Set.of(SpotanimID.WINDSURGE_IMPACT, SpotanimID.WATERSURGE_IMPACT, SpotanimID.EARTHSURGE_IMPACT,
		SpotanimID.FIRESURGE_IMPACT));

	/** What people did when they cast it, with and without a staff. */
	static final int WITH_STAFF = 14221;
	static final int WITHOUT_STAFF = 10546;

	private final String name;
	/** What people do when they cast it now. */
	final Set<Integer> animations;
	/** What the game shows around them, on its way and around whoever is hit. */
	final Set<Integer> casting;
	final Set<Integer> travel;
	final Set<Integer> impact;

	@Override
	public String toString()
	{
		return name;
	}
}
