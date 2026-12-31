package com.curseanimations;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.kit.KitType;

/**
 * Weapons that people held and used differently from 2009 to 2012. All numbers of models and animations are from the
 * game's files of 2012.
 */
@RequiredArgsConstructor
enum Weapon
{
	/** The tentacle used to be a vine. */
	WHIP(Look::isWhipOld, 5409, new int[]{11973, 11977, 11975, 11975, 11975, 11975, 11976}, 11974,
		Map.of(AnimationID.SLAYER_ABYSSAL_WHIP_ATTACK, 11968), Set.of(ItemID.ABYSSAL_WHIP, ItemID.ABYSSAL_WHIP_LAVA,
		ItemID.ABYSSAL_WHIP_ICE, ItemID.LEAGUE_3_WHIP, ItemID.BR_ABYSSAL_WHIP, ItemID.ABYSSAL_TENTACLE,
		ItemID.LEAGUE_3_WHIP_TENTACLE, ItemID.BR_ABYSSAL_TENTACLE)),
	/** The old files don't have all of its steps, so some are from the next one. */
	DRAGON_SCIMITAR_2010(config -> config.dragonScimitarLook() == DragonScimitar.YEAR_2010, 62348,
		new int[]{12021, 12024, 12024, 15075, 15076, 15077, 15070}, 12030,
		Map.of(AnimationID.HUMAN_SWORD_SLASH, 12029, AnimationID.HUMAN_SWORD_STAB, 12028), Look.all(ItemID.DRAGON_SCIMITAR)),
	DRAGON_SCIMITAR(config -> config.dragonScimitarLook() == DragonScimitar.YEAR_2012, 62348,
		new int[]{15069, 12024, 15073, 15075, 15076, 15077, 15070}, 15074,
		Map.of(AnimationID.HUMAN_SWORD_SLASH, 15071, AnimationID.HUMAN_SWORD_STAB, 15072), Look.all(ItemID.DRAGON_SCIMITAR)),
	/** This used to be Korasi's sword. */
	VOIDWAKER(CurseAnimationsConfig::korasiLook, 57780, new int[]{15069, 12024, 15073, 15075, 15076, 15077, 15070}, 15074,
		Map.of(AnimationID.HUMAN_SWORD_SLASH, 15071, AnimationID.HUMAN_SWORD_STAB, 15072),
		Look.all(ItemID.VOIDWAKER, ItemID.DEADMAN_BLIGHTED_VOIDWAKER)),
	DRAGON_LONGSWORD(CurseAnimationsConfig::dragonLongswordLook, 564,
		new int[]{15069, 12024, 15073, 15075, 15076, 15077, 15070}, 13042,
		Map.of(AnimationID.HUMAN_SWORD_SLASH, 12311, AnimationID.HUMAN_SWORD_TRANSSLASH, 12311,
		AnimationID.HUMAN_SWORD_SLASH_WITHSOUND, 12311, AnimationID.HUMAN_SWORD_STAB, 12310,
		AnimationID.HUMAN_SWORD_LUNGE, 12310), Look.all(ItemID.DRAGON_LONGSWORD)),
	/** Apart from the special attack, these weren't used any differently. */
	DRAGON_CLAWS(CurseAnimationsConfig::dragonClawsLook, 43660, new int[]{808, 823, 819, 820, 821, 822, 824}, null, Map.of(),
		Look.all(ItemID.DRAGON_CLAWS, ItemID.DEADMAN_BLIGHTED_DRAGON_CLAWS)),
	/** Only with an ornament kit. The others stay the way Old School has them. */
	GODSWORD(config -> config.godswordYears() != Godsword.OFF, 27731,
		new int[]{11982, 11988, 11983, 11987, 11986, 11985, 11984}, 12022,
		Map.of(AnimationID.DH_SWORD_UPDATE_SLASH, 11979, AnimationID.DH_SWORD_UPDATE_CHOP, 11978,
		AnimationID.DH_SWORD_UPDATE_SMASH, 11980), Set.of(ItemID.AGSG, ItemID.BGSG, ItemID.SGSG, ItemID.ZGSG,
		ItemID.DEADMAN_AGS, ItemID.DEADMAN_BLIGHTED_AGS)),
	DHAROKS_GREATAXE(CurseAnimationsConfig::barrowsLook, 29414,
		new int[]{12000, 11999, 11999, 11999, 11999, 11999, 12001}, 12004,
		Map.of(AnimationID.BARROW_DHAROK_SLASH, 12003, AnimationID.BARROW_DHAROK_CRUSH, 12002),
		Look.all(ItemID.BARROWS_DHAROK_WEAPON)),
	/** This used to be the chaotic maul. */
	ELDER_MAUL(CurseAnimationsConfig::chaoticMaulLook, 56294, new int[]{13217, 13218, 13218, 13219, 13222, 13223, 13220},
		13054, Map.of(AnimationID.HUMAN_ELDER_MAUL_ATTACK, 13055), Look.all(ItemID.ELDER_MAUL)),
	/** All of these used to be the polypore staff. */
	TRIDENT(CurseAnimationsConfig::polyporeStaffLook, 13417, new int[]{813, 1205, 1205, 1206, 1207, 1208, 1210}, null,
		Map.of(AnimationID.HUMAN_CASTWAVE_STAFF, 15448, AnimationID.HUMAN_CASTWAVE_STAFF_WALKMERGE, 15448,
		AnimationID.HUMAN_CASTWAVE, 15448, AnimationID.HUMAN_EYE_OF_AYAK_NORMAL, 15448),
		Look.all(ItemID.TOTS, ItemID.TOXIC_TOTS_CHARGED, ItemID.EYE_OF_AYAK)),
	/** People held this the way they hold a sword. */
	ARMADYL_BATTLESTAFF(config -> config.stormStaff() && config.stormOfArmadyl() != StormSpells.OFF,
		53577, new int[]{808, 823, 819, 820, 821, 822, 824}, null,
		Map.of(), Look.ARMADYL_BATTLESTAFF.getItems()),
	/** All of its attacks are in {@link Special}, because the fire from the barrel comes with them. */
	HAND_CANNON(CurseAnimationsConfig::handCannonLook, 48465, new int[]{12155, 823, 12154, 820, 821, 822, 12183}, null,
		Map.of(), Look.HAND_CANNON.getItems()),
	/** The rest of the Barrows weapons aren't used much differently, but the old gear bends in other places. */
	GUTHANS_WARSPEAR(CurseAnimationsConfig::barrowsLook, 28667, new int[]{813, 1205, 1205, 1206, 1207, 1208, 1210}, null,
		same(AnimationID.BARROWS_WAR_SPEAR_STAB, AnimationID.BARROWS_WAR_SPEAR_SLASH,
		AnimationID.BARROWS_WAR_SPEAR_CRUSH), Look.all(ItemID.BARROWS_GUTHAN_WEAPON)),
	TORAGS_HAMMERS(CurseAnimationsConfig::barrowsLook, 29119, new int[]{808, 823, 819, 820, 821, 822, 824}, null,
		same(AnimationID.BARROW_TORAG_CRUSH), Look.all(ItemID.BARROWS_TORAG_WEAPON)),
	VERACS_FLAIL(Look::isFlailOld, 29435, new int[]{2061, 823, 2060, 2060, 2060, 2060, 10019},
		AnimationID.BARROW_GUTHAN_DEFEND, same(AnimationID.BARROW_GUTHAN_CRUSH), Look.all(ItemID.BARROWS_VERAC_WEAPON)),
	KARILS_CROSSBOW(CurseAnimationsConfig::barrowsLook, 28687, new int[]{4591, 823, 4226, 4227, 821, 822, 4228}, null,
		same(AnimationID.BARROWS_REPEATING_CROSSBOW_FIRE), Look.all(ItemID.BARROWS_KARIL_WEAPON)),
	AHRIMS_STAFF(CurseAnimationsConfig::barrowsLook, 29441, new int[]{813, 1205, 1205, 1206, 1207, 1208, 1210},
		AnimationID.BARROWS_QUARTERSTAFF_DEFEND, same(AnimationID.BARROWS_QUARTERSTAFF_ATTACK),
		Look.all(ItemID.BARROWS_AHRIM_WEAPON));

	private final Predicate<CurseAnimationsConfig> setting;
	/** What it looked like. Women held it the same way, but their hands are somewhere else. */
	@Getter
	private final int model;
	/** One for every {@link Gait}. */
	private final int[] gaits;
	/** Without a shield, or null if that wasn't any different. */
	@Getter
	@Nullable
	private final Integer block;
	/** What the game plays now, with what it played back then. */
	private final Map<Integer, Integer> attacks;
	private final Set<Integer> items;

	/** @return these animations as attacks that still have the same number */
	private static Map<Integer, Integer> same(Integer... animations)
	{
		return Arrays.stream(animations).collect(Collectors.toMap(id -> id, id -> id));
	}

	/**
	 * @param me whether it's the player, and not someone else
	 * @return the weapon that they hold, or null if it isn't one of these
	 */
	@Nullable
	static Weapon of(PlayerComposition composition, CurseAnimationsConfig config, boolean me)
	{
		int held = composition.getEquipmentId(KitType.WEAPON);
		for (Weapon weapon : values())
		{
			if (weapon.items.contains(held) && weapon.setting.test(config) && (me || weapon != ARMADYL_BATTLESTAFF))
			{
				return weapon;
			}
		}
		return null;
	}

	/** @return the animation for standing, walking and so on with it */
	int getAnimation(Gait gait)
	{
		return gaits[gait.ordinal()];
	}

	/**
	 * @param animation what the game plays now
	 * @return what it played back then, or null if there's nothing for it
	 */
	@Nullable
	Integer getAttack(int animation)
	{
		return attacks.get(animation);
	}

	static Set<Integer> getModels()
	{
		return Arrays.stream(values()).map(Weapon::getModel).collect(Collectors.toSet());
	}

	static Set<Integer> getAnimations()
	{
		Set<Integer> animations = new HashSet<>();
		for (Weapon weapon : values())
		{
			if (weapon.block != null)
			{
				animations.add(weapon.block);
			}
			Arrays.stream(weapon.gaits).forEach(animations::add);
			animations.addAll(weapon.attacks.values());
		}
		return animations;
	}
}
