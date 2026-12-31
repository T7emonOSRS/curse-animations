package com.curseanimations;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

/**
 * Knows what one player wears, and remembers what they've worn lately. Having a look at something new only works while the
 * player isn't doing anything.
 */
@Slf4j
@RequiredArgsConstructor
class Wardrobe
{
	private static final int NONE = -1;
	/** How many outfits to remember. */
	private static final int ROOM = 40;
	/**
	 * How long to wait before trying again if the game was still loading something, in client ticks. That gets longer
	 * every time.
	 */
	private static final int RETRY = 5;
	private static final int LONGEST_RETRY = 250;
	/** How many times to check whether the game shows what's expected, before giving up on that. */
	private static final int CHECKS = 6;
	/** How long to wait before having another look at the inventory, and how many new things to look at each time. */
	private static final int LATER = 50;
	private static final int FEW = 3;

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	private final ItemManager itemManager;
	/** Everyone shares these, because lots of people wear the same things. */
	private final Pieces pieces;
	private final Map<List<Integer>, Outfit> outfits = new LinkedHashMap<>(ROOM, 0.75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<List<Integer>, Outfit> eldest)
		{
			return size() > ROOM;
		}
	};
	/** What the player looks like now, and the outfit that goes with it. */
	private List<Integer> appearance = List.of();
	/** Null if it isn't known yet. */
	@Getter
	@Nullable
	private Outfit outfit;
	/** Whether that's exactly what the player wears. */
	private boolean complete;
	private int wait;
	private int retry;
	/** How many times the outfit still has to be checked. */
	private int checks;
	/** How many things in the inventory were still unknown the last time. */
	private int lastUnknown;

	/**
	 * Has to be called on every client tick.
	 *
	 * @param needed whether to have a look if the player wears something new
	 * @param turn whether it's their turn. There can be a crowd, and having a look takes a moment.
	 */
	void update(Player player, BooleanSupplier needed, boolean turn)
	{
		if (!recognise(player) || !complete && !needed.getAsBoolean())
		{
			return;
		}
		wait = Math.max(0, wait - 1);
		if (!turn)
		{
			return;
		}
		if (!complete)
		{
			findOutfit(player);
		}

		// the rest is too late once the player does something
		if (player.getAnimation() != NONE || wait > 0)
		{
			return;
		}
		boolean own = player == client.getLocalPlayer();
		if (!complete)
		{
			learn(player, Pieces.getWorn(player), own ? Integer.MAX_VALUE : FEW);
			findOutfit(player);
		}
		else if (checks > 0)
		{
			check(player);
		}
		else if (own)
		{
			// have a look at what's in the inventory, so that it isn't new when they put it on in the middle of a fight
			wait = learn(player, getSpares(), FEW) == 0 ? LATER : wait;
		}
	}

	/** @return whether there's still something to have a look at */
	boolean isWaitingForTurn()
	{
		return wait <= 1 && (!complete || checks > 0);
	}

	/** During a fight, there's no time to have a look at anything new. Something like it will do until there is. */
	private void findOutfit(Player player)
	{
		Outfit created = create(player, pieces.getFitting(player, true));
		if (created != null)
		{
			setOutfit(created);
		}
		else if (outfit == null)
		{
			outfit = create(player, pieces.getFitting(player, false));
		}
	}

	/** @return how many of these things are still unknown */
	private int learn(Player player, List<Map.Entry<KitType, Integer>> things, int most)
	{
		int unknown = pieces.learn(client, player, things, most);
		if (unknown != lastUnknown)
		{
			lastUnknown = unknown;
			retry = RETRY; // there's something new, or it's getting somewhere
		}
		waitLonger();
		return unknown;
	}

	/**
	 * Notices it if the player wears something else.
	 *
	 * @return false if they look like a monster at the moment
	 */
	private boolean recognise(Player player)
	{
		if (!Skeleton.hasOne(player))
		{
			outfit = null;
			complete = false;
			appearance = List.of();
			return false;
		}

		List<Integer> now = getAppearance(player.getPlayerComposition());
		if (!now.equals(appearance))
		{
			appearance = now;
			outfit = outfits.get(now);
			complete = outfit != null;
			wait = 0;
			retry = RETRY;
			checks = CHECKS;
			lastUnknown = 0;
		}
		return true;
	}

	@Nullable
	private Outfit create(Player player, @Nullable Fitting fitting)
	{
		OldLibrary library = oldFiles.getLibrary();
		return fitting == null ? null : Outfit.create(fitting, getGear(player, library),
			Weapon.of(player.getPlayerComposition(), config, isMe(player)),
			isBow(player), library);
	}

	private void setOutfit(Outfit created)
	{
		outfit = created;
		complete = true;
		outfits.put(appearance, created);
	}

	/** Makes sure that this is what the game shows. If it isn't, the player stays the way they are. */
	private void check(Player player)
	{
		Model model = player.getModel();
		if (model != null && outfit != null && outfit.getSkeleton().fits(model))
		{
			checks = 0;
			retry = RETRY;
			return;
		}

		waitLonger(); // it could just be loading
		checks--;
		if (checks == CHECKS / 2)
		{
			// maybe it was loading when it had to show the pieces, so have another look at those
			pieces.forget(player);
			outfits.clear();
			outfit = null;
			complete = false;
			retry = RETRY;
		}
		else if (checks == 0)
		{
			log.debug("The game shows something else");
		}
	}

	/** @return everything in the inventory that the player could put on */
	private List<Map.Entry<KitType, Integer>> getSpares()
	{
		List<Map.Entry<KitType, Integer>> spares = new ArrayList<>();
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		for (Item item : inventory == null ? new Item[0] : inventory.getItems())
		{
			ItemStats stats = item.getId() == NONE ? null : itemManager.getItemStats(item.getId());
			ItemEquipmentStats equipment = stats == null ? null : stats.getEquipment();
			if (equipment != null && equipment.getSlot() < KitType.values().length)
			{
				KitType slot = KitType.values()[equipment.getSlot()];
				spares.add(Map.entry(slot, PlayerComposition.ITEM_OFFSET + item.getId()));
			}
		}
		return spares;
	}

	private void waitLonger()
	{
		wait = retry;
		retry = Math.min(2 * retry, LONGEST_RETRY);
	}

	/** @return what to draw instead of what the player wears */
	private List<Gear> getGear(Player player, @Nullable OldLibrary library)
	{
		PlayerComposition composition = player.getPlayerComposition();
		Build build = Build.of(player);
		List<Gear> all = new ArrayList<>();
		if (library != null)
		{
			for (Look look : Look.getAll(composition, config, isMe(player)))
			{
				all.add(OldGear.create(look, library.getModel(look.getModel(build)), build, composition));
			}
		}
		return all;
	}

	/** @return whether the player wears or holds something that has another look */
	boolean isChanged(Player player)
	{
		return hasOldFiles() && isInOldFiles(player);
	}

	/** @return whether the player wears or holds something that looks different with the old files */
	boolean isInOldFiles(Player player)
	{
		return !Look.getAll(player.getPlayerComposition(), config, isMe(player)).isEmpty();
	}

	/** @return whether the player holds a bow. Everything else for ranged that takes both hands counts too. */
	boolean isBow(Player player)
	{
		int weapon = player.getPlayerComposition().getEquipmentId(KitType.WEAPON);
		ItemStats stats = weapon < 0 ? null : itemManager.getItemStats(weapon);
		return HitStyles.isRanged(stats) && stats.getEquipment().isTwoHanded();
	}

	private boolean isMe(Player player)
	{
		return player == client.getLocalPlayer();
	}

	/** @return whether the old files are there */
	boolean hasOldFiles()
	{
		return oldFiles.getLibrary() != null;
	}

	private static List<Integer> getAppearance(PlayerComposition composition)
	{
		List<Integer> appearance = new ArrayList<>();
		for (int part : composition.getEquipmentIds())
		{
			appearance.add(part);
		}
		for (int colour : composition.getColors())
		{
			appearance.add(colour);
		}
		appearance.add(composition.getGender());
		return appearance;
	}

	/** For when it's all going to look different. */
	void clear()
	{
		outfits.clear();
		appearance = List.of();
		outfit = null;
		complete = false;
	}
}
