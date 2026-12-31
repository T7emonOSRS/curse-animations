package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Model;
import net.runelite.api.kit.KitType;

/**
 * What to draw for a player: what they really wear, or that with some of it swapped for {@link Gear}.
 */
class Outfit
{
	private static final int NONE = -1;
	private static final int INVISIBLE = 255;
	/** A shortbow. All bows from back then move in the same way. */
	static final int BOW = 512;

	/** The player's own model. */
	@Getter
	private final Skeleton skeleton;
	/** Where the faces of each slot start in that. */
	private final int[] starts;
	/** Everything that's drawn. */
	@Getter
	private final Skeleton body;
	/** For every point of that, the same point in the player's own model, or -1 if it isn't in there. */
	private final int[] own;
	/** The same for its faces, but without the ones that aren't in there. Those come last. */
	private final int[] ownFaces;
	/** How far backwards those points are from there. Most of them aren't. */
	private final float[] shifts;
	private final List<Gear> gear;
	/** Which faces belong to the weapon, to the shield or to either of them. */
	private final boolean[] isWeapon;
	private final boolean[] isShield;
	private final boolean[] inHands;
	/** What old animations need, or null without the old files. */
	@Getter
	@Nullable
	private final OldLibrary library;
	private final OldBody oldBody;
	private final Map<Integer, OldMotion> motions = new HashMap<>();
	/** Where the player's own model is in what the game shows, or null if that's something else. */
	@Nullable
	private Hands hands;
	/** The last thing that turned out to be something else. */
	@Nullable
	private Mesh somethingElse;
	/** What's drawn now. That can include something that the game put in the player's hands. */
	private Mesh mesh;
	/** Which of its faces are out of sight, or null for none. */
	@Nullable
	private boolean[] hidden;

	private Outfit(Skeleton skeleton, int[] starts, Skeleton body, int[] own, float[] shifts, List<Gear> gear,
		@Nullable OldLibrary library, OldBody oldBody)
	{
		this.skeleton = skeleton;
		this.starts = starts;
		this.body = body;
		this.own = own;
		this.shifts = shifts;
		this.gear = gear;
		this.library = library;
		this.oldBody = oldBody;
		this.mesh = body.getMesh();
		this.ownFaces = findOwnFaces(starts);
		this.isWeapon = findFaces(KitType.WEAPON);
		this.isShield = findFaces(KitType.SHIELD);
		this.inHands = new boolean[isWeapon.length];
		for (int i = 0; i < inHands.length; i++)
		{
			inHands[i] = isWeapon[i] || isShield[i];
		}
	}

	/**
	 * @param fitting the player in what they really wear
	 * @param gear what to draw instead of some of that
	 * @param weapon what they hold, if that was held differently back then
	 * @param bow whether they hold a bow
	 * @param library the old files, or null without those
	 */
	static Outfit create(Fitting fitting, List<Gear> gear, @Nullable Weapon weapon, boolean bow,
		@Nullable OldLibrary library)
	{
		// first take off whatever is swapped
		Set<KitType> swapped = new HashSet<>();
		gear.forEach(item -> swapped.addAll(item.getSlots()));
		Set<KitType> cape = new HashSet<>(swapped);
		cape.add(KitType.CAPE);
		Skeleton skeleton = fitting.without(Set.of());
		Skeleton left = swapped.isEmpty() ? skeleton : fitting.without(swapped);
		Skeleton withoutCape = swapped.contains(KitType.TORSO) ? fitting.without(cape) : left;

		// everything that's left is still in the same place
		Mesh mesh = left.getMesh();
		Map<List<Float>, Integer> known = new HashMap<>();
		Mesh real = skeleton.getMesh();
		for (int i = 0; i < real.getPointCount(); i++)
		{
			known.put(Skeleton.getPoint(real.points, i), i);
		}
		int[] own = new int[mesh.getPointCount()];
		Part[] parts = left.getParts().clone();
		for (int i = 0; i < own.length; i++)
		{
			own[i] = known.getOrDefault(Skeleton.getPoint(mesh.points, i), NONE);
			if (own[i] != NONE)
			{
				parts[i] = skeleton.getParts()[own[i]];
			}
		}

		float[] shifts = new float[own.length];
		for (Gear item : gear)
		{
			if (item.getSlots().contains(KitType.TORSO))
			{
				shifts = Room.forCape(mesh, withoutCape.getMesh(), item.getMesh());
			}
		}
		Mesh top = findTop(gear, real, fitting.getStarts());
		if (isByDepth(gear) && top != null)
		{
			Set<KitType> amulet = new HashSet<>(swapped);
			amulet.add(KitType.AMULET);
			float[] amuletShifts = Room.forAmulet(mesh, fitting.without(amulet).getMesh(), top);
			for (int i = 0; i < shifts.length; i++)
			{
				shifts[i] += amuletShifts[i];
			}
		}
		for (int i = 0; i < shifts.length; i++)
		{
			mesh.points[2][i] += shifts[i];
		}

		OldBody oldBody = createOldBody(skeleton, gear, swapped, weapon, bow, library);
		Skeleton body = skeleton.with(mesh, parts).label(oldBody);
		skeleton = skeleton.label(oldBody);
		for (Gear item : gear)
		{
			int count = own.length;
			own = Arrays.copyOf(own, count + item.getParts().length);
			Arrays.fill(own, count, own.length, NONE);
			shifts = Arrays.copyOf(shifts, own.length);
			body = body.join(item);
		}
		return new Outfit(skeleton, fitting.getStarts(), body, own, shifts, gear, library, oldBody);
	}

	/**
	 * @param real the player in what they really wear
	 * @param slotStarts where the faces of each slot start in that
	 * @return what's over the player's upper body, or null for nothing
	 */
	@Nullable
	private static Mesh findTop(List<Gear> gear, Mesh real, int[] slotStarts)
	{
		for (Gear item : gear)
		{
			if (item.getSlots().contains(KitType.TORSO))
			{
				return item.getMesh();
			}
		}
		int[] faces = IntStream.range(slotStarts[KitType.TORSO.getIndex()], slotStarts[KitType.TORSO.getIndex() + 1])
			.toArray();
		return faces.length == 0 ? null : real.pick(faces,
			Arrays.stream(faces).flatMap(face -> Arrays.stream(real.getPoints(face))).distinct().toArray());
	}

	/**
	 * The armour of 2012 doesn't have layers, because the graphics card already worked out what's in front of what by then.
	 * Capes and whatever is in someone's hands don't touch the rest much, so those are fine either way.
	 */
	private static boolean isByDepth(List<Gear> gear)
	{
		return gear.stream().anyMatch(item -> !item.isInHands() && item.getSlot() != KitType.CAPE);
	}

	private static OldBody createOldBody(Skeleton skeleton, List<Gear> gear, Set<KitType> swapped,
		@Nullable Weapon weapon, boolean bow, @Nullable OldLibrary library)
	{
		OldBody oldBody = new OldBody();
		if (library != null)
		{
			OldKit.addTo(oldBody, library, skeleton.getBuild(), swapped);
			gear.forEach(item -> item.addTo(oldBody));
			boolean swapsWeapon = gear.stream().anyMatch(item -> item.getSlot() == KitType.WEAPON);
			if (weapon != null && !swapsWeapon)
			{
				oldBody.addWeapon(library.getModel(weapon.getModel()), skeleton.getBuild());
			}
			else if (bow && !swapsWeapon)
			{
				oldBody.addWeapon(library.getModel(BOW), skeleton.getBuild());
			}
			else if (!swapsWeapon)
			{
				skeleton.addWeapon(oldBody);
			}
			if (!swapped.contains(KitType.SHIELD))
			{
				skeleton.addShield(oldBody);
			}
		}
		return oldBody;
	}

	/** @return which of the faces that are drawn are in this slot */
	private boolean[] findFaces(KitType slot)
	{
		boolean[] found = new boolean[body.getMesh().getFaceCount()];
		int face = found.length - gear.stream().mapToInt(item -> item.getMesh().getFaceCount()).sum();
		for (int i = 0; i < face; i++)
		{
			found[i] = ownFaces[i] >= starts[slot.getIndex()] && ownFaces[i] < starts[slot.getIndex() + 1];
		}
		for (Gear item : gear)
		{
			int end = face + item.getMesh().getFaceCount();
			Arrays.fill(found, face, end, item.getSlot() == slot);
			face = end;
		}
		return found;
	}

	/**
	 * @param animation the number of an old animation
	 * @return the player in what they wear now, doing that, or null without the old files
	 */
	@Nullable
	OldMotion getMotion(int animation, boolean repeats)
	{
		return library == null ? null
			: motions.computeIfAbsent(animation, id -> new OldMotion(oldBody, library.getAnimation(id), repeats));
	}

	/** @return whether it looks different from what the player really wears */
	boolean isChanged()
	{
		return !gear.isEmpty();
	}

	/** @return whether the player wears armour from 2012, so everything has to be drawn by how far away it is */
	boolean isByDepth()
	{
		return isByDepth(gear);
	}

	/**
	 * @param shown what the game shows
	 * @return where the player's own model is in that, or null if it's someone in something else. The game keeps showing
	 * what the player wore before until it has loaded something new.
	 */
	@Nullable
	Hands look(Model shown)
	{
		if (hands != null && hands.fits(shown))
		{
			return hands;
		}
		if (somethingElse != null && somethingElse.hasSameFaces(shown))
		{
			return null;
		}

		hands = Hands.find(skeleton, starts, shown);
		if (hands == null)
		{
			somethingElse = new Mesh(shown);
			return null;
		}
		hands.light(body.getMesh().colours, ownFaces);
		put(hands);
		return hands;
	}

	/** @return for everything that isn't swapped, which face of the player's own model that is */
	private int[] findOwnFaces(int[] slotStarts)
	{
		Set<KitType> swapped = new HashSet<>();
		gear.forEach(item -> swapped.addAll(item.getSlots()));
		return Arrays.stream(KitType.values())
			.filter(slot -> !swapped.contains(slot))
			.flatMapToInt(slot -> IntStream.range(slotStarts[slot.getIndex()], slotStarts[slot.getIndex() + 1]))
			.toArray();
	}

	/** Hides whatever the game took out of the player's hands, and adds what it put in them. */
	private void put(Hands hands)
	{
		Mesh other = hands.getOther();
		mesh = other == null ? body.getMesh() : body.getMesh().join(other);
		hidden = null;
		if (!hands.hasWeapon() || !hands.hasShield())
		{
			hidden = new boolean[mesh.getFaceCount()];
			for (int i = 0; i < inHands.length; i++)
			{
				hidden[i] = isWeapon[i] && !hands.hasWeapon() || isShield[i] && !hands.hasShield();
			}
		}
	}

	/**
	 * @param now where all points of the player's own model are now
	 * @return where everything that's drawn should be
	 */
	float[][] follow(float[][] now)
	{
		Map<Part, Placement> places = new EnumMap<>(Part.class);
		// some weapons have parts that move by themselves, so those have their own places
		Map<Integer, Placement> weaponPlaces = new HashMap<>();
		Mesh rest = body.getMesh();
		float[][] points = new float[now.length][own.length];
		for (int i = 0; i < own.length; i++)
		{
			if (own[i] != NONE && shifts[i] == 0)
			{
				points[0][i] = now[0][own[i]];
				points[1][i] = now[1][own[i]];
				points[2][i] = now[2][own[i]];
				continue;
			}

			Placement place = body.getParts()[i] == Part.WEAPON
				? weaponPlaces.computeIfAbsent(body.getLabel(i), label -> skeleton.getWeaponPlace(label, now))
				: places.computeIfAbsent(body.getParts()[i], part -> skeleton.getPlace(part, now));
			float[] point = place.apply(rest.points[0][i], rest.points[1][i], rest.points[2][i]);
			if (own[i] != NONE)
			{
				// only the difference counts, because this part doesn't always move as one piece
				float[] before = place.apply(rest.points[0][i], rest.points[1][i], rest.points[2][i] - shifts[i]);
				for (int axis = 0; axis < point.length; axis++)
				{
					point[axis] += now[axis][own[i]] - before[axis];
				}
			}
			points[0][i] = point[0];
			points[1][i] = point[1];
			points[2][i] = point[2];
		}
		return points;
	}

	/**
	 * Some animations make the player see-through, for a teleport for example. What's swapped goes along with that.
	 *
	 * @return how see-through every face that's drawn is now
	 */
	private byte[] getTransparencies(@Nullable byte[] shown)
	{
		if (shown == null || hands == null)
		{
			return mesh.transparencies;
		}

		byte[] now = mesh.transparencies.clone();
		int face = 0;
		for (int ownFace : ownFaces)
		{
			now[face++] = (byte) hands.getTransparency(shown, ownFace);
		}
		for (Gear item : gear)
		{
			int slot = item.getSlot().getIndex();
			float fade = hands.getFade(shown, starts[slot], starts[slot + 1]);
			for (int end = face + item.getMesh().getFaceCount(); face < end; face++)
			{
				int before = now[face] & 0xFF;
				now[face] = (byte) (before + (INVISIBLE - before) * fade);
			}
		}
		for (int i = 0; face < now.length; i++)
		{
			now[face++] = shown[hands.getOtherFaces()[i]];
		}
		return now;
	}

	/**
	 * @param shown what the game shows
	 * @param points where all points of the body are now
	 * @param other where all points of whatever the game put in the player's hands are, or null to leave that out
	 * @param acts what the player does. Their weapon and shield can go out of sight for that.
	 */
	Model draw(Canvas canvas, Model shown, float[][] points, @Nullable float[][] other, List<Act> acts)
	{
		byte[] transparencies = getTransparencies(shown.getFaceTransparencies());
		boolean emptyHanded = acts.stream().anyMatch(Act::isEmptyHanded);
		boolean armed = acts.stream().anyMatch(Act::isArmed);
		if (emptyHanded || armed || other == null)
		{
			boolean[] missing = armed ? null : hidden;
			return canvas.draw(getMesh(), emptyHanded ? inHands : missing, points, transparencies);
		}

		int count = points[0].length;
		float[][] all = new float[points.length][];
		for (int axis = 0; axis < all.length; axis++)
		{
			all[axis] = Arrays.copyOf(points[axis], count + other[axis].length);
			System.arraycopy(other[axis], 0, all[axis], count, other[axis].length);
		}
		return canvas.draw(mesh, hidden, all, transparencies);
	}

	/** @return whether there's room for everything that's drawn now */
	boolean fits(Canvas canvas)
	{
		return canvas.fits(mesh);
	}

	Mesh getMesh()
	{
		return body.getMesh();
	}
}
