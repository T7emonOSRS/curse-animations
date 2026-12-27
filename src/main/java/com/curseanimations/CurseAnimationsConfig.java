package com.curseanimations;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("curse-animations")
public interface CurseAnimationsConfig extends Config
{
	@ConfigSection(
		name = "Turmoil",
		description = "Electricity between your fists",
		position = 1
	)
	String TURMOIL = "turmoil";

	@ConfigSection(
		name = "Berserker",
		description = "Orbs that spiral up around you",
		position = 2
	)
	String BERSERKER = "berserker";

	@Range(max = 60_000)
	@Units(Units.MILLISECONDS)
	@ConfigItem(
		keyName = "flickTime",
		name = "Ignore flicking",
		description = "Only play if the prayer has been off for at least this long. Set to 0 to play every time.",
		position = 0
	)
	default int flickTime()
	{
		return 600;
	}

	@ConfigItem(
		keyName = "piety",
		name = "Play on Piety",
		description = "Play Turmoil when Piety turns on",
		section = TURMOIL,
		position = 1
	)
	default boolean piety()
	{
		return true;
	}

	@ConfigItem(
		keyName = "zeal",
		name = "Play on Zeal",
		description = "Play Turmoil when Zeal turns on",
		section = TURMOIL,
		position = 2
	)
	default boolean zeal()
	{
		return true;
	}

	@ConfigItem(
		keyName = "electricityColour",
		name = "Colour",
		description = "Colour of the electricity",
		section = TURMOIL,
		position = 3
	)
	default Color electricityColour()
	{
		return new Color(165, 215, 255);
	}

	@ConfigItem(
		keyName = "preserve",
		name = "Play on Preserve",
		description = "Play Berserker when Preserve turns on",
		section = BERSERKER,
		position = 1
	)
	default boolean preserve()
	{
		return true;
	}

	@ConfigItem(
		keyName = "rapidHeal",
		name = "Play on Rapid Heal",
		description = "Play Berserker when Rapid Heal turns on",
		section = BERSERKER,
		position = 2
	)
	default boolean rapidHeal()
	{
		return true;
	}

	@ConfigItem(
		keyName = "orbColour",
		name = "Colour",
		description = "Colour of the orbs",
		section = BERSERKER,
		position = 3
	)
	default Color orbColour()
	{
		return new Color(112, 0, 155);
	}
}
