package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemVariationMapping;

/**
 * Remembers what everything that the player wears looks like by itself. That's enough to know what they look like with any
 * combination of those, also in the middle of a fight, when there's no time to have a look at them.
 */
@Singleton
class Pieces
{
	private static final int NOTHING = 0;
	/** How many to remember. */
	private static final int ROOM = 600;
	private static final KitType[] SLOTS = KitType.values();

	private final Map<List<Integer>, Piece> pieces = new LinkedHashMap<>(ROOM, 0.75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<List<Integer>, Piece> eldest)
		{
			return size() > ROOM;
		}
	};

	/** Something that the player wears, by itself. */
	static class Piece
	{
		final Mesh mesh;
		final Part[] parts;
		/** The order in which the game adds the points to those of other things: first the ones that faces go between. */
		final int[] order;
		/** Whether its own model says which layer every face is in. */
		final boolean layered;

		Piece(Mesh mesh, Part[] parts, boolean layered)
		{
			this.mesh = mesh;
			this.parts = parts;
			this.layered = layered;
			IntStream ends = IntStream.range(0, mesh.getFaceCount())
				.flatMap(face -> Arrays.stream(mesh.corners).mapToInt(corner -> corner[face]));
			this.order = IntStream.concat(ends, IntStream.range(0, parts.length)).distinct().toArray();
		}
	}

	/**
	 * Has a look at whatever is new. This only works while the player isn't doing anything.
	 *
	 * @param things the slot and the game's own number of each, for this player
	 * @param most how many to look at now, because each of them takes a moment
	 * @return how many of them are still unknown, which can also be because the game is loading them
	 */
	int learn(Client client, Player player, Collection<Map.Entry<KitType, Integer>> things, int most)
	{
		List<Map.Entry<KitType, Integer>> unknown = new ArrayList<>();
		for (Map.Entry<KitType, Integer> thing : things)
		{
			if (!pieces.containsKey(getKey(player, thing.getKey(), thing.getValue())))
			{
				unknown.add(thing);
			}
		}
		return unknown.isEmpty() ? 0 : Skeleton.atRest(player, () ->
		{
			// some of them don't move much, so only the whole player can tell whether the animations for this are there
			Model whole = player.getModel();
			if (whole == null || Skeleton.findParts(client, player, Mesh.copyPoints(whole), false) == null)
			{
				return unknown.size();
			}

			int left = unknown.size();
			for (Map.Entry<KitType, Integer> thing : unknown.subList(0, Math.min(most, unknown.size())))
			{
				Map<KitType, Integer> alone = new EnumMap<>(KitType.class);
				for (KitType slot : SLOTS)
				{
					alone.put(slot, slot == thing.getKey() ? thing.getValue() : NOTHING);
				}
				if (isLoading(player, thing.getKey(), alone))
				{
					continue;
				}
				Piece piece = Skeleton.wearing(player, alone, () -> look(client, player, thing.getKey()));
				if (piece != null && findLayers(player, thing, piece))
				{
					pieces.put(getKey(player, thing.getKey(), thing.getValue()), piece);
					left--;
				}
			}
			return left;
		});
	}

	/**
	 * While the game is loading something, it can go on with whatever it showed before. That's the same with or without
	 * something else next to it.
	 */
	private static boolean isLoading(Player player, KitType slot, Map<KitType, Integer> alone)
	{
		KitType other = slot == KitType.TORSO ? KitType.LEGS : KitType.TORSO;
		Map<KitType, Integer> both = new EnumMap<>(alone);
		both.put(other, player.getPlayerComposition().getEquipmentIds()[other.getIndex()]);
		int together = Skeleton.wearing(player, both, () -> countFaces(player));
		return together == Skeleton.wearing(player, alone, () -> countFaces(player));
	}

	private static int countFaces(Player player)
	{
		Model model = player.getModel();
		return model == null ? 0 : model.getFaceCount();
	}

	@Nullable
	private static Piece look(Client client, Player player, KitType slot)
	{
		Model model = player.getModel();
		if (model == null)
		{
			return null;
		}

		Mesh mesh = new Mesh(model);
		Part[] parts = Skeleton.findParts(client, player, mesh.points, true);
		if (parts == null)
		{
			return null;
		}
		for (int i = 0; i < parts.length; i++)
		{
			parts[i] = slot == KitType.WEAPON ? Part.WEAPON : slot == KitType.SHIELD ? Part.SHIELD : parts[i];
		}
		return new Piece(mesh, parts, model.getFaceRenderPriorities() != null);
	}

	/**
	 * The game draws the player layer by layer. If all of something is in the same layer, its own model doesn't say which
	 * one that is. The model of the whole player does.
	 *
	 * @param thing what the piece is
	 * @return false if that isn't known yet, because it takes everything that comes before it
	 */
	private boolean findLayers(Player player, Map.Entry<KitType, Integer> thing, Piece piece)
	{
		if (piece.layered)
		{
			return true;
		}

		int start = 0;
		for (Map.Entry<KitType, Integer> other : getWorn(player))
		{
			if (other.getKey().getIndex() < thing.getKey().getIndex())
			{
				Piece before = pieces.get(getKey(player, other.getKey(), other.getValue()));
				if (before == null)
				{
					return false;
				}
				start += before.mesh.getFaceCount();
			}
		}
		int first = start;
		return Skeleton.wearing(player, Map.of(thing.getKey(), thing.getValue()), () ->
		{
			Model whole = player.getModel();
			if (whole == null)
			{
				return false;
			}
			byte[] layers = whole.getFaceRenderPriorities();
			if (layers != null && first + piece.mesh.getFaceCount() <= whole.getFaceCount())
			{
				System.arraycopy(layers, first, piece.mesh.layers, 0, piece.mesh.getFaceCount());
			}
			return true;
		});
	}

	/** Gloves can show some of the player's skin, for example, so their colours matter too. */
	private static List<Integer> getKey(Player player, KitType slot, int number)
	{
		PlayerComposition composition = player.getPlayerComposition();
		List<Integer> key = new ArrayList<>(List.of(slot.getIndex(), number, composition.getGender()));
		for (int colour : composition.getColors())
		{
			key.add(colour);
		}
		return key;
	}

	/** @return what the player wears, slot by slot */
	static List<Map.Entry<KitType, Integer>> getWorn(Player player)
	{
		int[] equipment = player.getPlayerComposition().getEquipmentIds();
		List<Map.Entry<KitType, Integer>> worn = new ArrayList<>();
		for (KitType slot : SLOTS)
		{
			if (equipment[slot.getIndex()] != NOTHING)
			{
				worn.add(Map.entry(slot, equipment[slot.getIndex()]));
			}
		}
		return worn;
	}

	/** For when something about what the player wears turned out to be wrong. */
	void forget(Player player)
	{
		getWorn(player).forEach(thing -> pieces.remove(getKey(player, thing.getKey(), thing.getValue())));
	}

	/**
	 * Barrows armour wears off in the middle of a fight, and then it's another item that looks the same.
	 *
	 * @return something that probably has the same shape, or null if there's nothing like it
	 */
	@Nullable
	private Piece findVariation(Player player, KitType slot, int number)
	{
		int item = number - PlayerComposition.ITEM_OFFSET;
		return ItemVariationMapping.getVariations(ItemVariationMapping.map(item)).stream()
			.map(other -> pieces.get(getKey(player, slot, other + PlayerComposition.ITEM_OFFSET)))
			.filter(Objects::nonNull)
			.findFirst().orElse(null);
	}

	/**
	 * @param exactly whether it has to be exactly that. If not, it can also be something like it, and the player's hands
	 * can be empty. Then whatever is in them is drawn the way the game has it.
	 * @return the player in what they wear now, or null if some of that is new
	 */
	@Nullable
	Fitting getFitting(Player player, boolean exactly)
	{
		Map<KitType, Piece> worn = new EnumMap<>(KitType.class);
		for (Map.Entry<KitType, Integer> thing : getWorn(player))
		{
			Piece piece = pieces.get(getKey(player, thing.getKey(), thing.getValue()));
			if (piece == null && !exactly)
			{
				piece = findVariation(player, thing.getKey(), thing.getValue());
			}
			if (piece != null)
			{
				worn.put(thing.getKey(), piece);
			}
			else if (exactly || thing.getKey() != KitType.WEAPON && thing.getKey() != KitType.SHIELD)
			{
				return null;
			}
		}
		return new Fitting(Build.of(player), worn);
	}

	void clear()
	{
		pieces.clear();
	}
}
