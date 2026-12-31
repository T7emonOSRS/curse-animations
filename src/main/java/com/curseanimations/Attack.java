package com.curseanimations;

import java.util.function.Supplier;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.gameval.AnimationID;

/**
 * An attack that looks the way it did back then. The game carries on with its own attack underneath, and nothing about
 * that changes.
 */
class Attack implements Act
{
	private static final int NONE = -1;
	/** How long it takes to blend what the player was doing with the attack, and back again, in client ticks. */
	private static final float FADE_IN = 3;
	private static final float FADE_OUT = 6;
	private static final int MOMENT = 3;
	/** How long it takes to let go of this if something else comes in between. */
	private static final float LET_GO = 4;
	/** How long it takes the legs to switch between the attack and walking. */
	private static final float LEGS_FADE = 6;

	private final Supplier<Player> who;
	private final int animation;
	private final Motion motion;
	/** Whether the player goes back to an old way of standing afterwards. */
	private final boolean stance;
	private final int worldView;
	/** When it started, in the game's own count of client ticks. */
	private final int start;
	private float time;
	private float walking;
	/** How much of it there still is, from 0 to 1. */
	private float left = 1;

	/**
	 * @param who gives the player, or null if they aren't there anymore
	 * @param animation what the game plays for this attack
	 * @param stance whether the player goes back to an old way of standing afterwards
	 */
	Attack(Client client, Supplier<Player> who, Player player, int animation, Motion motion, boolean stance)
	{
		this.who = who;
		this.animation = animation;
		this.motion = motion;
		this.stance = stance;
		this.worldView = player.getLocalLocation().getWorldView();
		this.start = client.getGameCycle();
		this.walking = Gait.isWalking(player) ? 1 : 0;
	}

	/**
	 * Moves on by one client tick.
	 *
	 * @return false if it's over
	 */
	boolean tick()
	{
		time++;
		Player player = who.get();
		if (player == null
			|| player.getLocalLocation().getWorldView() != worldView // stepped onto a boat
			|| !Skeleton.hasOne(player)
			|| isInterrupted(player.getAnimation()))
		{
			return false;
		}

		float fadeOut = motion.getLength() - FADE_OUT;
		if (time > fadeOut && player.getAnimation() == animation && !stance)
		{
			time = fadeOut; // the game takes longer, so hold on until it's done
		}
		walking = Math.max(0, Math.min(1, walking + (Gait.isWalking(player) ? 1 : -1) / LEGS_FADE));
		return time < motion.getLength();
	}

	/** @return whether it went on until the end */
	boolean isOver()
	{
		return time >= motion.getLength();
	}

	/**
	 * The same as tick(), but for when something else has come in between. The player doesn't jump from one to the other.
	 *
	 * @return false if it's over
	 */
	boolean letGo()
	{
		left -= 1 / LET_GO;
		time = Math.min(time + 1, motion.getLength() - 1);
		return left > 0;
	}

	/** Eating, being hit and so on take over straight away. */
	private boolean isInterrupted(int now)
	{
		return now != NONE && now != animation;
	}

	/** The arrow on a bow is a separate effect, which starts at the same moment. */
	boolean isHeld(ActorSpotAnim spell)
	{
		return animation == AnimationID.HUMAN_BOW && Math.abs(spell.getStartCycle() - start) <= MOMENT;
	}

	/** The old attacks were with a weapon, and nothing went out of sight. */
	@Override
	public boolean isArmed()
	{
		return motion instanceof OldMotion && left == 1; // until something else comes in between
	}

	@Override
	public void move(Skeleton skeleton, float[][] points)
	{
		float strength = Math.max(0, Math.min(1, Math.min((time + 1) / FADE_IN, (motion.getLength() - time) / FADE_OUT)));
		motion.move(skeleton, points, time, Act.ease(strength) * left, walking);
	}
}
