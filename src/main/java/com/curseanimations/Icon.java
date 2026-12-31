package com.curseanimations;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.gameval.ItemID;

/**
 * The pictures that items had in the inventory in 2012. All numbers are from the game's files of that time.
 */
enum Icon
{
	AHRIMS_HOOD(Look.AHRIMS_HOOD, 28348, new IconView(1081, 315, 141, 0, 3, 12)),
	AHRIMS_STAFF(Look.AHRIMS_STAFF, 29328, new IconView(2350, 305, 155, 0, 0, 0)),
	AHRIMS_ROBETOP(Look.AHRIMS_ROBETOP, 28865, new IconView(1608, 456, 0, 0, 2, 5)),
	AHRIMS_ROBESKIRT(Look.AHRIMS_ROBESKIRT, 28745, new IconView(1616, 318, 138, 0, -3, -20)),
	DHAROKS_HELM(Look.DHAROKS_HELM, 28296, new IconView(750, 186, 189, 0, -3, -10)),
	DHAROKS_GREATAXE(Look.DHAROKS_GREATAXE, 29321, new IconView(1850, 271, 25, 0, 0, 40)),
	DHAROKS_PLATEBODY(Look.DHAROKS_PLATEBODY, 28743, new IconView(1872, 567, 6, 0, 0, 0)),
	DHAROKS_PLATELEGS(Look.DHAROKS_PLATELEGS, 28909, new IconView(1488, 291, 195, 0, 4, -19)),
	GUTHANS_HELM(Look.GUTHANS_HELM, 28300, new IconView(980, 240, 229, 0, 1, -58)),
	GUTHANS_WARSPEAR(Look.GUTHANS_WARSPEAR, 28445, new IconView(1470, 176, 116, 0, -2, -16)),
	GUTHANS_PLATEBODY(Look.GUTHANS_PLATEBODY, 28742, new IconView(1560, 354, 186, 0, 3, 13)),
	GUTHANS_CHAINSKIRT(Look.GUTHANS_CHAINSKIRT, 28879, new IconView(1280, 291, 195, 0, -1, 42)),
	KARILS_COIF(Look.KARILS_COIF, 28352, new IconView(1118, 348, 0, 0, 3, 33)),
	KARILS_CROSSBOW(Look.KARILS_CROSSBOW, 28443, new IconView(1250, 288, 888, 0, -4, 39)),
	KARILS_LEATHERTOP(Look.KARILS_LEATHERTOP, 28304, new IconView(1340, 567, 6, 0, 0, -5)),
	KARILS_LEATHERSKIRT(Look.KARILS_LEATHERSKIRT, 28927, new IconView(1447, 291, 195, 0, -1, 22)),
	TORAGS_HELM(Look.TORAGS_HELM, 28294, new IconView(848, 171, 183, 0, 5, -16)),
	TORAGS_HAMMERS(Look.TORAGS_HAMMERS, 28937, new IconView(1620, 272, 1212, 0, -16, -9)),
	TORAGS_PLATEBODY(Look.TORAGS_PLATEBODY, 28919, new IconView(1744, 435, 2021, 0, -1, 0)),
	TORAGS_PLATELEGS(Look.TORAGS_PLATELEGS, 28915, new IconView(1616, 231, 54, 0, 7, -57)),
	VERACS_HELM(Look.VERACS_HELM, 28288, new IconView(860, 189, 67, 0, 3, -14)),
	VERACS_FLAIL(Look.VERACS_FLAIL, 29356, new IconView(1440, 272, 352, 0, 0, 32)),
	VERACS_BRASSARD(Look.VERACS_BRASSARD, 28905, new IconView(1250, 363, 375, 0, -12, 22)),
	VERACS_PLATESKIRT(Look.VERACS_PLATESKIRT, 28740, new IconView(1382, 291, 195, 0, -3, -13)),
	ABYSSAL_WHIP(Look.ABYSSAL_WHIP, 5412, new IconView(840, 280, 0, 0, -2, 56)),
	ABYSSAL_WHIP_LAVA(Look.ABYSSAL_WHIP_LAVA, 5412, new IconView(840, 280, 0, 0, -2, 56)),
	ABYSSAL_WHIP_ICE(Look.ABYSSAL_WHIP_ICE, 5412, new IconView(840, 280, 0, 0, -2, 56)),
	ABYSSAL_VINE_WHIP(Look.ABYSSAL_VINE_WHIP, 10247, new IconView(848, 324, 1808, 0, 5, 38)),
	DRAGON_SCIMITAR_2012(Look.DRAGON_SCIMITAR_2012, 6033, new IconView(1824, 566, 0, 0, 3, -1)),
	KORASIS_SWORD(Look.KORASIS_SWORD, 60831, new IconView(1744, 330, 1505, 0, 0, 0)),
	CHAOTIC_MAUL(Look.CHAOTIC_MAUL, 54286, new IconView(1447, 525, 350, 40, 5, 3)),
	POLYPORE_STAFF(Look.POLYPORE_STAFF, 13426, new IconView(3750, 1454, 997, 1145, 0, 8)),
	DRAGONFIRE_SHIELD(Look.DRAGONFIRE_SHIELD, 67554,
		new IconView(1513, 364, 215, 148, 4, 8)),
	DRAGONFIRE_SHIELD_UNCHARGED(Look.DRAGONFIRE_SHIELD_UNCHARGED, 67552,
		new IconView(1513, 364, 215, 148, 4, 8)),
	TOKHAAR_KAL(Look.TOKHAAR_KAL, 62592, new IconView(1616, 339, 192, 0, -4, 0)),
	TOKHAAR_KAL_NO_LAVA(Look.TOKHAAR_KAL_NO_LAVA, OpenRs2.model(OpenRs2.SPRING_2012, 62592),
		new IconView(1616, 339, 192, 0, -4, 0)),
	DRAGON_SCIMITAR_2010(Look.DRAGON_SCIMITAR_2010, OpenRs2.model(OpenRs2.EARLY_2010, 6033),
		new IconView(1513, 566, 0, 0, 3, -1)),
	ARMADYL_BATTLESTAFF(Look.ARMADYL_BATTLESTAFF, 58945, new IconView(2925, 450, 1330, 1, 1, -5)),
	HAND_CANNON(Look.HAND_CANNON, 48512, new IconView(1579, 539, 1805, 0, -13, 11)),
	DRAGON_LONGSWORD(Look.DRAGON_LONGSWORD, 2834, new IconView(1579, 459, 377, 0, 5, -7)),
	DRAGON_CLAWS(Look.DRAGON_CLAWS, 44590, new IconView(789, 240, 60, 0, -1, -23)),
	ARMADYL_GODSWORD(Look.ARMADYL_GODSWORD, OpenRs2.model(OpenRs2.AUTUMN_2012, 72217),
		new IconView(2000, 228, 1985, 0, 5, -55)),
	ARMADYL_GODSWORD_DEADMAN(Look.ARMADYL_GODSWORD_DEADMAN, OpenRs2.model(OpenRs2.AUTUMN_2012, 72217),
		new IconView(2000, 228, 1985, 0, 5, -55)),
	BANDOS_GODSWORD(Look.BANDOS_GODSWORD, OpenRs2.model(OpenRs2.AUTUMN_2012, 75206),
		new IconView(1616, 192, 1161, 0, -18, 75)),
	SARADOMIN_GODSWORD(Look.SARADOMIN_GODSWORD, OpenRs2.model(OpenRs2.AUTUMN_2012, 72115),
		new IconView(2050, 222, 1958, 0, 0, -28)),
	ZAMORAK_GODSWORD(Look.ZAMORAK_GODSWORD, OpenRs2.model(OpenRs2.AUTUMN_2012, 72891),
		new IconView(2128, 243, 1964, 0, 0, 0)),
	EARLY_ARMADYL_GODSWORD(Look.EARLY_ARMADYL_GODSWORD, 28162, new IconView(1957, 444, 498, 0, 1, -8)),
	EARLY_ARMADYL_GODSWORD_DEADMAN(Look.EARLY_ARMADYL_GODSWORD_DEADMAN, 28162, new IconView(1957, 444, 498, 0, 1, -8)),
	EARLY_BANDOS_GODSWORD(Look.EARLY_BANDOS_GODSWORD, 28154, new IconView(1957, 378, 478, 0, -1, -1)),
	EARLY_SARADOMIN_GODSWORD(Look.EARLY_SARADOMIN_GODSWORD, 28151, new IconView(1957, 384, 466, 0, -1, -1)),
	EARLY_ZAMORAK_GODSWORD(Look.EARLY_ZAMORAK_GODSWORD, 28167, new IconView(1957, 405, 475, 0, -1, -1)),
	/** Flasks had six doses, and potions have four. So a full potion is a full flask. */
	FLASK_6(CurseAnimationsConfig::flasks, 61732, new IconView(804, 131, 198, 0, 1, -1),
		ItemID._4DOSE2ATTACK, ItemID._4DOSE2STRENGTH, ItemID._4DOSEPOTIONOFSARADOMIN, ItemID._4DOSE2RESTORE,
		ItemID._4DOSE2COMBAT, ItemID._4DOSEDIVINEATTACK, ItemID._4DOSEDIVINESTRENGTH, ItemID._4DOSEDIVINECOMBAT,
		ItemID.BLIGHTED_4DOSE2RESTORE, ItemID.BR_4DOSEPOTIONOFSARADOMIN, ItemID.BR_4DOSE2RESTORE,
		ItemID.BR_4DOSE2COMBAT, ItemID.SANFEW_SALVE_4_DOSE, ItemID.BR_SANFEW_SALVE_4_DOSE, ItemID._4DOSERANGERSPOTION,
		ItemID.BR_4DOSERANGERSPOTION, ItemID._4DOSEDIVINERANGE, ItemID._4DOSE1MAGIC, ItemID._4DOSEDIVINEMAGIC),
	FLASK_5(CurseAnimationsConfig::flasks, 61729, new IconView(804, 131, 198, 0, 1, -1),
		ItemID._3DOSE2ATTACK, ItemID._3DOSE2STRENGTH, ItemID._3DOSEPOTIONOFSARADOMIN, ItemID._3DOSE2RESTORE,
		ItemID._3DOSE2COMBAT, ItemID._3DOSEDIVINEATTACK, ItemID._3DOSEDIVINESTRENGTH, ItemID._3DOSEDIVINECOMBAT,
		ItemID.BLIGHTED_3DOSE2RESTORE, ItemID.BR_3DOSEPOTIONOFSARADOMIN, ItemID.BR_3DOSE2RESTORE,
		ItemID.BR_3DOSE2COMBAT, ItemID.SANFEW_SALVE_3_DOSE, ItemID.BR_SANFEW_SALVE_3_DOSE, ItemID._3DOSERANGERSPOTION,
		ItemID.BR_3DOSERANGERSPOTION, ItemID._3DOSEDIVINERANGE, ItemID._3DOSE1MAGIC, ItemID._3DOSEDIVINEMAGIC),
	FLASK_3(CurseAnimationsConfig::flasks, 61727, new IconView(804, 131, 198, 0, 1, -1),
		ItemID._2DOSE2ATTACK, ItemID._2DOSE2STRENGTH, ItemID._2DOSEPOTIONOFSARADOMIN, ItemID._2DOSE2RESTORE,
		ItemID._2DOSE2COMBAT, ItemID._2DOSEDIVINEATTACK, ItemID._2DOSEDIVINESTRENGTH, ItemID._2DOSEDIVINECOMBAT,
		ItemID.BLIGHTED_2DOSE2RESTORE, ItemID.BR_2DOSEPOTIONOFSARADOMIN, ItemID.BR_2DOSE2RESTORE,
		ItemID.BR_2DOSE2COMBAT, ItemID.SANFEW_SALVE_2_DOSE, ItemID.BR_SANFEW_SALVE_2_DOSE, ItemID._2DOSERANGERSPOTION,
		ItemID.BR_2DOSERANGERSPOTION, ItemID._2DOSEDIVINERANGE, ItemID._2DOSE1MAGIC, ItemID._2DOSEDIVINEMAGIC),
	FLASK_1(CurseAnimationsConfig::flasks, 61812, new IconView(804, 131, 198, 0, 1, -1),
		ItemID._1DOSE2ATTACK, ItemID._1DOSE2STRENGTH, ItemID._1DOSEPOTIONOFSARADOMIN, ItemID._1DOSE2RESTORE,
		ItemID._1DOSE2COMBAT, ItemID._1DOSEDIVINEATTACK, ItemID._1DOSEDIVINESTRENGTH, ItemID._1DOSEDIVINECOMBAT,
		ItemID.BLIGHTED_1DOSE2RESTORE, ItemID.BR_1DOSEPOTIONOFSARADOMIN, ItemID.BR_1DOSE2RESTORE,
		ItemID.BR_1DOSE2COMBAT, ItemID.SANFEW_SALVE_1_DOSE, ItemID.BR_SANFEW_SALVE_1_DOSE, ItemID._1DOSERANGERSPOTION,
		ItemID.BR_1DOSERANGERSPOTION, ItemID._1DOSEDIVINERANGE, ItemID._1DOSE1MAGIC, ItemID._1DOSEDIVINEMAGIC),
	ROCKTAIL(CurseAnimationsConfig::rocktails, 48728, new IconView(1332, 499, 1926, 0, 3, 0),
		ItemID.ANGLERFISH, ItemID.BLIGHTED_ANGLERFISH, ItemID.BR_ANGLERFISH),
	VECNA_SKULL(CurseAnimationsConfig::vecnaSkull, 64555, new IconView(1040, 148, 175, 0, 0, -3), ItemID.IMBUED_HEART);

	/** The colour of whatever is in a flask. Every potion has its own. */
	private static final int LIQUID = 33715;
	private static final int COLOUR = 0xFFFF;

	/** There are stars around divine potions. These are the normal potions that go with those. */
	private static final Map<Integer, Integer> DIVINE = Map.ofEntries(
		Map.entry(ItemID._4DOSEDIVINEATTACK, ItemID._4DOSE2ATTACK),
		Map.entry(ItemID._3DOSEDIVINEATTACK, ItemID._3DOSE2ATTACK),
		Map.entry(ItemID._2DOSEDIVINEATTACK, ItemID._2DOSE2ATTACK),
		Map.entry(ItemID._1DOSEDIVINEATTACK, ItemID._1DOSE2ATTACK),
		Map.entry(ItemID._4DOSEDIVINESTRENGTH, ItemID._4DOSE2STRENGTH),
		Map.entry(ItemID._3DOSEDIVINESTRENGTH, ItemID._3DOSE2STRENGTH),
		Map.entry(ItemID._2DOSEDIVINESTRENGTH, ItemID._2DOSE2STRENGTH),
		Map.entry(ItemID._1DOSEDIVINESTRENGTH, ItemID._1DOSE2STRENGTH),
		Map.entry(ItemID._4DOSEDIVINECOMBAT, ItemID._4DOSE2COMBAT),
		Map.entry(ItemID._3DOSEDIVINECOMBAT, ItemID._3DOSE2COMBAT),
		Map.entry(ItemID._2DOSEDIVINECOMBAT, ItemID._2DOSE2COMBAT),
		Map.entry(ItemID._1DOSEDIVINECOMBAT, ItemID._1DOSE2COMBAT),
		Map.entry(ItemID._4DOSEDIVINERANGE, ItemID._4DOSERANGERSPOTION),
		Map.entry(ItemID._3DOSEDIVINERANGE, ItemID._3DOSERANGERSPOTION),
		Map.entry(ItemID._2DOSEDIVINERANGE, ItemID._2DOSERANGERSPOTION),
		Map.entry(ItemID._1DOSEDIVINERANGE, ItemID._1DOSERANGERSPOTION),
		Map.entry(ItemID._4DOSEDIVINEMAGIC, ItemID._4DOSE1MAGIC),
		Map.entry(ItemID._3DOSEDIVINEMAGIC, ItemID._3DOSE1MAGIC),
		Map.entry(ItemID._2DOSEDIVINEMAGIC, ItemID._2DOSE1MAGIC),
		Map.entry(ItemID._1DOSEDIVINEMAGIC, ItemID._1DOSE1MAGIC));

	/** Whether an item has this picture with these settings. */
	private final BiPredicate<CurseAnimationsConfig, Integer> isOn;
	/** The gear that it's a picture of, or null for something else. */
	@Nullable
	private final Look look;
	/** The game's own model. */
	private final int model;
	@Getter
	private final IconView view;

	/** For gear. */
	Icon(Look look, int model, IconView view)
	{
		this.isOn = (config, item) -> look.isOn(config, item) && config.inventoryLook();
		this.look = look;
		this.model = model;
		this.view = view;
	}

	Icon(Predicate<CurseAnimationsConfig> setting, int model, IconView view, Integer... items)
	{
		Set<Integer> all = Set.of(items);
		this.isOn = (config, item) -> all.contains(item) && setting.test(config);
		this.look = null;
		this.model = model;
		this.view = view;
	}

	/** @return the picture for an item, or null if it stays the way it is */
	@Nullable
	static Icon of(int item, CurseAnimationsConfig config)
	{
		for (Icon icon : values())
		{
			if (icon.isOn.test(config, item))
			{
				return icon;
			}
		}
		return null;
	}

	/** @return the same potion without stars around it, or null if there aren't any */
	@Nullable
	static Integer getWithoutStars(int item)
	{
		return DIVINE.get(item);
	}

	/**
	 * @param item what it's a picture of
	 * @param library the old files, or null without those
	 * @return what's in the picture, or null if that isn't loaded
	 */
	@Nullable
	Mesh createMesh(Client client, int item, OldLibrary library)
	{
		if (look != null)
		{
			return OldGear.createItem(library.getModel(model), look::getColour, Light.forIcon(0, 0));
		}

		// potions keep their own colour, and the blighted ones are darker
		ItemComposition composition = client.getItemDefinition(item);
		short[] colours = composition.getColorToReplaceWith();
		return OldGear.createItem(library.getModel(model),
			colour -> colours != null && colour == LIQUID ? colours[0] & COLOUR : colour,
			Light.forIcon(composition.getAmbient(), composition.getContrast()));
	}

	/** @return every one of the game's own models that's in here */
	static Set<Integer> getModels()
	{
		return Arrays.stream(values()).map(icon -> icon.model).collect(Collectors.toSet());
	}
}
