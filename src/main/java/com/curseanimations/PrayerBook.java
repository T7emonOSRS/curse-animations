package com.curseanimations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HeadIcon;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

/**
 * Swaps the icons in the prayer book for the ones of the curses.
 */
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class PrayerBook
{
	private static final int SIZE = 30;
	/** The first icon above your head that's only a background, after all the real ones. */
	private static final int EMPTY = 22;
	/** How bright the game makes a prayer that's off. */
	private static final float DARK = 0.22f;
	private static final int NOTHING = 0;
	/** Where the icons of 2012 for Turmoil are in the archive. */
	private static final String TURMOIL = "graphics/2321/0.png";
	private static final String TURMOIL_OFF = "graphics/2347/0.png";

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	/** What this has put into the prayer book, and what was there before, by the number of the icon it replaces. */
	private final Map<Integer, SpritePixels> added = new HashMap<>();
	private final Map<Integer, SpritePixels> replaced = new HashMap<>();

	/**
	 * Puts in the icons that are on in the settings, and takes out the rest.
	 *
	 * @return false if it's too early for that, because the game is still starting up
	 */
	boolean update()
	{
		if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
		{
			return false;
		}

		restore();
		for (OverheadCurse curse : OverheadCurse.values())
		{
			if (config.prayerBookIcons() && curse.showsIcon(config))
			{
				replace(getPrayer(curse, true), getIcon(curse, true));
				replace(getPrayer(curse, false), getIcon(curse, false));
			}
		}
		OldLibrary library = oldFiles.getLibrary();
		if (config.prayerBookIcons() && library != null)
		{
			SpritePixels on = library.getPicture(TURMOIL).toSprite(client);
			SpritePixels off = library.getPicture(TURMOIL_OFF).toSprite(client);
			if (config.piety())
			{
				replace(SpriteID.Prayeron.PIETY, on);
				replace(SpriteID.Prayeroff.PIETY_DISABLED, off);
			}
			if (config.zeal())
			{
				replace(SpriteID.Prayeron.ZEAL, on);
				replace(SpriteID.Prayeroff.ZEAL_DISABLED, off);
			}
		}
		client.getWidgetSpriteCache().reset(); // or the game keeps showing the ones that it has already loaded
		return true;
	}

	static List<String> getPictures()
	{
		return List.of(TURMOIL, TURMOIL_OFF);
	}

	void restore()
	{
		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		added.forEach((prayer, icon) ->
		{
			// unless another plugin has changed it since
			if (overrides.get(prayer) == icon)
			{
				overrides.remove(prayer);
				if (replaced.get(prayer) != null)
				{
					overrides.put(prayer, replaced.get(prayer));
				}
			}
		});
		added.clear();
		replaced.clear();
		client.getWidgetSpriteCache().reset();
	}

	/**
	 * @param on whether it's the one for when the prayer is on
	 * @return the number of the icon that a curse replaces
	 */
	private static int getPrayer(OverheadCurse curse, boolean on)
	{
		switch (curse)
		{
			case DEFLECT_MELEE:
				return on ? SpriteID.Prayeron.PROTECT_FROM_MELEE : SpriteID.Prayeroff.PROTECT_FROM_MELEE_DISABLED;
			case DEFLECT_MISSILES:
				return on ? SpriteID.Prayeron.PROTECT_FROM_MISSILES : SpriteID.Prayeroff.PROTECT_FROM_MISSILES_DISABLED;
			case DEFLECT_MAGIC:
				return on ? SpriteID.Prayeron.PROTECT_FROM_MAGIC : SpriteID.Prayeroff.PROTECT_FROM_MAGIC_DISABLED;
			default:
				return on ? SpriteID.Prayeron.SMITE : SpriteID.Prayeroff.SMITE_DISABLED;
		}
	}

	private SpritePixels getIcon(OverheadCurse curse, boolean on)
	{
		OldLibrary library = oldFiles.getLibrary();
		if (library != null)
		{
			return library.getPicture(curse.getOldBookIcon(on)).toSprite(client);
		}

		// these were made for the Ruinous Powers, and look almost the same as those of the old deflect curses
		switch (curse)
		{
			case DEFLECT_MELEE:
				return load(on ? SpriteID.IconPrayerZaros01_30x30.DAMPEN_MELEE : SpriteID.IconPrayerZaros02_30x30._7);
			case DEFLECT_MISSILES:
				return load(on ? SpriteID.IconPrayerZaros01_30x30.DAMPEN_RANGED : SpriteID.IconPrayerZaros02_30x30._6);
			case DEFLECT_MAGIC:
				return load(on ? SpriteID.IconPrayerZaros01_30x30.DAMPEN_MAGIC : SpriteID.IconPrayerZaros02_30x30._5);
			default:
				return createSoulSplitIcon(on ? 1 : DARK);
		}
	}

	private void replace(int prayer, SpritePixels icon)
	{
		if (icon != null)
		{
			replaced.put(prayer, client.getSpriteOverrides().put(prayer, icon));
			added.put(prayer, icon);
		}
	}

	private SpritePixels load(int icon)
	{
		SpritePixels[] icons = client.getSprites(client.getIndexSprites(), icon, 0);
		return icons == null ? null : icons[0];
	}

	/** The game doesn't have this one, so it's made out of the icon above your head, without the round background. */
	private SpritePixels createSoulSplitIcon(float brightness)
	{
		SpritePixels[] icons = client.getSprites(client.getIndexSprites(), SpriteID.HEADICONS_PRAYER, 0);
		if (icons == null || icons.length <= EMPTY)
		{
			return null;
		}

		SpritePixels icon = icons[HeadIcon.SOUL_SPLIT.ordinal()];
		int[] background = icons[EMPTY].getPixels();
		int[] pixels = new int[SIZE * SIZE];
		int left = (SIZE - icon.getWidth()) / 2;
		int top = (SIZE - icon.getHeight()) / 2;
		for (int i = 0; i < icon.getPixels().length; i++)
		{
			int colour = icon.getPixels()[i];
			if (colour != NOTHING && (i >= background.length || colour != background[i]))
			{
				pixels[(top + i / icon.getWidth()) * SIZE + left + i % icon.getWidth()] = darken(colour, brightness);
			}
		}
		return client.createSpritePixels(pixels, SIZE, SIZE);
	}

	private static int darken(int colour, float brightness)
	{
		int red = Math.round((colour >> 16 & 0xFF) * brightness);
		int green = Math.round((colour >> 8 & 0xFF) * brightness);
		int blue = Math.round((colour & 0xFF) * brightness);
		return Math.max(1, red << 16 | green << 8 | blue); // 0 would be see-through
	}
}
