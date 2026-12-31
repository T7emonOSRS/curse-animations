package com.curseanimations;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * What's to be seen around everyone during one of the old special attacks.
 */
class SpecialEffects
{
	/** How long the game can take to show that someone is hit, in client ticks. */
	private static final int PATIENCE = 90;
	/** How long it takes lightning to come down. */
	private static final int IMPACT = 3;

	// these are only for HD effects
	private static final Color GLOW_COLOUR = new Color(170, 200, 255);
	private static final float GLOW_LIMIT = 0.6f;
	private static final float[] GLOW_SPREAD = {5, 16};
	private static final float[] GLOW_STRENGTH = {0.14f, 0.05f};
	/** How far someone sticks out to both sides, for every tile that they take up. */
	private static final float BODY = 40;

	private final Client client;
	private final OldLibrary library;
	private final Special special;
	private final Player player;
	/** Whoever is hit, or null for nobody. */
	@Nullable
	private final Actor target;
	private final int start;
	/** Whether the effect on them still has to start. */
	private boolean waiting;
	private final List<OldSpell> spells = new ArrayList<>();
	private final Glow glow = new Glow(GLOW_COLOUR, GLOW_LIMIT);
	private final Sparks sparks = new Sparks(GLOW_COLOUR);

	SpecialEffects(Client client, OldLibrary library, Special special, Player player)
	{
		this.client = client;
		this.library = library;
		this.special = special;
		this.player = player;
		this.start = client.getGameCycle();
		Actor actor = player.getInteracting();
		this.target = actor == null || actor.getWorldView() != player.getWorldView() ? null : actor;
		add(player, special.onPlayer);
		if (target != null && special.onTarget != null)
		{
			waiting = special.needsHit();
			if (!waiting)
			{
				add(target, special.onTarget);
			}
		}
	}

	private void add(Actor actor, OldEffect effect)
	{
		OldSpell spell = OldSpell.start(client, library, effect, actor, 0);
		if (spell != null)
		{
			spells.add(spell);
		}
	}

	/**
	 * Has to be called on every client tick.
	 *
	 * @return false if it's over
	 */
	boolean tick()
	{
		waiting &= client.getGameCycle() - start < PATIENCE;
		remove(player, special.replaced);
		if (target != null)
		{
			remove(target, special.replaced);
		}
		sparks.update();
		spells.forEach(OldSpell::update);
		spells.removeIf(OldSpell::isOver);
		for (OldSpell spell : spells)
		{
			if (isLight() && spell.getActor() != player && spell.getTime() == IMPACT && spell.getLights().length > 0)
			{
				sparks.burst(spell, spell.getLights());
			}
		}
		return waiting || !spells.isEmpty();
	}

	/** For when someone takes damage. */
	void hit(Actor actor)
	{
		if (waiting && actor == target)
		{
			waiting = false;
			add(target, special.onTarget);
		}
	}

	/** Removes some of the game's own effects. */
	private static void remove(Actor actor, Set<Integer> effects)
	{
		List<Integer> keys = new ArrayList<>();
		for (ActorSpotAnim effect : actor.getSpotAnims())
		{
			if (effects.contains(effect.getId()))
			{
				keys.add((int) effect.getHash());
			}
		}
		keys.forEach(actor::removeSpotAnim);
	}

	/** @return whether it's lightning, which gives light with HD effects */
	private boolean isLight()
	{
		return special == Special.VOIDWAKER;
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		View view = isLight() ? View.of(client, player) : null;
		if (view == null)
		{
			return;
		}

		spells.forEach(spell -> addGlow(view, spell));
		sparks.addLight(view, glow);
		glow.paint(graphics, view.getScale());
		sparks.paint(graphics, view);
	}

	private void addGlow(View view, OldSpell spell)
	{
		float[][] lights = spell.getLights();
		int[][] canvas = view.project(spell, lights);
		float width = BODY * Math.max(1, spell.getActor().getWorldArea().getWidth());
		for (int i = 0; i < lights.length; i++)
		{
			if (View.isOnScreen(canvas[0][i]))
			{
				float[] place = View.getPlace(spell, lights[i]);
				float visibility = view.getVisibility(spell.getActor().getLocalLocation(), width, place[0], place[2]);
				for (int layer = 0; layer < GLOW_SPREAD.length; layer++)
				{
					glow.add(canvas[0][i], canvas[1][i],
						GLOW_SPREAD[layer] * view.getScale(), GLOW_STRENGTH[layer] * visibility);
				}
			}
		}
	}

	void stop()
	{
		spells.forEach(spell -> spell.setActive(false));
		spells.clear();
	}
}
