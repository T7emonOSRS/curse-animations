package com.curseanimations;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;

/**
 * One playthrough of a curse, or of several at once. The player is swapped for a stand-in that does the movement, with
 * the spells around it. The real player carries on underneath, so nothing about the game itself changes.
 */
class CurseEffect
{
	private static final int NONE = -1;
	/** How long it takes to blend the player's own stance with the movement, and back again, in client ticks. */
	private static final float FADE_IN = 4;
	private static final float FADE_OUT = 5;
	/** How long it takes the legs to switch between the movement and walking. */
	private static final float LEGS_FADE = 6;

	private final Client client;
	private final Movement movement;
	private final List<Spell> spells;
	private final StandIn standIn;
	private final int worldView;
	private Skeleton skeleton;
	private int time;
	private float walking;

	private CurseEffect(Client client, Player player, Skeleton skeleton, Movement movement, List<Spell> spells)
	{
		this.client = client;
		this.skeleton = skeleton;
		this.movement = movement;
		this.spells = spells;
		this.standIn = new StandIn(client, player);
		this.worldView = player.getLocalLocation().getWorldView();
		this.walking = isWalking(player) ? 1 : 0;
	}

	/**
	 * @param curses if there are several, they share the movement of the first
	 * @return null if it can't play now: the player is busy, or the game is still loading what's needed
	 */
	static CurseEffect start(Client client, CurseAnimationsConfig config, Player player, EnumSet<Curse> curses)
	{
		if (isBusy(player))
		{
			return null;
		}

		Skeleton skeleton = Skeleton.find(client, player);
		if (skeleton == null)
		{
			return null;
		}

		List<Spell> spells = new ArrayList<>();
		for (Curse curse : curses)
		{
			Spell spell = curse.createSpell(client, config);
			if (spell == null)
			{
				return null;
			}
			spells.add(spell);
		}

		CurseEffect effect = new CurseEffect(client, player, skeleton, curses.iterator().next().getMovement(), spells);
		effect.update(player, Skeleton.modelWithEmptyHands(player));
		effect.standIn.setVisible(player, true);
		return effect;
	}

	/**
	 * Moves on by one client tick.
	 *
	 * @return false if it's over
	 */
	boolean tick()
	{
		time++;
		Player player = client.getLocalPlayer();
		if (time >= movement.getLength()
			|| standIn.hasFailed()
			|| player == null
			|| player.getLocalLocation().getWorldView() != worldView // stepped onto a boat
			|| isBusy(player))
		{
			return false;
		}

		Model model = Skeleton.modelWithEmptyHands(player);
		if (model != null && !skeleton.fits(model))
		{
			// changed gear
			skeleton = Skeleton.find(client, player);
			model = Skeleton.modelWithEmptyHands(player);
		}
		if (model == null || skeleton == null)
		{
			return false;
		}

		update(player, model);
		return true;
	}

	void stop()
	{
		standIn.setActive(false);
		spells.forEach(Spell::stop);
	}

	boolean isPlayerHidden()
	{
		return standIn.isOnScreen();
	}

	/**
	 * Attacking, eating and so on take over straight away.
	 */
	private static boolean isBusy(Player player)
	{
		PlayerComposition composition = player.getPlayerComposition();
		return player.getAnimation() != NONE || composition == null || composition.getTransformedNpcId() != NONE;
	}

	private static boolean isWalking(Player player)
	{
		return player.getPoseAnimation() != player.getIdlePoseAnimation();
	}

	private void update(Player player, Model model)
	{
		walking = Math.max(0, Math.min(1, walking + (isWalking(player) ? 1 : -1) / LEGS_FADE));
		float[] settings = movement.at(time);
		Pose pose = new Pose(settings, skeleton.getBuild(), walking, skeleton.getWaistShift(model));
		float strength = Math.min(1, Math.min(time / FADE_IN, (movement.getLength() - time) / FADE_OUT));
		strength *= strength * (3 - 2 * strength); // starts and ends gently
		standIn.set(skeleton, pose, strength, strength * (1 - walking));
		spells.forEach(spell -> spell.update(player, time, settings, pose));
	}
}
