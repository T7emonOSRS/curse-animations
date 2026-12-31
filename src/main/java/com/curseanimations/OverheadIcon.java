package com.curseanimations;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.api.BufferProvider;
import net.runelite.api.Client;
import net.runelite.api.HeadIcon;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Swaps the prayer icon above the player's head for the one of a curse.
 * <p>
 * RuneLite can't tell the game to draw another icon there. So this remembers what's on the screen above the player right
 * before the game draws the icon. Right after, it looks for the icon and paints the other one in its place. If it can't
 * find the icon, everything stays the way it is.
 */
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class OverheadIcon
{
	/** The game draws these icons above a point that's this far over the player's model. */
	private static final int OVER_HEAD = 15;
	/** How far above that point the icon can be, in pixels. There can be a hitpoints bar, a name and a skull in between. */
	private static final int HIGHEST = 150;
	/** The point can be off by this many pixels. */
	private static final int MARGIN = 3;
	/** How much of the icon has to be in sight to recognise it. */
	private static final float RECOGNISABLE = 0.6f;
	/** It's enough to look at one in this many pixels for that. */
	private static final int SAMPLE = 7;
	private static final int RGB = 0xFFFFFF;
	private static final int NOTHING = 0;

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	private final List<Overlay> overlays = List.of(
		new Step(OverlayLayer.ABOVE_SCENE, Overlay.PRIORITY_HIGHEST, this::remember),
		new Step(OverlayLayer.UNDER_WIDGETS, Overlay.PRIORITY_LOW, this::swap));
	private final Map<HeadIcon, SpritePixels> icons = new HashMap<>();
	/** The icons of 2012, and the old files that they're from. */
	private final Map<OverheadCurse, SpritePixels> oldIcons = new EnumMap<>(OverheadCurse.class);
	@Nullable
	private OldLibrary library;
	/** The part of the screen where the icon can be, and what was there before the game drew it. */
	private Rectangle area;
	private int[] before;
	/** The curse to show, or null if the icon should stay the way it is. */
	@Nullable
	private OverheadCurse curse;

	/** @return the two halves of this. The game draws the icon in between. */
	List<Overlay> getOverlays()
	{
		return overlays;
	}

	private void remember()
	{
		curse = null;
		Player player = client.getLocalPlayer();
		OverheadCurse wanted = player == null ? null : OverheadCurse.of(player.getOverheadIcon());
		if (wanted == null || !wanted.showsIcon(config))
		{
			return;
		}

		SpritePixels icon = getIcon(wanted.getPrayerIcon());
		Point point = Perspective.localToCanvas(client, player.getLocalLocation(), player.getWorldView().getPlane(),
			player.getLogicalHeight() + OVER_HEAD);
		if (icon == null || point == null)
		{
			return;
		}

		BufferProvider screen = client.getBufferProvider();
		area = new Rectangle(point.getX() - icon.getMaxWidth() / 2 - MARGIN, point.getY() - HIGHEST,
			icon.getMaxWidth() + 2 * MARGIN, HIGHEST).intersection(new Rectangle(screen.getWidth(), screen.getHeight()));
		if (area.isEmpty())
		{
			return;
		}

		curse = wanted;
		before = new int[area.width * area.height];
		for (int y = 0; y < area.height; y++)
		{
			System.arraycopy(screen.getPixels(), (area.y + y) * screen.getWidth() + area.x, before, y * area.width, area.width);
		}
	}

	private void swap()
	{
		BufferProvider screen = client.getBufferProvider();
		if (curse == null || area.x + area.width > screen.getWidth() || area.y + area.height > screen.getHeight())
		{
			return;
		}

		SpritePixels prayerIcon = getIcon(curse.getPrayerIcon());
		SpritePixels curseIcon = getCurseIcon();
		int[] pixels = screen.getPixels();
		int[] prayerPixels = prayerIcon.getPixels();
		// from the bottom up, because that's where it usually is
		for (int y = area.y + area.height - prayerIcon.getHeight(); y >= area.y; y--)
		{
			for (int x = area.x; x <= area.x + area.width - prayerIcon.getWidth(); x++)
			{
				if (isThere(pixels, screen.getWidth(), prayerPixels, prayerIcon.getWidth(), x, y))
				{
					paint(screen, prayerIcon, curseIcon, x - prayerIcon.getOffsetX(), y - prayerIcon.getOffsetY());
					return;
				}
			}
		}
	}

	private static boolean isThere(int[] screen, int screenWidth, int[] icon, int iconWidth, int left, int top)
	{
		int visible = 0;
		int hidden = 0;
		for (int i = 0; i < icon.length; i += SAMPLE)
		{
			if (icon[i] == NOTHING)
			{
				continue;
			}

			int pixel = screen[(top + i / iconWidth) * screenWidth + left + i % iconWidth];
			if ((pixel & RGB) == (icon[i] & RGB))
			{
				visible++;
			}
			else if (++hidden > icon.length / SAMPLE * (1 - RECOGNISABLE))
			{
				return false; // no need to look any further
			}
		}
		return visible > (visible + hidden) * RECOGNISABLE;
	}

	/**
	 * Paints one icon over the other, and what was behind it where the new icon is smaller. Anything that's in front of
	 * the icon stays there.
	 */
	private void paint(BufferProvider screen, SpritePixels from, SpritePixels to, int left, int top)
	{
		int[] pixels = screen.getPixels();
		for (int y = 0; y < from.getMaxHeight(); y++)
		{
			for (int x = 0; x < from.getMaxWidth(); x++)
			{
				if (!area.contains(left + x, top + y))
				{
					continue;
				}

				int i = (top + y) * screen.getWidth() + left + x;
				int behind = before[(top + y - area.y) * area.width + left + x - area.x];
				int old = getPixel(from, x, y);
				int current = getPixel(to, x, y);
				boolean inFront = old == NOTHING ? pixels[i] != behind : (pixels[i] & RGB) != old;
				if (!inFront)
				{
					pixels[i] = current == NOTHING ? behind : ~RGB | current;
				}
			}
		}
	}

	private static int getPixel(SpritePixels icon, int x, int y)
	{
		int column = x - icon.getOffsetX();
		int row = y - icon.getOffsetY();
		boolean inside = column >= 0 && column < icon.getWidth() && row >= 0 && row < icon.getHeight();
		return inside ? icon.getPixels()[row * icon.getWidth() + column] & RGB : NOTHING;
	}

	private SpritePixels getCurseIcon()
	{
		OldLibrary now = oldFiles.getLibrary();
		if (now != library)
		{
			library = now;
			oldIcons.clear();
		}
		return now == null ? getIcon(curse.getIcon())
			: oldIcons.computeIfAbsent(curse, c -> now.getPicture(c.getOldIcon()).toSprite(client));
	}

	/** @return null if the game hasn't loaded it yet */
	private SpritePixels getIcon(HeadIcon icon)
	{
		if (icons.isEmpty())
		{
			SpritePixels[] all = client.getSprites(client.getIndexSprites(), SpriteID.HEADICONS_PRAYER, 0);
			for (int i = 0; all != null && i < Math.min(all.length, HeadIcon.values().length); i++)
			{
				icons.put(HeadIcon.values()[i], all[i]);
			}
		}
		return icons.get(icon);
	}

	private static class Step extends Overlay
	{
		private final Runnable step;

		private Step(OverlayLayer layer, float priority, Runnable step)
		{
			this.step = step;
			setPosition(OverlayPosition.DYNAMIC);
			setLayer(layer);
			setPriority(priority);
		}

		@Override
		public Dimension render(Graphics2D graphics)
		{
			step.run();
			return null;
		}
	}
}
