package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.PlayerComposition;
import net.runelite.api.kit.KitType;

/**
 * Something that's drawn instead of what the player really wears or holds.
 */
@RequiredArgsConstructor
class Gear
{
	/** Which of the colours of a player is their skin. */
	private static final int SKIN = 4;
	/** What those colours are, in the order that the game numbers them. RuneLite doesn't have these. */
	private static final int[] SKINS = {
		4550, 4537, 5681, 5673, 5790, 6806, 8076, 4574, 17050, 0, 127, -31821, -17991
	};

	private final Look look;
	/** What it looks like on a resting player. */
	@Getter
	private final Mesh mesh;
	/** Which body part each point goes along with. */
	@Getter
	private final Part[] parts;
	/** The same for old animations, and where the points are on a resting player from back then. */
	@Getter
	private final int[] labels;
	/** Where the points are on a resting player from back then. */
	@Getter
	private final float[][] oldPoints;

	/** @return the colour of the player's skin, in the game's format */
	static int getSkin(PlayerComposition composition)
	{
		int number = composition.getColors()[SKIN];
		return number >= 0 && number < SKINS.length ? SKINS[number] : SKINS[0];
	}

	/** @return the slot of what it's drawn instead of */
	KitType getSlot()
	{
		return look.getSlot();
	}

	/** @return the slots that are empty when the player wears this */
	Set<KitType> getSlots()
	{
		Set<KitType> slots = new HashSet<>(look.getCovered());
		slots.add(look.getSlot());
		return slots;
	}

	/** Lets old animations know about it. */
	void addTo(OldBody body)
	{
		body.add(oldPoints, labels, parts);
	}

	/** @return whether it's a weapon or a shield */
	boolean isInHands()
	{
		return look.getSlot() == KitType.WEAPON || look.getSlot() == KitType.SHIELD;
	}
}
