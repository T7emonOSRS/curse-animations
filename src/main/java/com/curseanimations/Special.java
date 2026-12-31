package com.curseanimations;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.SpotanimID;

/**
 * Attacks that looked different in 2012 and that have something around them, like most special attacks. All numbers of
 * what they looked like are from the game's files of that year.
 */
enum Special
{
	/** This was the special attack of Korasi's sword. Whoever is hit only notices it a game tick later. */
	VOIDWAKER(Weapon.VOIDWAKER, 14788, new OldEffect(60776, 14789), new OldEffect(60776, 14512, 30, 0),
		Set.of(SpotanimID.FX_VOIDWAKER_IMPACT, SpotanimID.FX_VOIDWAKER02_SPECIAL),
		AnimationID.HUMAN_SPECIAL_VOIDWAKER, AnimationID.HUMAN_SPECIAL02_VOIDWAKER),
	ARMADYL_GODSWORD(Weapon.GODSWORD, 11989, new OldEffect(28249, 11990), null,
		Set.of(SpotanimID.DH_SWORD_UPDATE_ARMADYL_SPECIAL_SPOTANIM),
		AnimationID.AGS_SPECIAL_PLAYER, AnimationID.AGS_SPECIAL_ORNATE_PLAYER, AnimationID.AGS_SPECIAL_BLIGHTED_PLAYER),
	BANDOS_GODSWORD(Weapon.GODSWORD, 11991, new OldEffect(28211, 11992), null,
		Set.of(SpotanimID.DH_SWORD_UPDATE_BANDOS_SPECIAL_SPOTANIM),
		AnimationID.BGS_SPECIAL_PLAYER, AnimationID.BGS_SPECIAL_ORNATE_PLAYER),
	/** Old School shows the hit sooner than the game did back then, so the lightning has to strike sooner too. */
	SARADOMIN_GODSWORD(Weapon.GODSWORD, 12019, new OldEffect(28175, 12020, -20, 0), null,
		Set.of(SpotanimID.DH_SWORD_UPDATE_SARADOMIN_SPECIAL_SPOTANIM),
		AnimationID.SGS_SPECIAL_PLAYER, AnimationID.SGS_SPECIAL_ORNATE_PLAYER),
	/** The ice comes up around whoever is hit. */
	ZAMORAK_GODSWORD(Weapon.GODSWORD, 7070, new OldEffect(48116, 7069), new OldEffect(48114, 3483),
		Set.of(SpotanimID.DH_SWORD_UPDATE_ZAMORAK_SPECIAL_SPOTANIM, SpotanimID.ICE_BARRAGE_IMPACT,
		SpotanimID.ICE_BARRAGE_IMPACT2, SpotanimID.ICE_BARRAGE_IMPACT3, SpotanimID.ICE_BARRAGE_IMPACT4,
		SpotanimID.ICE_BARRAGE_IMPACT_SHORT, SpotanimID.ICE_BARRAGE_IMPACT_LONG, SpotanimID.ICE_BARRAGE_IMPACT4_LONG),
		AnimationID.ZGS_SPECIAL_PLAYER, AnimationID.ZGS_SPECIAL_ORNATE_PLAYER),
	DRAGON_LONGSWORD(Weapon.DRAGON_LONGSWORD, 12033, new OldEffect(3480, 12034, 0, 96), null,
		Set.of(SpotanimID.SP_ATTACK_CLEAVE_SPOTANIM), AnimationID.CLEAVE),
	DRAGON_CLAWS(Weapon.DRAGON_CLAWS, 10961, new OldEffect(44811, 10965), null,
		Set.of(SpotanimID.DRAGON_CLAWS_SPOT), AnimationID.HUMAN_DRAGON_CLAWS_SPEC),
	/** This one is for every shot. */
	HAND_CANNON(Weapon.HAND_CANNON, 12152, new OldEffect(48591, 12159), null, Set.of(SpotanimID.BALLISTA_SPECIAL),
		AnimationID.BALLISTA_ATTACK, AnimationID.BALLISTA_ATTACK_PVN, AnimationID.BALLISTA_SPECIAL_ATTACK,
		AnimationID.BALLISTA_SPECIAL_ATTACK_PVN, AnimationID.BALLISTA02_ATTACK, AnimationID.BALLISTA02_ATTACK_PVN,
		AnimationID.BALLISTA02_SPECIAL_ATTACK, AnimationID.BALLISTA02_SPECIAL_ATTACK_PVN);

	private final Weapon weapon;
	/** What the player did. */
	final int animation;
	final OldEffect onPlayer;
	/** Around whoever is hit, or null for nothing. */
	@Nullable
	final OldEffect onTarget;
	/** What the game shows now instead of all that. */
	final Set<Integer> replaced;
	/** What the player does now. */
	private final Set<Integer> now;

	Special(Weapon weapon, int animation, OldEffect onPlayer, @Nullable OldEffect onTarget,
		Set<Integer> replaced, Integer... now)
	{
		this.weapon = weapon;
		this.animation = animation;
		this.onPlayer = onPlayer;
		this.onTarget = onTarget;
		this.replaced = replaced;
		this.now = Set.of(now);
	}

	/**
	 * @param weapon what the player holds
	 * @param animation what they do now
	 * @return the special attack that this is, or null if it isn't one of these
	 */
	@Nullable
	static Special of(@Nullable Weapon weapon, int animation)
	{
		return Arrays.stream(values()).filter(special -> special.weapon == weapon && special.now.contains(animation))
			.findFirst().orElse(null);
	}

	boolean isOn(CurseAnimationsConfig config)
	{
		return this == HAND_CANNON ? config.oldAttacks() : config.specials();
	}

	/** @return whether whoever is hit only notices it if it does damage, instead of always */
	boolean needsHit()
	{
		return this == ZAMORAK_GODSWORD;
	}

	/** @return whether this weapon has one */
	static boolean isFor(Weapon weapon)
	{
		return Arrays.stream(values()).anyMatch(special -> special.weapon == weapon);
	}

	private static Stream<OldEffect> getEffects()
	{
		return Arrays.stream(values()).flatMap(special -> Stream.of(special.onPlayer, special.onTarget))
			.filter(effect -> effect != null);
	}

	static Set<Integer> getModels()
	{
		return getEffects().map(effect -> effect.model).collect(Collectors.toSet());
	}

	static Set<Integer> getAnimations()
	{
		return Stream.concat(getEffects().map(effect -> effect.animation),
			Arrays.stream(values()).map(special -> special.animation)).collect(Collectors.toSet());
	}
}
