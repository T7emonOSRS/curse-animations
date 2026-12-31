package com.curseanimations;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.kit.KitType;

/**
 * Makes the player fight the way they did from 2009 to 2012: how they hold their weapon, and what their attacks look
 * like.
 */
class Combat
{
	private static final int NONE = -1;
	/** The game gives every kind of weapon a number. This one is for bows. */
	/** The animation that people shot any bow with. */
	static final int BOW_SHOT = 426;
	private static final Set<Integer> STAVES = Set.of(18, 21);
	/** How long it takes to get into the old way of standing and walking and out of it, in client ticks. */
	private static final float FADE = 8;
	/** How long it takes to go from standing to walking and so on. */
	private static final float CHANGE = 5;

	private final Client client;
	private final Supplier<Player> who;
	private final CurseAnimationsConfig config;
	private final Wardrobe wardrobe;
	/** This can also be blocking someone else's attack. */
	@Nullable
	private Attack attack;
	private boolean isBlock;
	/** The one before that, if it wasn't over yet. */
	@Nullable
	private Attack lastAttack;
	@Nullable
	private SpecialEffects effects;
	/** What the game's own animation was on the last client tick, and which frame of it. */
	private int lastAnimation = NONE;
	private int lastFrame;
	/** The game's animation for the last attack that was replaced. It can go on for longer than the old one. */
	private int replaced = NONE;
	/** Whether the next attack with Goliath gloves is the second one. */
	private boolean second;
	/** The old animation for how the player stands or walks, or null if there's nothing special about that. */
	@Nullable
	private Integer stance;
	private int time;
	/** The one before that. */
	@Nullable
	private Integer lastStance;
	private int lastTime;
	/** How much of it there is now, from 0 to 1. */
	private float amount;

	/** @param who gives the player that this is for, or null if they aren't there */
	Combat(Client client, CurseAnimationsConfig config, Wardrobe wardrobe, Supplier<Player> who)
	{
		this.client = client;
		this.config = config;
		this.wardrobe = wardrobe;
		this.who = who;
	}

	/** Moves on by one client tick. */
	void tick(Player player)
	{
		int animation = player.getAnimation();
		int frame = player.getAnimationFrame();
		boolean started = animation != lastAnimation || frame < lastFrame;
		lastAnimation = animation;
		lastFrame = frame;
		if (lastAttack != null && !lastAttack.letGo())
		{
			lastAttack = null;
		}
		if (attack != null && !attack.tick())
		{
			lastAttack = attack.isOver() ? lastAttack : attack;
			attack = null;
		}
		if (effects != null && !effects.tick())
		{
			effects = null;
		}
		if (animation != replaced)
		{
			replaced = NONE;
		}

		Weapon weapon = Skeleton.hasOne(player) ? Weapon.of(player.getPlayerComposition(), config, isMe(player)) : null;
		if (started && animation != NONE)
		{
			attack(player, weapon, animation);
		}
		stand(player, weapon, animation);
	}

	/** Plays what goes with one of the game's attacks, if there is anything. */
	private void attack(Player player, @Nullable Weapon weapon, int animation)
	{
		Outfit outfit = wardrobe.getOutfit();
		Motion motion = outfit == null ? null : getMotion(player, outfit, weapon, animation);
		if (motion == null)
		{
			return;
		}

		OldLibrary library = outfit.getLibrary();
		lastAttack = attack == null ? lastAttack : attack;
		attack = new Attack(client, who, player, animation, motion, config.stances() && weapon != null && library != null);
		isBlock = BlockAnimations.contains(animation);
		replaced = animation;
		Special special = Special.of(weapon, animation);
		if (special != null && library != null)
		{
			stopEffects();
			effects = new SpecialEffects(client, library, special, player);
		}
	}

	@Nullable
	private Motion getMotion(Player player, Outfit outfit, @Nullable Weapon weapon, int animation)
	{
		Special special = Special.of(weapon, animation);
		if (special != null)
		{
			return special.isOn(config) ? outfit.getMotion(special.animation, false) : null;
		}
		if (outfit.getLibrary() != null && isMe(player) && player.getInteracting() != null
			&& config.stormOfArmadyl().animations.contains(animation) && weapon != Weapon.TRIDENT)
		{
			return outfit.getMotion(holdsStaff() ? StormSpells.WITH_STAFF : StormSpells.WITHOUT_STAFF, false);
		}
		if (outfit.getLibrary() != null && config.goliathGloves().isAttack(animation))
		{
			second = !second;
			return outfit.getMotion(GoliathGloves.getAttack(animation, !second), false);
		}
		if (animation == AnimationID.HUMAN_BOW)
		{
			return config.bowShot() && wardrobe.isBow(player) ? outfit.getMotion(BOW_SHOT, false) : null;
		}
		if (weapon == null)
		{
			return null;
		}
		if (!config.oldAttacks())
		{
			return null;
		}

		Integer old = weapon.getAttack(animation);
		if (old == null && BlockAnimations.contains(animation) && !hasShield(player.getPlayerComposition()))
		{
			old = weapon.getBlock();
		}
		return old == null ? null : outfit.getMotion(old, false);
	}

	/**
	 * @return whether the player is attacking or eating, for example, which is more important than anything that this adds.
	 * Blocking a hit isn't.
	 */
	static boolean isBusy(Player player)
	{
		int animation = player.getAnimation();
		return animation != NONE && !BlockAnimations.contains(animation) || !Skeleton.hasOne(player);
	}

	private boolean isMe(Player player)
	{
		return player == client.getLocalPlayer();
	}

	/** @return whether the player holds a staff that they can cast spells with. The game only says that about you. */
	private boolean holdsStaff()
	{
		return STAVES.contains(client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY));
	}

	private static boolean hasShield(PlayerComposition composition)
	{
		return composition.getEquipmentId(KitType.SHIELD) != NONE;
	}

	private void stand(Player player, @Nullable Weapon weapon, int animation)
	{
		Gait gait = Gait.of(player);
		boolean holds = config.stances() && weapon != null && wardrobe.hasOldFiles();
		Integer now = holds && gait != null ? (Integer) weapon.getAnimation(gait) : null;
		if (now == null)
		{
			amount = Math.max(0, amount - 1 / FADE);
			if (!holds || amount == 0)
			{
				stance = null;
				lastStance = null;
				amount = 0;
			}
			return;
		}

		time++;
		lastTime++;
		if (!now.equals(stance))
		{
			lastStance = stance;
			lastTime = time;
			stance = now;
			time = 0;
		}
		boolean free = animation == NONE || animation == replaced;
		amount = Math.max(0, Math.min(1, amount + (free ? 1 : -1) / FADE));
	}

	/** @return whether what the player holds could be used or held differently */
	boolean isOutfitNeeded(Player player)
	{
		boolean goliath = config.goliathGloves().isFor(player.getPlayerComposition().getEquipmentId(KitType.WEAPON))
			&& (isMe(player) || player.getInteracting() != null);
		boolean storm = isMe(player) && config.stormOfArmadyl() != StormSpells.OFF;
		boolean bow = config.bowShot() && wardrobe.isBow(player);
		return wardrobe.hasOldFiles() && (bow || goliath || storm || isInOldFiles(player));
	}

	/** @return whether what the player holds is used or held differently with the old files */
	boolean isInOldFiles(Player player)
	{
		Weapon weapon = Weapon.of(player.getPlayerComposition(), config, isMe(player));
		return weapon != null
			&& (config.stances() || config.oldAttacks() || config.specials() && Special.isFor(weapon));
	}

	/** @return whether the player attacks someone. Blocking doesn't count, because it goes together with other things. */
	boolean isAttacking()
	{
		return attack != null && !isBlock;
	}

	/** @return whether this is something that the player holds during an attack, like the arrow on a bow */
	boolean isHeld(ActorSpotAnim spell)
	{
		return attack != null && attack.isHeld(spell);
	}

	/** @return what the player's body does because of this. The later ones build on the earlier ones. */
	List<Act> getActs()
	{
		List<Act> acts = new ArrayList<>();
		if (stance != null && amount > 0)
		{
			acts.add(this::move);
		}
		if (lastAttack != null)
		{
			acts.add(lastAttack);
		}
		if (attack != null)
		{
			acts.add(attack);
		}
		return acts;
	}

	private void move(Skeleton body, float[][] points)
	{
		Outfit outfit = wardrobe.getOutfit();
		if (outfit == null || stance == null)
		{
			return;
		}

		float strength = Act.ease(amount);
		float change = lastStance == null ? 1 : Math.min(1, (time + 1) / CHANGE);
		if (change < 1)
		{
			move(outfit.getMotion(lastStance, true), body, points, lastTime, strength);
		}
		move(outfit.getMotion(stance, true), body, points, time, strength * Act.ease(change));
	}

	private static void move(@Nullable Motion motion, Skeleton body, float[][] points, float time, float strength)
	{
		if (motion != null)
		{
			motion.move(body, points, time, strength, 0);
		}
	}

	/** For when someone takes damage. */
	void hit(Actor actor)
	{
		if (effects != null)
		{
			effects.hit(actor);
		}
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		if (effects != null)
		{
			effects.paint(graphics);
		}
	}

	void stop()
	{
		stopEffects();
		attack = null;
		lastAttack = null;
		stance = null;
		lastStance = null;
		amount = 0;
		lastAnimation = NONE;
		replaced = NONE;
	}

	private void stopEffects()
	{
		if (effects != null)
		{
			effects.stop();
			effects = null;
		}
	}
}
