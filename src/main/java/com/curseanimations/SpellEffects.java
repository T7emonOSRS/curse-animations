package com.curseanimations;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.Renderable;

/**
 * Shows the old effects of spells instead of the game's own.
 */
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class SpellEffects
{
	/** How long it can take for a spell to get to someone, in client ticks. */
	private static final int PATIENCE = 200;

	private final Client client;
	private final CurseAnimationsConfig config;
	private final OldFiles oldFiles;
	/** Everyone around whom something new appeared. */
	private final Set<Actor> changed = new HashSet<>();
	private final List<OldSpell> spells = new ArrayList<>();
	private final Map<Projectile, OldSpell> projectiles = new HashMap<>();
	/** Whoever the player cast one of the spells for Storm of Armadyl at, and when. */
	@Nullable
	private Actor target;
	private int castTime;
	private boolean casting;

	/** For when something appears around someone. */
	void change(Actor actor)
	{
		changed.add(actor);
	}

	/** For when something is on its way. The game keeps saying that until it's there. */
	void move(Projectile projectile)
	{
		OldLibrary library = oldFiles.getLibrary();
		SpellEffect effect = library == null || projectiles.containsKey(projectile) ? null
			: SpellEffect.of(config, projectile.getId());
		if (effect == SpellEffect.HAND_CANNON_SHOT && !isFromCannon(projectile)
			|| effect != null && effect.isOwn() && !isAtTarget(projectile.getTargetActor()))
		{
			return;
		}
		// a whirlwind goes over the ground
		OldSpell spell = effect == null ? null
			: OldSpell.start(client, library, effect.old, projectile, effect == SpellEffect.STORM_TRAVEL);
		if (spell != null)
		{
			projectiles.put(projectile, spell);
		}
	}

	private boolean isFromCannon(Projectile projectile)
	{
		Actor source = projectile.getSourceActor();
		return source instanceof Player && Skeleton.hasOne((Player) source)
			&& Weapon.of(((Player) source).getPlayerComposition(), config, false) == Weapon.HAND_CANNON;
	}

	/**
	 * Remembers who the player casts a spell at. The game doesn't always say whose spell it is that hits someone.
	 *
	 * @return whether they've just started to
	 */
	private boolean cast()
	{
		Player player = client.getLocalPlayer();
		boolean before = casting;
		casting = player != null && player.getInteracting() != null
			&& config.stormOfArmadyl().animations.contains(player.getAnimation());
		if (casting)
		{
			target = player.getInteracting();
			castTime = client.getGameCycle();
		}
		return casting && !before;
	}

	private boolean isAtTarget(@Nullable Actor actor)
	{
		cast();
		return actor != null && actor == target && client.getGameCycle() - castTime < PATIENCE;
	}

	/** Has to be called on every client tick, after the special attacks. They have their own ice. */
	void tick()
	{
		OldLibrary library = oldFiles.getLibrary();
		boolean started = cast();
		if (started && library != null && config.stormOfArmadyl() == StormSpells.GOD_SPELLS)
		{
			add(OldSpell.start(client, library, SpellEffect.STORM_CAST.old, client.getLocalPlayer(), 0));
		}
		if (library != null)
		{
			changed.forEach(actor -> replace(library, actor));
		}
		changed.clear();
		spells.forEach(OldSpell::update);
		spells.removeIf(OldSpell::isOver);
		projectiles.values().forEach(OldSpell::update);
		projectiles.values().removeIf(OldSpell::isOver);
	}

	private void replace(OldLibrary library, Actor actor)
	{
		List<Integer> replaced = new ArrayList<>();
		for (ActorSpotAnim now : actor.getSpotAnims())
		{
			SpellEffect effect = SpellEffect.of(config, now.getId());
			boolean mine = effect == SpellEffect.STORM_CAST ? actor == client.getLocalPlayer() : isAtTarget(actor);
			OldSpell spell = effect == null || effect.isOwn() && !mine ? null
				: OldSpell.start(client, library, effect.old, actor,
				Math.max(0, now.getStartCycle() - client.getGameCycle()));
			if (add(spell))
			{
				replaced.add((int) now.getHash());
			}
		}
		replaced.forEach(actor::removeSpotAnim);
	}

	/** @return false if there's nothing to add */
	private boolean add(@Nullable OldSpell spell)
	{
		return spell != null && spells.add(spell);
	}

	/** @return whether something else is there instead of this, so the game doesn't have to draw it */
	boolean isReplacing(Renderable renderable)
	{
		return renderable instanceof Projectile && projectiles.containsKey(renderable);
	}

	void stop()
	{
		spells.forEach(spell -> spell.setActive(false));
		spells.clear();
		projectiles.values().forEach(spell -> spell.setActive(false));
		projectiles.clear();
		changed.clear();
		target = null;
	}
}
