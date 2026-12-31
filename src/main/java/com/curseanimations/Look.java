package com.curseanimations;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemVariationMapping;

/**
 * What the player can wear or hold that has another look in this plugin.
 */
enum Look
{
	DHAROKS_HELM(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HELMET, 28588, 28709,
		all(ItemID.BARROWS_DHAROK_HEAD)),
	DHAROKS_PLATEBODY(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 29051, 29265,
		all(ItemID.BARROWS_DHAROK_BODY)),
	DHAROKS_PLATELEGS(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 29024, 29165,
		all(ItemID.BARROWS_DHAROK_LEGS)),
	DHAROKS_GREATAXE(CurseAnimationsConfig::barrowsLook, KitType.WEAPON, 29414, all(ItemID.BARROWS_DHAROK_WEAPON)),
	GUTHANS_HELM(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HELMET, 28590, 28711,
		all(ItemID.BARROWS_GUTHAN_HEAD)),
	GUTHANS_PLATEBODY(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 29038, 29262,
		all(ItemID.BARROWS_GUTHAN_BODY)),
	GUTHANS_CHAINSKIRT(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 28983, 29223,
		all(ItemID.BARROWS_GUTHAN_LEGS)),
	GUTHANS_WARSPEAR(CurseAnimationsConfig::barrowsLook, KitType.WEAPON, 28667, all(ItemID.BARROWS_GUTHAN_WEAPON)),
	TORAGS_HELM(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HELMET, 28618, 28707,
		all(ItemID.BARROWS_TORAG_HEAD)),
	TORAGS_PLATEBODY(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 29044, 29269,
		all(ItemID.BARROWS_TORAG_BODY)),
	TORAGS_PLATELEGS(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 29011, 29224,
		all(ItemID.BARROWS_TORAG_LEGS)),
	TORAGS_HAMMERS(CurseAnimationsConfig::barrowsLook, KitType.WEAPON, 29119, all(ItemID.BARROWS_TORAG_WEAPON)),
	VERACS_HELM(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HELMET, 28614, 28718,
		all(ItemID.BARROWS_VERAC_HEAD)),
	VERACS_BRASSARD(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 29045, 29316,
		all(ItemID.BARROWS_VERAC_BODY)),
	VERACS_PLATESKIRT(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 28978, 29139,
		all(ItemID.BARROWS_VERAC_LEGS)),
	VERACS_FLAIL(Look::isFlailOld, KitType.WEAPON, 29435, all(ItemID.BARROWS_VERAC_WEAPON)),
	KARILS_COIF(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HELMET, 28600, 28720,
		all(ItemID.BARROWS_KARIL_HEAD)),
	KARILS_LEATHERTOP(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 28626, 28726,
		all(ItemID.BARROWS_KARIL_BODY)),
	KARILS_LEATHERSKIRT(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 29025, 29174,
		all(ItemID.BARROWS_KARIL_LEGS)),
	KARILS_CROSSBOW(CurseAnimationsConfig::barrowsLook, KitType.WEAPON, 28687, all(ItemID.BARROWS_KARIL_WEAPON)),
	AHRIMS_HOOD(CurseAnimationsConfig::barrowsLook, KitType.HEAD, Cover.HOOD, 28582, 28714,
		all(ItemID.BARROWS_AHRIM_HEAD)),
	AHRIMS_ROBETOP(CurseAnimationsConfig::barrowsLook, KitType.TORSO, Cover.TOP, 29055, 29263,
		all(ItemID.BARROWS_AHRIM_BODY)),
	AHRIMS_ROBESKIRT(CurseAnimationsConfig::barrowsLook, KitType.LEGS, Cover.NOTHING, 28987, 29131,
		all(ItemID.BARROWS_AHRIM_LEGS)),
	AHRIMS_STAFF(CurseAnimationsConfig::barrowsLook, KitType.WEAPON, 29441, all(ItemID.BARROWS_AHRIM_WEAPON)),
	ABYSSAL_WHIP(Look::isWhipOld, KitType.WEAPON, 5409,
		Set.of(ItemID.ABYSSAL_WHIP, ItemID.LEAGUE_3_WHIP, ItemID.BR_ABYSSAL_WHIP)),
	ABYSSAL_WHIP_LAVA(Look::isWhipOld, KitType.WEAPON, 5409, Set.of(ItemID.ABYSSAL_WHIP_LAVA)),
	ABYSSAL_WHIP_ICE(Look::isWhipOld, KitType.WEAPON, 5409, Set.of(ItemID.ABYSSAL_WHIP_ICE)),
	/** This is what people made out of a whip in 2011 and 2012. */
	ABYSSAL_VINE_WHIP(Look::isWhipOld, KitType.WEAPON, 10253, all(ItemID.ABYSSAL_TENTACLE)),
	DRAGON_SCIMITAR_2010(config -> config.dragonScimitarLook() == DragonScimitar.YEAR_2010, KitType.WEAPON,
		OpenRs2.model(OpenRs2.EARLY_2010, 6031), all(ItemID.DRAGON_SCIMITAR)),
	DRAGON_SCIMITAR_2012(config -> config.dragonScimitarLook() == DragonScimitar.YEAR_2012, KitType.WEAPON,
		62348, all(ItemID.DRAGON_SCIMITAR)),
	DRAGON_LONGSWORD(CurseAnimationsConfig::dragonLongswordLook, KitType.WEAPON, 564,
		all(ItemID.DRAGON_LONGSWORD)),
	DRAGON_CLAWS(CurseAnimationsConfig::dragonClawsLook, KitType.WEAPON, Cover.NOTHING, 43660, 43651,
		all(ItemID.DRAGON_CLAWS, ItemID.DEADMAN_BLIGHTED_DRAGON_CLAWS)),
	KORASIS_SWORD(CurseAnimationsConfig::korasiLook, KitType.WEAPON, 57780,
		all(ItemID.VOIDWAKER, ItemID.DEADMAN_BLIGHTED_VOIDWAKER)),
	CHAOTIC_MAUL(CurseAnimationsConfig::chaoticMaulLook, KitType.WEAPON, 56294, all(ItemID.ELDER_MAUL)),
	POLYPORE_STAFF(CurseAnimationsConfig::polyporeStaffLook, KitType.WEAPON, 13417,
		all(ItemID.TOTS, ItemID.TOXIC_TOTS_CHARGED, ItemID.EYE_OF_AYAK)),
	/** This one is only for the player, and not for anyone else. */
	ARMADYL_BATTLESTAFF(config -> config.stormStaff() && config.stormOfArmadyl() != StormSpells.OFF, KitType.WEAPON, 53577,
		all(ItemID.SARADOMIN_STAFF, ItemID.GUTHIX_STAFF, ItemID.ZAMORAK_STAFF, ItemID.NIGHTMARE_STAFF_HARMONISED,
		ItemID.SOTD, ItemID.TOXIC_SOTD_CHARGED)),
	HAND_CANNON(CurseAnimationsConfig::handCannonLook, KitType.WEAPON, 48465,
		all(ItemID.HEAVY_BALLISTA, ItemID.LIGHT_BALLISTA, ItemID.MYQ6_BALLISTA)),
	DRAGONFIRE_SHIELD(CurseAnimationsConfig::dragonfireShieldLook, KitType.SHIELD, 67808,
		Set.of(ItemID.DRAGONFIRE_SHIELD, ItemID.BR_DRAGONFIRE_SHIELD)),
	DRAGONFIRE_SHIELD_UNCHARGED(CurseAnimationsConfig::dragonfireShieldLook, KitType.SHIELD, 67813,
		Set.of(ItemID.DRAGONFIRE_SHIELD_UNCHARGED)),
	TOKHAAR_KAL(config -> config.kilnCapeLook() == KilnCape.LAVA, KitType.CAPE, Cover.NOTHING, 71641, 62582,
		all(ItemID.INFERNAL_CAPE, ItemID.SKILLCAPE_MAX_INFERNALCAPE_DUMMY)),
	/** This is what it was like before July 2012. */
	TOKHAAR_KAL_NO_LAVA(config -> config.kilnCapeLook() == KilnCape.NO_LAVA, KitType.CAPE, Cover.NOTHING,
		OpenRs2.model(OpenRs2.SPRING_2012, 62575), OpenRs2.model(OpenRs2.SPRING_2012, 62582),
		all(ItemID.INFERNAL_CAPE, ItemID.SKILLCAPE_MAX_INFERNALCAPE_DUMMY)),
	ARMADYL_GODSWORD(Look::isGodswordLate, KitType.WEAPON, OpenRs2.model(OpenRs2.AUTUMN_2012, 72125), Set.of(ItemID.AGSG)),
	ARMADYL_GODSWORD_DEADMAN(Look::isGodswordLate, KitType.WEAPON, OpenRs2.model(OpenRs2.AUTUMN_2012, 72125),
		Set.of(ItemID.DEADMAN_AGS, ItemID.DEADMAN_BLIGHTED_AGS)),
	BANDOS_GODSWORD(Look::isGodswordLate, KitType.WEAPON, OpenRs2.model(OpenRs2.AUTUMN_2012, 72113), Set.of(ItemID.BGSG)),
	SARADOMIN_GODSWORD(Look::isGodswordLate, KitType.WEAPON, OpenRs2.model(OpenRs2.AUTUMN_2012, 72116), Set.of(ItemID.SGSG)),
	ZAMORAK_GODSWORD(Look::isGodswordLate, KitType.WEAPON, OpenRs2.model(OpenRs2.AUTUMN_2012, 72111), Set.of(ItemID.ZGSG)),
	EARLY_ARMADYL_GODSWORD(Look::isGodswordEarly, KitType.WEAPON, 27731, Set.of(ItemID.AGSG)),
	EARLY_ARMADYL_GODSWORD_DEADMAN(Look::isGodswordEarly, KitType.WEAPON, 27731,
		Set.of(ItemID.DEADMAN_AGS, ItemID.DEADMAN_BLIGHTED_AGS)),
	EARLY_BANDOS_GODSWORD(Look::isGodswordEarly, KitType.WEAPON, 27726, Set.of(ItemID.BGSG)),
	EARLY_SARADOMIN_GODSWORD(Look::isGodswordEarly, KitType.WEAPON, 27729, Set.of(ItemID.SGSG)),
	EARLY_ZAMORAK_GODSWORD(Look::isGodswordEarly, KitType.WEAPON, 27724, Set.of(ItemID.ZGSG));

	// the game's own colours for the whips that weren't red
	private static final int WHIP_RED = 944;
	private static final int WHIP_YELLOW = 8128;
	private static final int WHIP_BLUE = 36652;
	/** Those of the lava on a cape, with what to make of them, because Old School can't show the texture. */
	private static final Map<Integer, Integer> LAVA = Map.of(65535, 5064, 3958, 6086, 64895, 5064, 64984, 5064);
	// the Armadyl godswords in Deadman mode have other colours
	private static final int HUE_BITS = 10;
	private static final int SATURATION_BITS = 7;
	private static final int SATURATION = 7;
	private static final int COLOURFUL = 2;
	private static final Set<Integer> BLUES = Set.of(40, 42);
	private static final int GOLD = 7;
	private static final int BLOOD = 5 << 7;
	private static final int BEIGE = 5 << 3 | 1;
	private static final int STEEL = 36 << 10;
	private static final int COAL = 0;
	private static final float EARLY_BLOOD = 1.3f;
	private static final float LATE_BLOOD = 0.45f;
	private static final float LATE_COAL = 0.3f;

	/** What else goes out of sight when the player wears it. */
	private enum Cover
	{
		NOTHING, HOOD(KitType.HAIR), HELMET(KitType.HAIR, KitType.JAW), TOP(KitType.ARMS);

		private final Set<KitType> slots;

		Cover(KitType... slots)
		{
			this.slots = Set.of(slots);
		}
	}

	private final Predicate<CurseAnimationsConfig> setting;
	@Getter
	private final KitType slot;
	/** The slots that are empty when the player wears this. */
	@Getter
	private final Set<KitType> covered;
	private final int man;
	private final int woman;
	@Getter
	private final Set<Integer> items;

	/** For something that looks the same on everyone, and doesn't cover anything. */
	Look(Predicate<CurseAnimationsConfig> setting, KitType slot, int model, Set<Integer> items)
	{
		this(setting, slot, Cover.NOTHING, model, model, items);
	}

	Look(Predicate<CurseAnimationsConfig> setting, KitType slot, Cover cover, int man, int woman, Set<Integer> items)
	{
		this.setting = setting;
		this.slot = slot;
		this.covered = cover.slots;
		this.man = man;
		this.woman = woman;
		this.items = items;
	}

	/** @return these items with everything that RuneLite sees as a version of them, for example when they wear off */
	static Set<Integer> all(Integer... items)
	{
		return Arrays.stream(items).map(ItemVariationMapping::map)
			.flatMap(item -> ItemVariationMapping.getVariations(item).stream()).collect(Collectors.toSet());
	}

	private static boolean isGodswordEarly(CurseAnimationsConfig config)
	{
		return config.godswordYears() == Godsword.EARLY;
	}

	private static boolean isGodswordLate(CurseAnimationsConfig config)
	{
		return config.godswordYears() == Godsword.LATE;
	}

	// These two bend. They do that in other places than the ones from Old School, so they only work with the old animations.

	static boolean isWhipOld(CurseAnimationsConfig config)
	{
		return config.whipLook() && config.stances() && config.oldAttacks();
	}

	static boolean isFlailOld(CurseAnimationsConfig config)
	{
		return config.barrowsLook() && config.stances() && config.oldAttacks();
	}

	/** @return the game's own model for this */
	int getModel(Build build)
	{
		return build == Build.MALE ? man : woman;
	}

	/** @return whether a woman holds the one that was made for a man */
	boolean isForMan()
	{
		return man == woman;
	}

	/**
	 * @param colour a colour in its model, in the game's format
	 * @return what it is in this look, which is usually the same
	 */
	int getColour(int colour)
	{
		switch (this)
		{
			case ABYSSAL_WHIP_LAVA:
				return colour == WHIP_RED ? WHIP_YELLOW : colour;
			case ABYSSAL_WHIP_ICE:
				return colour == WHIP_RED ? WHIP_BLUE : colour;
			case EARLY_ARMADYL_GODSWORD_DEADMAN:
				// the steel has the same hue, but there's hardly any colour in it
				return BLUES.contains(colour >> HUE_BITS) && (colour >> SATURATION_BITS & SATURATION) >= COLOURFUL
					? Light.change(BLOOD | colour & Light.LIGHTNESS, EARLY_BLOOD) : colour;
			case ARMADYL_GODSWORD_DEADMAN:
				// the gold becomes red, and the rest is almost black
				return colour >> HUE_BITS == GOLD ? Light.change(BLOOD | colour & Light.LIGHTNESS, LATE_BLOOD)
					: Light.change(COAL | colour & Light.LIGHTNESS, LATE_COAL);
			case BANDOS_GODSWORD:
				// the edge has a texture of metal over a bit of beige, and only the beige would be left
				return colour >> SATURATION_BITS == BEIGE ? STEEL | colour & Light.LIGHTNESS : colour;
			case TOKHAAR_KAL:
				return LAVA.getOrDefault(colour, colour);
			default:
				return colour;
		}
	}

	/** @return whether an item has this look with these settings */
	boolean isOn(CurseAnimationsConfig config, int item)
	{
		return items.contains(item) && setting.test(config);
	}

	/**
	 * @param me whether it's the player, and not someone else
	 * @return the looks of whatever they wear or hold, if they're on in the settings
	 */
	static List<Look> getAll(PlayerComposition composition, CurseAnimationsConfig config, boolean me)
	{
		return Arrays.stream(values())
			.filter(look -> me || look != ARMADYL_BATTLESTAFF)
			.filter(look -> look.isOn(config, composition.getEquipmentId(look.slot)))
			.collect(Collectors.toList());
	}

	/** @return every one of the game's own models that's in here */
	static Set<Integer> getModels()
	{
		return Arrays.stream(values())
			.flatMap(look -> Stream.of(look.man, look.woman))
			.collect(Collectors.toSet());
	}
}
