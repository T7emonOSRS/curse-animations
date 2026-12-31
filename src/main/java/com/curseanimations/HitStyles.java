package com.curseanimations;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

/**
 * Works out what someone is hit with. The game doesn't say, so this remembers what flies to them and which spells appear
 * around them. If there's nothing like that, it's melee.
 */
@Singleton
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class HitStyles
{
	/** How far the hit can be from the moment that something arrives, in client ticks. */
	private static final int MARGIN = 45;
	private static final Set<Integer> CANNONBALLS = Set.of(SpotanimID.CANNONBALL_TRAVEL,
		SpotanimID.CANNONBALL_TRAVEL_GRANITE, SpotanimID.CANNONBALL_TRAVEL_LEAGUE,
		SpotanimID.CANNONBALL_TRAVEL_GRANITE_LEAGUE, SpotanimID.CANNONBALL_TRAVEL_BIG);
	/** What monsters throw and shoot: the first and last of every row. Whatever else flies is magic. */
	private static final int[][] MISSILES = {
		{SpotanimID.IRON_ARROW_TRAVEL, SpotanimID.FIRE_ARROW_TRAVEL},
		{SpotanimID.CROSSBOWBOLT_TRAVEL, SpotanimID.DRAGON_TKNIFE_TRAVEL},
		{SpotanimID.BLACK_DART_TRAVEL, SpotanimID.BLACK_DART_TRAVEL},
		{SpotanimID.BRONZE_JAVELIN_TRAVEL, SpotanimID.RUNE_JAVELIN_TRAVEL},
		{SpotanimID.BRONZE_TKNIFE_TRAVEL, SpotanimID.RUNE_TKNIFE_TRAVEL},
		{SpotanimID.BRONZE_DART_TRAVEL, SpotanimID.RUNE_DART_TRAVEL},
		{SpotanimID.OGRE_ARROW_TRAVEL, SpotanimID.OGRE_ARROW_TRAVEL},
		{SpotanimID.DAGANNOTH_ARROW_SPOTANIM_TRAVEL, SpotanimID.DAGANNOTH_ARROW_SPOTANIM_TRAVEL},
		{SpotanimID.II_DRAGON_ARROW_NORMAL_PROJANIM, SpotanimID.II_DRAGON_DART_PROJANIM},
		{SpotanimID.GODWARS_ARMADYL_BOLT_ATTACK_PROJANIM, SpotanimID.GODWARS_ARMADYL_BOLT_ATTACK_PROJANIM},
		{SpotanimID.DRAGON_JAVELIN_TRAVEL, SpotanimID.DRAGON_JAVELIN_TRAVEL},
		{SpotanimID.AMETHYST_ARROW_TRAVEL, SpotanimID.AMETHYST_JAVELIN_TRAVEL},
		{SpotanimID.DRAGON_CROSSBOWBOLT_TRAVEL, SpotanimID.DRAGON_CROSSBOWBOLT_TRAVEL},
	};
	/** Spells that don't fly to someone, but appear around them. */
	private static final int[][] SPELLS = {
		{SpotanimID.SARADOMIN_LIGHTNING, SpotanimID.ZAMORAK_FLAME},
		{SpotanimID.ICE_RUSH_TRAVEL, SpotanimID.SMOKE_BARRAGE_IMPACT},
		{SpotanimID.SHADOW_BARRAGE_IMPACT_FAST, SpotanimID.SHADOW_BARRAGE_IMPACT_FAST},
		{SpotanimID.SHADOW_BARRAGE_IMPACT_MED, SpotanimID.SHADOW_BARRAGE_IMPACT_MED},
		{SpotanimID.ICE_BARRAGE_IMPACT_LONG, SpotanimID.SHADOW_BARRAGE_IMPACT_LARGE},
	};

	private final Client client;
	private final ItemManager itemManager;
	private final List<Arrival> arrivals = new ArrayList<>();

	/** For when something is on its way. The game keeps saying that until it's there. */
	void move(Projectile projectile)
	{
		Actor target = projectile.getTargetActor();
		boolean known = arrivals.stream().anyMatch(arrival -> arrival.what == projectile);
		if (target != null && !known)
		{
			arrivals.add(new Arrival(projectile, target, projectile.getEndCycle(), getStyle(projectile)));
		}
	}

	/** For when something appears around someone. */
	void change(Actor actor)
	{
		for (ActorSpotAnim now : actor.getSpotAnims())
		{
			if (isIn(SPELLS, now.getId()))
			{
				arrivals.add(new Arrival(now, actor, Math.max(now.getStartCycle(), client.getGameCycle()), HitStyle.MAGIC));
			}
		}
	}

	/** @return what someone is hit with now */
	HitStyle get(Actor target)
	{
		int now = client.getGameCycle();
		arrivals.removeIf(arrival -> now - arrival.time > MARGIN);
		HitStyle style = HitStyle.MELEE;
		int nearest = MARGIN + 1;
		for (Arrival arrival : arrivals)
		{
			int distance = Math.abs(now - arrival.time);
			if (arrival.target == target && distance < nearest)
			{
				nearest = distance;
				style = arrival.style;
			}
		}
		return style;
	}

	void clear()
	{
		arrivals.clear();
	}

	private HitStyle getStyle(Projectile projectile)
	{
		if (CANNONBALLS.contains(projectile.getId()))
		{
			return HitStyle.CANNON;
		}
		boolean ranged = isIn(MISSILES, projectile.getId()) || projectile.getSourceActor() instanceof Player
			&& isRanged(getWeapon((Player) projectile.getSourceActor()));
		return ranged ? HitStyle.RANGED : HitStyle.MAGIC;
	}

	@Nullable
	private ItemStats getWeapon(Player player)
	{
		int weapon = player.getPlayerComposition().getEquipmentId(KitType.WEAPON);
		return weapon < 0 ? null : itemManager.getItemStats(weapon);
	}

	static boolean isRanged(@Nullable ItemStats stats)
	{
		ItemEquipmentStats bonuses = stats == null ? null : stats.getEquipment();
		return bonuses != null && bonuses.getArange() > Math.max(bonuses.getAmagic(),
			Math.max(bonuses.getAstab(), Math.max(bonuses.getAslash(), bonuses.getAcrush())));
	}

	private static boolean isIn(int[][] rows, int id)
	{
		return IntStream.range(0, rows.length).anyMatch(i -> id >= rows[i][0] && id <= rows[i][1]);
	}

	@RequiredArgsConstructor
	private static class Arrival
	{
		private final Object what;
		private final Actor target;
		/** In the game's own count of client ticks. */
		private final int time;
		private final HitStyle style;
	}
}
