package com.curseanimations;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.ItemComposition;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.ItemQuantityMode;
import net.runelite.api.widgets.Widget;

/**
 * Swaps the pictures of items in the inventory, the bank and so on for the ones that they had in 2012.
 * <p>
 * The game draws every picture only once, and then uses it wherever that item is. So this paints over it as soon as the
 * game has one. Dragging, the white line around a selected item and everything else then work the way they always do.
 */
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class Icons
{
	/** Where the items are, in every window that has any. */
	private static final int[] WINDOWS = {
		InterfaceID.Inventory.ITEMS, InterfaceID.Wornitems.UNIVERSE, InterfaceID.Equipment.UNIVERSE,
		InterfaceID.EquipmentSide.ITEMS, InterfaceID.Bankmain.ITEMS, InterfaceID.Bankside.UNIVERSE,
		InterfaceID.BankDepositbox.UNIVERSE, InterfaceID.SharedBank.ITEMS, InterfaceID.SharedBankSide.ITEMS,
		InterfaceID.Shopmain.ITEMS, InterfaceID.Shopside.ITEMS, InterfaceID.Trademain.UNIVERSE,
		InterfaceID.Tradeside.SIDE_LAYER, InterfaceID.Tradeconfirm.UNIVERSE, InterfaceID.GeOffers.UNIVERSE,
		InterfaceID.GeOffersSide.ITEMS, InterfaceID.GePricechecker.UNIVERSE, InterfaceID.GePricecheckerSide.ITEMS,
		InterfaceID.RaidsStoragePrivate.ITEMS, InterfaceID.RaidsStorageShared.ITEMS, InterfaceID.RaidsStorageSide.ITEMS,
		InterfaceID.WildernessLootingbag.ITEMS, InterfaceID.Deathkeep.UNIVERSE, InterfaceID.GravestoneRetrieval.ITEMS,
		InterfaceID.GravestoneGeneric.UNIVERSE
	};
	private static final int NONE = -1;
	/** The colour of the shadow under items in all of those. */
	private static final int SHADOW = 0x333333;
	private static final int SELECTED = 2;
	/** Items on a banknote are this much further away. */
	private static final float ON_NOTE = 1.5f;
	/** Selected items are a bit further away too, so that there's room for the white line. */
	private static final float WHEN_SELECTED = 1.04f;

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	/** The pictures of the game that have been painted over. */
	private final Set<int[]> painted = Collections.newSetFromMap(new WeakHashMap<>());
	/** The items of which RuneLite's own pictures have been painted over too. */
	private final Set<Integer> known = new HashSet<>();
	/** What was drawn before, by item and by how far away it is. */
	private final Map<String, int[]> drawn = new HashMap<>();
	@Nullable
	private IconPainter painter;

	/** Has to be called before the game draws the screen. */
	void update()
	{
		if (client.getGameState() != GameState.LOGGED_IN
			|| !config.inventoryLook() && !config.flasks() && !config.rocktails())
		{
			return;
		}

		double brightness = client.getTextureProvider().getBrightness();
		if (painter == null || painter.getBrightness() != brightness)
		{
			painter = new IconPainter(brightness);
			drawn.clear();
		}
		for (int window : WINDOWS)
		{
			Widget widget = client.getWidget(window);
			if (widget != null && !widget.isHidden())
			{
				paintAll(widget);
			}
		}
	}

	/** Lets the game draw its own pictures again. Those that are still on in the settings come back on the next frame. */
	void clear()
	{
		if (client.getGameState().getState() >= GameState.LOGIN_SCREEN.getState())
		{
			client.getItemSpriteCache().reset();
		}
		painted.clear();
		known.clear();
		drawn.clear();
	}

	private void paintAll(Widget widget)
	{
		if (widget.getItemId() != NONE)
		{
			paint(widget);
		}
		int top = widget.getScrollY();
		int bottom = top + widget.getHeight();
		for (Widget[] children : new Widget[][]{widget.getStaticChildren(), widget.getDynamicChildren()})
		{
			for (Widget child : children)
			{
				// a bank can have hundreds of items, but only some of those are in sight
				boolean inSight = child.getRelativeY() < bottom && child.getRelativeY() + child.getHeight() > top;
				if (!child.isSelfHidden() && inSight)
				{
					paintAll(child);
				}
			}
		}
	}

	private void paint(Widget widget)
	{
		int item = widget.getItemId();
		ItemComposition composition = client.getItemDefinition(item);
		boolean onNote = composition.getNote() != NONE;
		int shown = onNote ? composition.getLinkedNoteId()
			: composition.getPlaceholderTemplateId() != NONE ? composition.getPlaceholderId()
			: item;
		Icon icon = Icon.of(shown, config);
		if (icon == null || oldFiles.getLibrary() == null)
		{
			return;
		}

		int note = onNote ? composition.getNote() : NONE;
		int amount = widget.getItemQuantity();
		int mode = widget.getItemQuantityMode();
		paint(icon, item, shown, note, amount, widget.getBorderType(), SHADOW, mode);
		if (client.isWidgetSelected())
		{
			paint(icon, item, shown, note, amount, SELECTED, SHADOW, mode);
			paint(icon, item, shown, note, amount, SELECTED, 0, mode);
		}
		if (known.add(item))
		{
			// other plugins ask for these, and RuneLite remembers them
			paint(icon, item, shown, note, 1, 1, SpritePixels.DEFAULT_SHADOW_COLOR, ItemQuantityMode.NEVER);
			paint(icon, item, shown, note, 1, 1, 0, ItemQuantityMode.NEVER);
		}
	}

	/**
	 * Paints over one of the game's pictures, if that hasn't been done yet.
	 *
	 * @param item what the game has a picture of
	 * @param shown what's in it: the same, unless it's a banknote or an empty place in the bank
	 * @param note the empty banknote that it's on, or -1
	 */
	private void paint(Icon icon, int item, int shown, int note, int amount, int border, int shadow, int mode)
	{
		int[] pixels = getPixels(item, amount, border, shadow, mode);
		if (pixels == null || painted.contains(pixels))
		{
			return;
		}

		int[] picture = getPicture(icon, shown, note != NONE ? ON_NOTE : border == SELECTED ? WHEN_SELECTED : 1);
		int[] paper = note == NONE ? null : getPixels(note, 1, border, shadow, ItemQuantityMode.NEVER);
		if (picture == null || note != NONE && paper == null)
		{
			return; // it isn't loaded yet
		}

		picture = Arrays.copyOf(picture, picture.length);
		IconPainter.finish(picture, note == NONE ? border : 1, note == NONE ? shadow : 0);
		if (paper != null)
		{
			int[] together = Arrays.copyOf(paper, paper.length);
			IconPainter.cover(together, picture);
			picture = together;
		}

		// how many there are is part of the picture
		int[] plain = mode == ItemQuantityMode.NEVER ? null
			: getPixels(item, amount, border, shadow, ItemQuantityMode.NEVER);
		if (plain != null && !painted.contains(plain))
		{
			for (int i = 0; i < picture.length; i++)
			{
				picture[i] = pixels[i] == plain[i] ? picture[i] : pixels[i];
			}
		}
		System.arraycopy(picture, 0, pixels, 0, pixels.length);
		painted.add(pixels);
	}

	/** @return the pixels of the picture that the game itself uses, or null if it's still loading that */
	@Nullable
	private int[] getPixels(int item, int amount, int border, int shadow, int mode)
	{
		SpritePixels sprite = client.createItemSprite(item, amount, border, shadow, mode, false,
			Constants.CLIENT_DEFAULT_ZOOM);
		boolean usual = sprite != null && sprite.getPixels().length == IconPainter.WIDTH * IconPainter.HEIGHT;
		return usual ? sprite.getPixels() : null;
	}

	@Nullable
	private int[] getPicture(Icon icon, int item, float further)
	{
		String key = item + " " + further;
		int[] picture = drawn.get(key);
		if (picture == null)
		{
			OldLibrary library = oldFiles.getLibrary();
			int[] stars = getStars(item);
			if (library == null || stars == null)
			{
				return null;
			}
			picture = painter.draw(icon.createMesh(client, item, library), icon.getView(), further);
			if (further != ON_NOTE)
			{
				IconPainter.cover(stars, picture);
				picture = stars;
			}
			drawn.put(key, picture);
		}
		return picture;
	}

	/**
	 * Divine potions have stars around them, which are the only difference with normal ones. So those have to stay.
	 *
	 * @return only the stars from the game's own picture, or null if it's still loading that
	 */
	@Nullable
	private int[] getStars(int item)
	{
		Integer plain = Icon.getWithoutStars(item);
		if (plain == null)
		{
			return new int[IconPainter.WIDTH * IconPainter.HEIGHT];
		}

		int[] pixels = getPixels(item, 1, 0, 0, ItemQuantityMode.NEVER);
		int[] potion = getPixels(plain, 1, 0, 0, ItemQuantityMode.NEVER);
		if (pixels == null || potion == null)
		{
			return null;
		}

		// the two potions aren't exactly the same size, so leave out what's right next to it
		int[] wider = Arrays.copyOf(potion, potion.length);
		IconPainter.finish(wider, 1, 0);
		int[] stars = new int[pixels.length];
		for (int i = 0; i < stars.length; i++)
		{
			stars[i] = wider[i] == 0 ? pixels[i] : 0;
		}
		return stars;
	}
}
