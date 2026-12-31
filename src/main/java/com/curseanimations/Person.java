package com.curseanimations;

import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Supplier;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.client.game.ItemManager;

/**
 * Everything that makes one player look the way they did back then.
 */
class Person
{
	@Getter
	private final Wardrobe wardrobe;
	@Getter
	private final Combat combat;
	@Getter
	private final Curses curses;
	@Getter
	private final StandIn standIn;
	private final PlayerSpells playerSpells;

	/** @param who gives the player, or null if they aren't there */
	Person(Client client, CurseAnimationsConfig config, OldFiles oldFiles,
		ItemManager itemManager, Pieces pieces, Supplier<Player> who)
	{
		this.wardrobe = new Wardrobe(client, config, oldFiles, itemManager, pieces);
		this.combat = new Combat(client, config, wardrobe, who);
		this.curses = new Curses(client, config, wardrobe, who);
		this.standIn = new StandIn(client, wardrobe, who);
		this.playerSpells = new PlayerSpells(client, who);
	}

	/** Moves on by one client tick. After this, it has to be shown. */
	void tick(Player player)
	{
		combat.tick(player);
		curses.tick(player, combat.isAttacking());
	}

	/**
	 * Has to be called on every client tick, after everything else that happens then.
	 *
	 * @param extra what else the player's body does
	 * @param shown whether anyone should see the player at all
	 * @param alone whether the game leaves out the player's effects along with the player
	 */
	void show(Player player, List<Act> extra, boolean shown, boolean alone)
	{
		List<Act> acts = combat.getActs();
		acts.addAll(curses.getActs());
		acts.addAll(extra);
		standIn.setActs(acts);
		standIn.update(player, shown);
		playerSpells.update(player, standIn.isOnScreen(), alone, combat::isHeld, standIn.getGrip());
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		combat.paint(graphics);
		curses.paint(graphics);
	}

	/** Leaves the player the way the game has them. */
	void stop()
	{
		playerSpells.stop();
		combat.stop();
		curses.stop();
		standIn.setActs(List.of());
		standIn.setActive(false);
	}

	/**
	 * Has to be called when the game is about to draw something that belongs to this player.
	 *
	 * @return whether the plugin draws that now, so the game doesn't have to
	 */
	boolean isReplacing(Renderable renderable)
	{
		return renderable instanceof Player ? standIn.isOnScreen() : playerSpells.isReplacing(renderable);
	}
}
