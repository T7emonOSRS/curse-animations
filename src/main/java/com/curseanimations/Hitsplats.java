package com.curseanimations;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Shows hitsplats the way they were in 2012: a bar with an icon next to it.
 * <p>
 * RuneLite can't turn off the game's own ones. So this makes their pictures see-through and paints over the numbers,
 * which the game still draws. The plugin Hitsplat Styles by Mark7625 showed how to do that, and where they are.
 */
@Singleton
class Hitsplats extends Overlay
{
	/** The game can show this many on someone at the same time. This is how far each of them is from the middle. */
	private static final int[][] PLACES = {{0, 0}, {0, -20}, {-15, -10}, {15, -10}, {0, 20}};
	/** The last place is for healing, because the game doesn't show that. */
	private static final int HEAL = 4;
	/** How long the game shows them, in client ticks. */
	private static final int LENGTH = 70;
	/** After that, they fade away for this long. */
	private static final int FADE = 10;
	/** The middle of the game's numbers is this far to the right of the place that it's drawn at, and below it. */
	private static final int MIDDLE = 1;
	/** Where the middle of the pictures is, from the top. */
	private static final int BAR_MIDDLE = 10;
	private static final int ICON_MIDDLE = 12;
	/** How wide each piece of a bar is. */
	private static final int PIECE = 4;
	private static final String BLOCK = HitBar.getPicture(4466);
	private static final Font NORMAL = new Font(307, 7, new int[]{7, 7, 7, 7, 7, 7, 7, 7, 7, 7});
	private static final Font HIGHEST = new Font(591, 19, new int[]{8, 6, 8, 8, 8, 8, 7, 8, 8, 7});
	/** The pictures of all hitsplats that this can replace. */
	private static final int[] PICTURES = {SpriteID.Hitmark.HITSPLAT_BLUE_MISS, SpriteID.Hitmark._9, SpriteID.Hitmark._1,
		SpriteID.Hitmark._10, SpriteID.Hitmark._24, SpriteID.Hitmark._27, SpriteID.Hitmark.HITSPLAT_GREEN_POISON,
		SpriteID.Hitmark.HITSPLAT_DARK_GREEN_VENOM, SpriteID.Hitmark._3, SpriteID.Hitmark._12, SpriteID.Hitmark._35,
		SpriteID.Hitmark.BURN_DAMAGE};
	private static final Set<Integer> BLOCKS = Set.of(HitsplatID.BLOCK_ME, HitsplatID.BLOCK_OTHER);
	/** The game has another height for a few monsters, and RuneLite doesn't say that: first and last number, and height. */
	private static final int[][] HEIGHTS = {{123, 123, 470}, {240, 240, 459}, {1338, 1339, 50}, {2030, 2032, 380},
		{5874, 5875, 459}, {5877, 5877, 459}, {7656, 7657, 340}, {7664, 7664, 340}, {13505, 13508, 350},
		{13528, 13530, 365}, {13599, 13606, 460}, {14938, 14938, 50}, {15111, 15111, 140}, {15113, 15113, 140},
		{15438, 15439, 200}, {15733, 15733, 300}, {15734, 15735, 200}};

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	private final HitStyles styles;
	/** What everyone was hit with, by place. A place is null if nothing has been there yet. */
	private final Map<Actor, Hit[]> hits = new HashMap<>();
	/** What this shows instead of the game's own pictures, or null if it doesn't. */
	@Nullable
	private SpritePixels nothing;

	@Inject
	private Hitsplats(Client client, CurseAnimationsConfig config, OldFiles oldFiles, HitStyles styles)
	{
		this.client = client;
		this.config = config;
		this.oldFiles = oldFiles;
		this.styles = styles;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
	}

	static List<String> getPictures()
	{
		List<String> pictures = new ArrayList<>(HitBar.getPictures());
		pictures.addAll(HitStyle.getPictures());
		pictures.add(BLOCK);
		for (int i = 0; i < NORMAL.widths.length; i++)
		{
			pictures.add(NORMAL.getPicture(i));
			pictures.add(HIGHEST.getPicture(i));
		}
		return pictures;
	}

	private boolean isOn()
	{
		return config.hitsplats() && oldFiles.getLibrary() != null;
	}

	/**
	 * Hides the game's own pictures, or brings them back.
	 *
	 * @return whether that changed. The game only looks at it when the player logs in.
	 */
	boolean update()
	{
		if (isOn() == (nothing != null))
		{
			return false;
		}

		if (nothing == null)
		{
			nothing = client.createSpritePixels(new int[]{0}, 1, 1);
			Arrays.stream(PICTURES).forEach(picture -> client.getSpriteOverrides().putIfAbsent(picture, nothing));
		}
		else
		{
			restore();
		}
		return true;
	}

	void restore()
	{
		Arrays.stream(PICTURES).forEach(picture -> client.getSpriteOverrides().remove(picture, nothing));
		nothing = null;
		clear();
	}

	void clear()
	{
		hits.clear();
		styles.clear();
	}

	void remove(Actor actor)
	{
		hits.remove(actor);
	}

	/** Has to be called for every hitsplat, also those that stay the way they are. They take up a place too. */
	void add(Actor actor, Hitsplat hitsplat)
	{
		int type = hitsplat.getHitsplatType();
		HitBar bar = HitBar.of(type);
		boolean high = config.orangeFrom() > 0 && hitsplat.getAmount() >= config.orangeFrom();
		if (high && HitBar.isMine(type) && actor != client.getLocalPlayer())
		{
			bar = HitBar.ORANGE;
		}
		// a poison or something like that doesn't have an icon
		boolean attack = bar == HitBar.ORANGE || HitBar.isMine(type) || type == HitsplatID.DAMAGE_OTHER;
		Hit[] places = hits.computeIfAbsent(actor, a -> new Hit[PLACES.length]);
		places[findPlace(places)] = new Hit(hitsplat.getDisappearsOnGameCycle(), bar, attack ? styles.get(actor) : null,
			BLOCKS.contains(type), hitsplat.isOthers(), hitsplat.getAmount());
	}

	/** For when the player's hitpoints go up. */
	void heal(int amount)
	{
		hits.computeIfAbsent(client.getLocalPlayer(), player -> new Hit[PLACES.length])[HEAL] =
			new Hit(client.getGameCycle() + LENGTH, HitBar.PURPLE, null, false, false, amount);
	}

	/** The game takes the first free place after the last one that's in use, or else the one that's free the soonest. */
	private int findPlace(Hit[] places)
	{
		int now = client.getGameCycle();
		int last = -1;
		int soonest = 0;
		for (int i = 0; i < HEAL; i++)
		{
			last = isThere(places[i], now) ? i : last;
			soonest = places[i] == null || places[soonest] != null && places[i].end < places[soonest].end ? i : soonest;
		}
		for (int i = 1; i <= HEAL; i++)
		{
			int place = (last + i) % HEAL;
			if (!isThere(places[place], now))
			{
				return place;
			}
		}
		return soonest;
	}

	private static boolean isThere(@Nullable Hit hit, int now)
	{
		return hit != null && hit.end > now;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		int now = client.getGameCycle();
		hits.values().removeIf(places -> Arrays.stream(places).noneMatch(hit -> isThere(hit, now - FADE)));
		OldLibrary library = oldFiles.getLibrary();
		if (!isOn() || library == null)
		{
			return null;
		}

		Composite before = graphics.getComposite();
		hits.forEach((actor, places) ->
		{
			Point middle = getMiddle(actor);
			// first all icons and then all bars, so the numbers stay readable
			for (int i = 0; i < 2 * places.length && middle != null; i++)
			{
				int[] place = PLACES[i % places.length];
				Hit hit = places[i % places.length];
				if (isThere(hit, now - FADE) && hit.end - LENGTH <= now)
				{
					float left = Math.min(1, (hit.end + FADE - now) / (float) FADE);
					graphics.setComposite(AlphaComposite.SrcOver.derive(left));
					new Painter(graphics, library, hit, middle.getX() + place[0] + MIDDLE, middle.getY() + place[1] + MIDDLE)
						.paint(i < places.length);
				}
			}
		});
		graphics.setComposite(before);
		return null;
	}

	/** @return where the game draws the first one, or null if that isn't on the screen */
	@Nullable
	private Point getMiddle(Actor actor)
	{
		if (actor.getWorldView() == null)
		{
			return null;
		}

		int height = actor.getLogicalHeight();
		if (actor instanceof NPC)
		{
			int id = ((NPC) actor).getComposition().getId();
			height = Arrays.stream(HEIGHTS).filter(row -> id >= row[0] && id <= row[1]).mapToInt(row -> row[2])
				.findFirst().orElse(height);
		}
		int ground = Perspective.getFootprintTileHeight(client, actor.getLocalLocation(), actor.getWorldView().getPlane(),
			actor.getFootprintSize());
		return Perspective.localToCanvas(client, actor.getLocalLocation().getWorldView(), actor.getLocalLocation().getX(),
			actor.getLocalLocation().getY(), ground - (height + actor.getAnimationHeightOffset()) / 2);
	}

	@RequiredArgsConstructor
	private static class Hit
	{
		/** When the game stops showing it, in its own count of client ticks. */
		private final int end;
		/** Null if there's no number, or if it stays the way it is. */
		@Nullable
		private final HitBar bar;
		@Nullable
		private final HitStyle style;
		private final boolean block;
		/** Whether the player has nothing to do with it. */
		private final boolean dim;
		private final int amount;
	}

	/** Paints one with the middle of its number at some point. */
	@RequiredArgsConstructor
	private static class Painter
	{
		private final Graphics2D graphics;
		private final OldLibrary library;
		private final Hit hit;
		private final int x;
		private final int y;

		private void paint(boolean icon)
		{
			if (hit.bar == null)
			{
				if (icon && hit.block)
				{
					draw(BLOCK, x - ICON_MIDDLE, y - ICON_MIDDLE);
				}
				return;
			}

			Font font = hit.bar == HitBar.ORANGE ? HIGHEST : NORMAL;
			int[] digits = String.valueOf(hit.amount).chars().map(digit -> digit - '0').toArray();
			int width = Arrays.stream(digits).map(digit -> font.widths[digit]).sum();
			int count = (width + PIECE - 1) / PIECE;
			int left = x - count * PIECE / 2;
			if (icon)
			{
				if (hit.style != null)
				{
					draw(hit.style.getIcon(), left - PIECE - 2 * ICON_MIDDLE - 1, y - ICON_MIDDLE);
				}
				return;
			}

			String[] pieces = hit.bar.getPieces(hit.dim);
			for (int i = -1; i <= count; i++)
			{
				draw(pieces[i < 0 ? 0 : i < count ? 1 : 2], left + i * PIECE, y - BAR_MIDDLE);
			}
			int at = x - width / 2;
			for (int digit : digits)
			{
				draw(font.getPicture(digit), at, y - font.middle);
				at += font.widths[digit];
			}
		}

		private void draw(String picture, int left, int top)
		{
			graphics.drawImage(library.getPicture(picture).getImage(), left, top, null);
		}
	}

	/** The numbers of 2012. */
	@RequiredArgsConstructor
	private static class Font
	{
		private static final String PICTURE = "graphics/%d/%d.png";

		private final int id;
		/** Where the middle of a digit is in its picture, from the top. */
		private final int middle;
		/** How far to go after each digit. */
		private final int[] widths;

		private String getPicture(int digit)
		{
			return String.format(PICTURE, id, '0' + digit);
		}
	}
}
