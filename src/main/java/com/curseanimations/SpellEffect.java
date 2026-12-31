package com.curseanimations;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.SpotanimID;

/**
 * Parts of spells that can look the way they did in 2012. Each of them simply takes the place of something that the game
 * shows, at the same moment.
 */
@RequiredArgsConstructor
enum SpellEffect
{
	STORM_CAST(new OldEffect(42703, 14212), config -> config.stormOfArmadyl().casting),
	STORM_TRAVEL(new OldEffect(57946, 10688), config -> config.stormOfArmadyl().travel),
	STORM_IMPACT(new OldEffect(57946, 10688), config -> config.stormOfArmadyl().impact),
	/** Only from someone who holds one. */
	HAND_CANNON_SHOT(new OldEffect(48589, 12182), SpellEffect::getJavelins),
	/** Back then, this only appeared around whoever was frozen already. The game doesn't show that now, so it's always. */
	ICE_BALL(new OldEffect(38116, 9594, 0, 100),
		config -> config.iceBall() ? Set.of(SpotanimID.ICE_BARRAGE_IMPACT) : Set.of());

	private static final Set<Integer> JAVELINS = Set.of(SpotanimID.BRONZE_JAVELIN_TRAVEL, SpotanimID.IRON_JAVELIN_TRAVEL,
		SpotanimID.STEEL_JAVELIN_TRAVEL, SpotanimID.MITHRIL_JAVELIN_TRAVEL, SpotanimID.ADAMANT_JAVELIN_TRAVEL,
		SpotanimID.RUNE_JAVELIN_TRAVEL, SpotanimID.AMETHYST_JAVELIN_TRAVEL, SpotanimID.DRAGON_JAVELIN_TRAVEL,
		SpotanimID.SILVTHRILL_JAVELIN_TRAVEL);

	final OldEffect old;
	/** What the game shows now, with these settings. */
	private final Function<CurseAnimationsConfig, Set<Integer>> now;

	/** @return what goes in the place of one of the game's effects, or null for nothing */
	@Nullable
	static SpellEffect of(CurseAnimationsConfig config, int effect)
	{
		return Arrays.stream(values()).filter(spell -> spell.now.apply(config).contains(effect)).findFirst().orElse(null);
	}

	private static Set<Integer> getJavelins(CurseAnimationsConfig config)
	{
		return config.handCannonLook() ? JAVELINS : Set.of();
	}

	/** @return whether it's only for the spells that the player casts */
	boolean isOwn()
	{
		return this == STORM_CAST || this == STORM_TRAVEL || this == STORM_IMPACT;
	}

	static Set<Integer> getModels()
	{
		return Arrays.stream(values()).map(spell -> spell.old.model).collect(Collectors.toSet());
	}

	static Set<Integer> getAnimations()
	{
		Set<Integer> animations = Arrays.stream(values()).map(spell -> spell.old.animation).collect(Collectors.toSet());
		animations.addAll(Set.of(StormSpells.WITH_STAFF, StormSpells.WITHOUT_STAFF));
		return animations;
	}
}
