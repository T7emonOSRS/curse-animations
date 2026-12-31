package com.curseanimations;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * Plays the curses. They go on until the end, whatever else happens: the player can attack, eat or turn on another
 * prayer. The player is swapped for a stand-in that does the movement. The real one carries on underneath, so nothing
 * about the game itself changes.
 */
class Curses
{
	private final Client client;
	private final Supplier<Player> who;
	private final CurseAnimationsConfig config;
	private final Wardrobe wardrobe;
	/** Everything that's playing now, with the last one that started at the end. */
	private final List<CurseEffect> effects = new ArrayList<>();

	/** @param who gives the player that this is for, or null if they aren't there */
	Curses(Client client, CurseAnimationsConfig config, Wardrobe wardrobe, Supplier<Player> who)
	{
		this.client = client;
		this.config = config;
		this.wardrobe = wardrobe;
		this.who = who;
	}

	/**
	 * @param curses if there are several, they share the movement of the first
	 * @param attacking whether the player is attacking in the old way
	 * @return false if the game is still loading what's needed
	 */
	boolean start(Player player, EnumSet<Curse> curses, boolean attacking)
	{
		CurseEffect effect = CurseEffect.start(client, config, wardrobe, who, player, curses, isFree(player, attacking));
		if (effect == null)
		{
			return false;
		}

		effects.forEach(other -> other.drop(curses)); // these begin all over again
		effects.add(effect);
		return true;
	}

	/**
	 * Moves on by one client tick.
	 *
	 * @param attacking whether the player is attacking in the old way
	 */
	void tick(Player player, boolean attacking)
	{
		boolean free = isFree(player, attacking);
		CurseEffect last = effects.isEmpty() ? null : effects.get(effects.size() - 1);
		effects.removeIf(effect ->
		{
			boolean over = !effect.tick(free && effect == last); // the body can only do one thing
			if (over)
			{
				effect.stop();
			}
			return over;
		});
	}

	/** Attacking and eating, for example, are more important. */
	private static boolean isFree(Player player, boolean attacking)
	{
		return !attacking && !Combat.isBusy(player);
	}

	boolean isPlaying()
	{
		return !effects.isEmpty();
	}

	/** @return what the player's body does because of this. The later ones build on the earlier ones. */
	List<Act> getActs()
	{
		return effects.stream().map(CurseEffect::getAct).filter(Objects::nonNull).collect(Collectors.toList());
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		Player player = who.get();
		View view = player == null || effects.isEmpty() ? null : View.of(client, player);
		if (view != null)
		{
			effects.forEach(effect -> effect.paint(graphics, view));
		}
	}

	void stop()
	{
		effects.forEach(CurseEffect::stop);
		effects.clear();
	}
}
