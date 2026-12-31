package com.curseanimations;

import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;

/**
 * One playthrough of a curse, or of several that turned on at once. The spells around the player always go on until the
 * end. The player's body joins in for as long as it isn't doing anything else.
 */
class CurseEffect
{
	/** How long it takes to blend the player's own stance with the movement, and back again, in client ticks. */
	private static final float FADE_IN = 4;
	private static final float FADE_OUT = 5;
	/** How long it takes the body to join in or to leave, if that's halfway. */
	private static final float JOIN = 4;
	/** How long it takes the legs to switch between the movement and walking. */
	private static final float LEGS_FADE = 6;

	private final Supplier<Player> who;
	private final Wardrobe wardrobe;
	private final Movement movement;
	private final Map<Curse, Spell> spells;
	private final int worldView;
	/** How far the player's waist is from where it is when they're resting. */
	private float[] waistShift = new float[3];
	/** What the player's body does now, or null if it does something else. */
	@Getter
	@Nullable
	private Act act;
	private int time;
	private float walking;
	/** How much the body joins in, from 0 to 1. */
	private float joined;

	private CurseEffect(Supplier<Player> who, Wardrobe wardrobe, Player player, Movement movement, Map<Curse, Spell> spells)
	{
		this.who = who;
		this.wardrobe = wardrobe;
		this.movement = movement;
		this.spells = spells;
		this.worldView = player.getLocalLocation().getWorldView();
		this.walking = Gait.isWalking(player) ? 1 : 0;
	}

	/**
	 * @param who gives the player, or null if they aren't there anymore
	 * @param curses if there are several, they share the movement of the first
	 * @param free whether the body can join in
	 * @return null if the game is still loading what's needed
	 */
	@Nullable
	static CurseEffect start(Client client, CurseAnimationsConfig config, Wardrobe wardrobe, Supplier<Player> who,
		Player player, EnumSet<Curse> curses, boolean free)
	{
		Map<Curse, Spell> spells = new EnumMap<>(Curse.class);
		for (Curse curse : curses)
		{
			Spell spell = curse.createSpell(client, who, config);
			if (spell == null)
			{
				return null;
			}
			spells.put(curse, spell);
		}

		CurseEffect effect = new CurseEffect(who, wardrobe, player, curses.iterator().next().getMovement(), spells);
		effect.joined = free ? 1 : 0;
		effect.update(player, free);
		return effect;
	}

	/**
	 * Moves on by one client tick.
	 *
	 * @param free whether the body can join in
	 * @return false if it's over
	 */
	boolean tick(boolean free)
	{
		time++;
		Player player = who.get();
		if (time >= movement.getLength()
			|| spells.isEmpty() && joined == 0
			|| player == null
			|| player.getLocalLocation().getWorldView() != worldView // stepped onto a boat
			|| !Skeleton.hasOne(player))
		{
			return false;
		}

		update(player, free);
		return true;
	}

	/** Leaves out the spells of these curses from now on. */
	void drop(Set<Curse> curses)
	{
		for (Curse curse : curses)
		{
			Spell spell = spells.remove(curse);
			if (spell != null)
			{
				spell.stop();
			}
		}
	}

	void paint(Graphics2D graphics, View view)
	{
		spells.values().forEach(spell -> spell.paint(graphics, view));
	}

	void stop()
	{
		spells.values().forEach(Spell::stop);
	}

	private void update(Player player, boolean free)
	{
		Outfit outfit = wardrobe.getOutfit();
		Model model = player.getModel();
		Hands hands = outfit == null || model == null ? null : outfit.look(model);
		if (hands != null)
		{
			waistShift = outfit.getSkeleton().getWaistShift(hands.getPoints(model));
		}

		// this also has to work when there's no outfit yet, because that can take a while in a fight
		walking = Math.max(0, Math.min(1, walking + (Gait.isWalking(player) ? 1 : -1) / LEGS_FADE));
		joined = Math.max(0, Math.min(1, joined + (free ? 1 : -1) / JOIN));
		float[] settings = movement.at(time);
		Pose pose = Pose.emptyHanded(settings, Build.of(player).getJoints(), walking, waistShift);
		float strength = Act.ease(joined)
			* Act.ease(Math.min(1, Math.min(time / FADE_IN, (movement.getLength() - time) / FADE_OUT)));
		act = joined == 0 ? null : new PoseAct(pose, strength, strength * (1 - walking), free);
		spells.values().forEach(spell -> spell.update(player, time, settings, pose));
	}
}
