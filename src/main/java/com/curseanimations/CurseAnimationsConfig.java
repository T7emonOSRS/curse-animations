package com.curseanimations;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(CurseAnimationsConfig.GROUP)
public interface CurseAnimationsConfig extends Config
{
	String GROUP = "curse-animations";
	String OLD_FILES = "oldFiles";

	@ConfigSection(
		name = "Prayers",
		description = "Turmoil, Berserker, Deflect and Soul Split",
		position = 3,
		closedByDefault = true
	)
	String PRAYERS = "prayers";

	@ConfigSection(
		name = "Fighting",
		description = "How people stood and attacked from 2009 to 2012",
		position = 4,
		closedByDefault = true
	)
	String FIGHTING = "fighting";

	@ConfigSection(
		name = "Weapons",
		description = "Which weapons are their old selves: how they look, how people hold them and how they attack",
		position = 5,
		closedByDefault = true
	)
	String WEAPONS = "weapons";

	@ConfigSection(
		name = "Armour, shields and capes",
		description = "Which armour, shields and capes have their old look",
		position = 6,
		closedByDefault = true
	)
	String ARMOUR = "armour";

	@ConfigSection(
		name = "Spells",
		description = "Old spells",
		position = 7,
		closedByDefault = true
	)
	String SPELLS = "spells";

	@ConfigSection(
		name = "Hitsplats",
		description = "The bars with numbers when someone is hit or healed",
		position = 8,
		closedByDefault = true
	)
	String HITSPLATS_SECTION = "hitsplatsSection";

	@ConfigSection(
		name = "Inventory",
		description = "The pictures of items in your inventory, bank and equipment",
		position = 9,
		closedByDefault = true
	)
	String INVENTORY = "inventory";

	@ConfigItem(
		keyName = OLD_FILES,
		name = "Use the original files",
		description = "Downloads the game's own models, animations and icons from two public archives, on GitHub and<br>"
			+ "OpenRS2, once (12 MB). Without them, only the prayers change.",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = 0
	)
	default boolean oldFiles()
	{
		return false;
	}

	@ConfigItem(
		keyName = "others",
		name = "Show it on other people",
		description = "Other people also wear, hold and use their gear the old way, up to 40 of them at once.<br>"
			+ "Only you can see that. It needs the GPU plugin or 117 HD.",
		position = 1
	)
	default boolean others()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hdEffects",
		name = "HD effects",
		description = "Adds a glow, light on the floor and sparks to the animations. The originals didn't have these.",
		position = 2
	)
	default boolean hdEffects()
	{
		return false;
	}

	@ConfigItem(
		keyName = "piety",
		name = "Turmoil on Piety",
		description = "Play Turmoil when Piety turns on",
		section = PRAYERS,
		position = 0
	)
	default boolean piety()
	{
		return true;
	}

	@ConfigItem(
		keyName = "zeal",
		name = "Turmoil on Zeal",
		description = "Play Turmoil when Zeal turns on",
		section = PRAYERS,
		position = 1
	)
	default boolean zeal()
	{
		return true;
	}

	@ConfigItem(
		keyName = "electricityColour",
		name = "Turmoil colour",
		description = "Colour of the electricity",
		section = PRAYERS,
		position = 2
	)
	default Color electricityColour()
	{
		return new Color(165, 215, 255);
	}

	@ConfigItem(
		keyName = "preserve",
		name = "Berserker on Preserve",
		description = "Play Berserker when Preserve turns on",
		section = PRAYERS,
		position = 3
	)
	default boolean preserve()
	{
		return true;
	}

	@ConfigItem(
		keyName = "rapidHeal",
		name = "Berserker on Rapid Heal",
		description = "Play Berserker when Rapid Heal turns on",
		section = PRAYERS,
		position = 4
	)
	default boolean rapidHeal()
	{
		return true;
	}

	@ConfigItem(
		keyName = "orbColour",
		name = "Berserker colour",
		description = "Colour of the orbs",
		section = PRAYERS,
		position = 5
	)
	default Color orbColour()
	{
		return new Color(112, 0, 155);
	}

	@ConfigItem(
		keyName = "deflectAnimation",
		name = "Deflect when you block",
		description = "Swing your arm, with a streak of light, when a hit does no damage while a protection prayer is on",
		section = PRAYERS,
		position = 6
	)
	default boolean deflectAnimation()
	{
		return true;
	}

	@ConfigItem(
		keyName = "deflectIcons",
		name = "Deflect icons",
		description = "Show the deflect curses above your head, instead of the protection prayers",
		section = PRAYERS,
		position = 7
	)
	default boolean deflectIcons()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soulSplitAnimation",
		name = "Soul Split when you hit",
		description = "Send out a soul when you damage something while Smite is on. It comes back to you, but it doesn't heal.",
		section = PRAYERS,
		position = 8
	)
	default boolean soulSplitAnimation()
	{
		return true;
	}

	@ConfigItem(
		keyName = "soulSplitIcon",
		name = "Soul Split icon",
		description = "Show Soul Split above your head, instead of Smite",
		section = PRAYERS,
		position = 9
	)
	default boolean soulSplitIcon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "prayerBookIcons",
		name = "Prayer book icons",
		description = "Also show the icons of the prayers that are on here in your prayer book",
		section = PRAYERS,
		position = 10
	)
	default boolean prayerBookIcons()
	{
		return true;
	}

	@Range(max = 60_000)
	@Units(Units.MILLISECONDS)
	@ConfigItem(
		keyName = "flickTime",
		name = "Ignore flicking",
		description = "Only play if the prayer has been off for at least this long. Set to 0 to play every time.",
		section = PRAYERS,
		position = 11
	)
	default int flickTime()
	{
		return 600;
	}

	@ConfigItem(
		keyName = "stances",
		name = "Stances",
		description = "Stand, walk and run the old way with the weapons that are on below",
		section = FIGHTING,
		position = 0
	)
	default boolean stances()
	{
		return true;
	}

	@ConfigItem(
		keyName = "oldAttacks",
		name = "Attacks",
		description = "Attack and block the old way with the weapons that are on below",
		section = FIGHTING,
		position = 1
	)
	default boolean oldAttacks()
	{
		return true;
	}

	@ConfigItem(
		keyName = "specials",
		name = "Special attacks",
		description = "The old special attacks of the godswords, the Voidwaker, the dragon longsword and dragon claws",
		section = FIGHTING,
		position = 2
	)
	default boolean specials()
	{
		return true;
	}

	@ConfigItem(
		keyName = "bowShot",
		name = "Bow shot",
		description = "Draw your bow all the way back to your ear when you shoot",
		section = FIGHTING,
		position = 3
	)
	default boolean bowShot()
	{
		return true;
	}

	@ConfigItem(
		keyName = "goliathGloves",
		name = "Goliath gloves",
		description = "Attack like someone with Goliath gloves, either when you punch and kick, or with every melee<br>"
			+ "weapon. Special attacks stay the way they are, and so do ranged and magic.",
		section = FIGHTING,
		position = 4
	)
	default GoliathGloves goliathGloves()
	{
		return GoliathGloves.UNARMED;
	}

	@ConfigItem(
		keyName = "whipLook",
		name = "Abyssal whip",
		description = "The old abyssal whip, and the vine whip instead of the tentacle. It needs the old stances and attacks.",
		section = WEAPONS,
		position = 0
	)
	default boolean whipLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dragonScimitarLook",
		name = "Dragon scimitar",
		description = "The year that your dragon scimitar is from",
		section = WEAPONS,
		position = 1
	)
	default DragonScimitar dragonScimitarLook()
	{
		return DragonScimitar.YEAR_2012;
	}

	@ConfigItem(
		keyName = "dragonLongswordLook",
		name = "Dragon longsword",
		description = "The dragon longsword of 2012, also instead of the Bounty Hunter version",
		section = WEAPONS,
		position = 2
	)
	default boolean dragonLongswordLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dragonClawsLook",
		name = "Dragon claws",
		description = "The dragon claws of 2012, also instead of the Bounty Hunter version",
		section = WEAPONS,
		position = 3
	)
	default boolean dragonClawsLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "korasiLook",
		name = "Voidwaker",
		description = "Korasi's sword instead of the Voidwaker",
		section = WEAPONS,
		position = 4
	)
	default boolean korasiLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "godswordYears",
		name = "Godswords",
		description = "The looks that the godswords with an ornament kit have. The others stay the way they are.",
		section = WEAPONS,
		position = 5
	)
	default Godsword godswordYears()
	{
		return Godsword.LATE;
	}

	@ConfigItem(
		keyName = "chaoticMaulLook",
		name = "Elder maul",
		description = "A chaotic maul instead of the elder maul",
		section = WEAPONS,
		position = 6
	)
	default boolean chaoticMaulLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "handCannonLook",
		name = "Ballistas",
		description = "The hand cannon instead of a ballista, with its shots",
		section = WEAPONS,
		position = 7
	)
	default boolean handCannonLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "polyporeStaffLook",
		name = "Tridents",
		description = "A polypore staff instead of the tridents and the Eye of Ayak",
		section = WEAPONS,
		position = 8
	)
	default boolean polyporeStaffLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "barrowsLook",
		name = "Barrows equipment",
		description = "The Barrows armour and weapons of 2012",
		section = ARMOUR,
		position = 0
	)
	default boolean barrowsLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dragonfireShieldLook",
		name = "Dragonfire shield",
		description = "The dragonfire shield from March 2012 on",
		section = ARMOUR,
		position = 1
	)
	default boolean dragonfireShieldLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "kilnCapeLook",
		name = "Infernal cape",
		description = "The TokHaar-Kal from the Fight Kiln instead of the infernal cape. It had lava from July 2012 on.",
		section = ARMOUR,
		position = 2
	)
	default KilnCape kilnCapeLook()
	{
		return KilnCape.LAVA;
	}

	@ConfigItem(
		keyName = "stormSpells",
		name = "Storm of Armadyl",
		description = "Which of your spells look like Storm of Armadyl. Those of other people stay the way they are.",
		section = SPELLS,
		position = 0
	)
	default StormSpells stormOfArmadyl()
	{
		return StormSpells.OFF;
	}

	@ConfigItem(
		keyName = "stormStaff",
		name = "Armadyl battlestaff",
		description = "If you've chosen spells for Storm of Armadyl, also hold the staff that it needed. That's instead of a<br>"
			+ "god staff, a harmonised Nightmare staff or a staff of the dead. Only on yourself.",
		section = SPELLS,
		position = 1
	)
	default boolean stormStaff()
	{
		return true;
	}

	@ConfigItem(
		keyName = "iceBall",
		name = "Ball of Ice Barrage",
		description = "Show the ball of ice for every Ice Barrage that hits. In 2012, it was only for someone who was frozen<br>"
			+ "already, but plugins can't show who is frozen.",
		section = SPELLS,
		position = 2
	)
	default boolean iceBall()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hitsplats",
		name = "Hitsplats of 2012",
		description = "Show hits as a bar with an icon for melee, ranged or magic next to it, and your heals as a purple bar.<br>"
			+ "Log out and back in after you turn this on or off.",
		section = HITSPLATS_SECTION,
		position = 0
	)
	default boolean hitsplats()
	{
		return true;
	}

	@Range(max = 999)
	@ConfigItem(
		keyName = "orangeFrom",
		name = "Orange hits from",
		description = "Max hits are always orange. Fill in a number to make your other hits orange too, from that number on.<br>"
			+ "For example, 64 if your max hit is 70. 0 is for max hits only.",
		section = HITSPLATS_SECTION,
		position = 1
	)
	default int orangeFrom()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "inventoryLook",
		name = "Weapons and armour",
		description = "Show the weapons and armour that are on above the old way here too",
		section = INVENTORY,
		position = 0
	)
	default boolean inventoryLook()
	{
		return true;
	}

	@ConfigItem(
		keyName = "flasks",
		name = "Flasks",
		description = "Show the potions that people fight with as flasks: super attack, strength, combat and restore,<br>"
			+ "ranging and magic potions, Saradomin brews and Sanfew serums. A full potion is a full flask, even<br>"
			+ "though those had 6 doses.",
		section = INVENTORY,
		position = 1
	)
	default boolean flasks()
	{
		return true;
	}

	@ConfigItem(
		keyName = "rocktails",
		name = "Rocktails",
		description = "Show anglerfish as rocktails",
		section = INVENTORY,
		position = 2
	)
	default boolean rocktails()
	{
		return true;
	}

	@ConfigItem(
		keyName = "vecnaSkull",
		name = "Vecna skull",
		description = "Show the imbued heart as a Vecna skull",
		section = INVENTORY,
		position = 3
	)
	default boolean vecnaSkull()
	{
		return true;
	}
}
