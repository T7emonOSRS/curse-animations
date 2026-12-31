package com.curseanimations;

import com.curseanimations.Pieces.Piece;
import com.curseanimations.Pose.Part;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import net.runelite.api.kit.KitType;

/**
 * Joins everything that the player wears the way the game does, with whatever isn't needed taken off.
 */
@RequiredArgsConstructor
class Fitting
{
	private final Build build;
	private final Map<KitType, Piece> worn;

	/**
	 * @param empty the slots to leave empty
	 * @return the player at rest
	 */
	Skeleton without(Set<KitType> empty)
	{
		// two points in the same place become one, which goes along with whatever had it first
		Map<List<Float>, Integer> known = new HashMap<>();
		List<Part> parts = new ArrayList<>();
		List<Mesh> meshes = new ArrayList<>();
		List<int[]> places = new ArrayList<>();
		worn.forEach((slot, piece) ->
		{
			if (empty.contains(slot))
			{
				return;
			}

			int[] place = new int[piece.parts.length];
			for (int i : piece.order)
			{
				Integer same = known.putIfAbsent(Skeleton.getPoint(piece.mesh.points, i), parts.size());
				place[i] = same == null ? parts.size() : same;
				if (same == null)
				{
					parts.add(piece.parts[i]);
				}
			}
			meshes.add(piece.mesh);
			places.add(place);
		});
		return new Skeleton(build, Mesh.join(meshes, places, parts.size()), parts.toArray(new Part[0]), null, null);
	}

	/** @return where the faces of each slot start when nothing is taken off, and the end of the last one */
	int[] getStarts()
	{
		KitType[] slots = KitType.values();
		int[] starts = new int[slots.length + 1];
		for (KitType slot : slots)
		{
			Piece piece = worn.get(slot);
			starts[slot.getIndex() + 1] = starts[slot.getIndex()] + (piece == null ? 0 : piece.mesh.getFaceCount());
		}
		return starts;
	}
}
