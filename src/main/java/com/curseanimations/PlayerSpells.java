package com.curseanimations;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;
import net.runelite.api.Renderable;

/**
 * The effects that the game shows on the player, such as a teleport or a spell that hits them. If they're something that
 * the player holds, they have to go along with the stand-in, so they're drawn here. The same goes for everything that the
 * game leaves out along with the player.
 */
@RequiredArgsConstructor
class PlayerSpells
{
	/** How long to wait for the game to draw something by itself, in client ticks. */
	private static final int PATIENCE = 5;

	private final Client client;
	private final Supplier<Player> who;
	private final Map<ActorSpotAnim, SpellObject> spells = new HashMap<>();

	/**
	 * Has to be called on every client tick.
	 *
	 * @param needed whether there's a stand-in for the player
	 * @param alone whether the game leaves everything out along with the player
	 * @param held which of them the player holds, like the arrow on a bow
	 * @param grip how they hold it
	 */
	void update(Player player, boolean needed, boolean alone, Predicate<ActorSpotAnim> held, @Nullable Grip grip)
	{
		Set<ActorSpotAnim> now = new HashSet<>();
		if (needed)
		{
			for (ActorSpotAnim spell : player.getSpotAnims())
			{
				now.add(spell);
				SpellObject object = spells.computeIfAbsent(spell, s -> new SpellObject(client, who, s));
				object.held = held.test(spell);
				object.grip = object.held ? grip : null;
				boolean missing = client.getGameCycle() - object.lastDrawn > PATIENCE;
				object.setVisible(player, alone || object.held || missing);
			}
		}
		spells.entrySet().removeIf(entry ->
		{
			boolean over = !now.contains(entry.getKey());
			if (over)
			{
				entry.getValue().setActive(false);
			}
			return over;
		});
	}

	/**
	 * Has to be called when the game is about to draw something.
	 *
	 * @return whether it's drawn here, so the game doesn't have to
	 */
	boolean isReplacing(Renderable renderable)
	{
		SpellObject object = renderable instanceof ActorSpotAnim ? spells.get(renderable) : null;
		if (object == null)
		{
			return false;
		}
		object.lastDrawn = client.getGameCycle();
		return object.held;
	}

	void stop()
	{
		spells.values().forEach(spell -> spell.setActive(false));
		spells.clear();
	}

	private static class SpellObject extends PlayerObject
	{
		private final ActorSpotAnim spell;
		@Nullable
		private Grip grip;
		private boolean held;
		/** When the game last drew it. */
		private int lastDrawn;

		private SpellObject(Client client, Supplier<Player> who, ActorSpotAnim spell)
		{
			super(client, who);
			this.spell = spell;
			this.lastDrawn = client.getGameCycle();
			setRenderMode(spell.getRenderMode());
		}

		/** @return null before it starts and after it ends */
		@Override
		public Model getModel()
		{
			Model model = spell.getModel();
			if (model == null)
			{
				return null;
			}

			if (grip != null)
			{
				grip.move(model); // it's a fresh copy every time, so that's fine
			}
			model.calculateBoundsCylinder();
			return model;
		}
	}
}
