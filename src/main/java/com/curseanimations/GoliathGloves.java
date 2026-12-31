package com.curseanimations;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.AnimationID;

/**
 * When people attack like someone with Goliath gloves from 2011: a jab with a spinning punch after it, or an uppercut.
 */
@RequiredArgsConstructor
public enum GoliathGloves
{
	OFF("Off"), UNARMED("Unarmed"), MELEE("All melee attacks");

	static final Set<Integer> ANIMATIONS = Set.of(14307, 14393);
	private static final Set<Integer> PUNCHES = Set.of(AnimationID.HUMAN_UNARMEDPUNCH, AnimationID.HUMAN_UNARMEDPUNCH_QUICK);
	private static final Set<Integer> KICKS = Set.of(AnimationID.HUMAN_UNARMEDKICK, AnimationID.HUMAN_UNARMEDKICK_QUICK);
	/** Everything that people do with a weapon for melee, except for special attacks. */
	private static final Set<Integer> WEAPONS = Set.of(
		AnimationID.HUMAN_DDAGGER_LUNGE, AnimationID.HUMAN_DDAGGER_HACK, AnimationID.HUMAN_DSPEAR_SLASH,
		AnimationID.HUMAN_DSPEAR_STAB, AnimationID.HUMAN_DSPEAR_LUNGE, AnimationID.HUMAN_SWORD_STAB,
		AnimationID.HUMAN_SWORD_SLASH, AnimationID.HUMAN_SWORD_TRANSSLASH, AnimationID.HUMAN_SWORD_LUNGE,
		AnimationID.HUMAN_AXE_CHOP, AnimationID.HUMAN_TRANS_AXE_CHOP, AnimationID.HUMAN_AXE_HACK,
		AnimationID.HUMAN_AXE_SMASH, AnimationID.HUMAN_BLUNT_SPIKE, AnimationID.HUMAN_BLUNT_POUND,
		AnimationID.HUMAN_BLUNT_PUMMEL, AnimationID.HUMAN_DHSWORD_STAB, AnimationID.HUMAN_DHSWORD_CHOP,
		AnimationID.HUMAN_DHSWORD_SLASH, AnimationID.HUMAN_DHSWORD_LUNGE, AnimationID.HUMAN_DHSWORD_SPIN,
		AnimationID.HUMAN_STAFF_SPIKE, AnimationID.HUMAN_STAFF_POUND, AnimationID.HUMAN_STAFF_PUMMEL,
		AnimationID.HUMAN_STAFFORB_SPIKE, AnimationID.HUMAN_STAFFORB_POUND, AnimationID.HUMAN_STAFFORB_PUMMEL,
		AnimationID.HUMAN_SPEAR_SPIKE, AnimationID.HUMAN_SPEAR_LUNGE, AnimationID.HUMAN_FARMERSFORK_STAB,
		AnimationID.HUMAN_SCYTHE_SLASH, AnimationID.HUMAN_SCYTHE_LUNGE, AnimationID.HUMAN_SCYTHE_SPIN,
		AnimationID.HUMAN_SCYTHE_SWEEP, AnimationID.WILD_CAVE_CHAINMACE_CRUSH, AnimationID.WILD_CAVE_CHAINMACE_STAB,
		AnimationID.HUMAN_BANNER_SPIKE, AnimationID.HUMAN_RUBBER_CHICKEN_ATTACK, AnimationID.HUMAN_BOXING_JAB,
		AnimationID.SLAYER_ABYSSAL_WHIP_ATTACK, AnimationID.SLAYER_GRANITE_MAUL_ATTACK,
		AnimationID.HUMAN_ZAMORAKSPEAR_LUNGE, AnimationID.HUMAN_ZAMORAKSPEAR_STAB, AnimationID.HUMAN_ZAMORAKSPEAR_SLASH,
		AnimationID.HUMAN_ZAMORAKSPEAR_LUNGE_FEMALE, AnimationID.HUMAN_ZAMORAKSPEAR_STAB_FEMALE,
		AnimationID.HUMAN_ZAMORAKSPEAR_SLASH_FEMALE, AnimationID.BARROW_GUTHAN_CRUSH, AnimationID.BARROW_DHAROK_SLASH,
		AnimationID.BARROW_DHAROK_CRUSH, AnimationID.BARROW_TORAG_CRUSH, AnimationID.BARROWS_QUARTERSTAFF_ATTACK,
		AnimationID.BARROWS_WAR_SPEAR_STAB, AnimationID.BARROWS_WAR_SPEAR_SLASH, AnimationID.BARROWS_WAR_SPEAR_CRUSH,
		AnimationID.ABYSSAL_DAGGER_HACK, AnimationID.ABYSSAL_DAGGER_LUNGE, AnimationID.ABYSSAL_BLUDGEON_CRUSH,
		AnimationID.HUMAN_INQUISITORS_MACE_CRUSH, AnimationID.HUMAN_NIGHTMARE_STAFF_CRUSH,
		AnimationID.DH_SWORD_UPDATE_SLASH, AnimationID.DH_SWORD_UPDATE_CHOP, AnimationID.DH_SWORD_UPDATE_SMASH,
		AnimationID.HUMAN_DINHS_BULWARK_CRUSH, AnimationID.HUMAN_ELDER_MAUL_ATTACK, AnimationID.DCLAWS_HUMAN_ATTACK,
		AnimationID.IVANDIS_FLAIL_ATTACK, AnimationID.SCYTHE_OF_VITUR_ATTACK, AnimationID.GHRAZI_RAPIER_ATTACK,
		AnimationID.HUMAN_DHUNTER_LANCE_ATTACK, AnimationID.HUMAN_DHUNTER_LANCE_SLASH,
		AnimationID.HUMAN_DHUNTER_LANCE_CRUSH, AnimationID.HUMAN_SWORD_SLASH_WITHDAGGER,
		AnimationID.HUMAN_CARROT_SWORD_ATTACK, AnimationID.HUMAN_TROPHY_LEAGUE03_ATTACK,
		AnimationID.HUMAN_BANNER_LEAGUE03_ATTACK, AnimationID.HUMAN_OSMUMTENS_FANG, AnimationID.ANCIENT_AXE_SLASH,
		AnimationID.ANCIENT_AXE_CRUSH, AnimationID.HUMAN_2H_AXE_ATTACK, AnimationID.PMOON_MACUAHUITL_CRUSH,
		AnimationID.SULPHUR_BLADE_SLASH, AnimationID.HUMAN_SPELLSPEAR_STAB, AnimationID.HUMAN_HALBERD_VIRULENCE_01,
		AnimationID.HUMAN_HALBERD_VIRULENCE_02, AnimationID.HUMAN_HALBERD_VIRULENCE_03,
		AnimationID.HUMAN_HALBERD_VIRULENCE_04, AnimationID.HUMAN_SWORD_SLASH_WITHSOUND,
		AnimationID.HUMAN_BLUNT_POUND_WITHSOUND, AnimationID.HUMAN_SPEAR_SPIKE_WITHSOUND,
		AnimationID.HUMAN_KARAMBIT_ATTACK, AnimationID.HUMAN_INFERNAL_TECPATL_ATTACK,
		AnimationID.HUMAN_WEAPONS_ARANEI_MAGIC_MADE_SWORD_SLASH, AnimationID.HUMAN_WEAPONS_HALLOWED_FLAIL01_ATTACK01,
		AnimationID.HUMAN_WEAPONS_HALLOWED_FLAIL01_ATTACK02, AnimationID.HUMAN_WEAPONS_CRIMSON_KISTEN_ATTACK,
		AnimationID.HUMAN_WEAPONS_CRIMSON_KISTEN_ATTACK_ALT, AnimationID.HUMAN_HALLOWFELL_CHOP,
		AnimationID.HUMAN_HALLOWFELL_SMASH, AnimationID.HUMAN_HALLOWFELL_SLASH
	);

	private final String name;

	/** @return whether the player could attack like this with what they hold */
	boolean isFor(int weapon)
	{
		return this == MELEE || this == UNARMED && weapon < 0;
	}

	/** @return whether someone who plays this animation attacks like this */
	boolean isAttack(int animation)
	{
		boolean unarmed = PUNCHES.contains(animation) || KICKS.contains(animation);
		return this != OFF && unarmed || this == MELEE && WEAPONS.contains(animation);
	}

	/**
	 * @param animation what the game plays now
	 * @param second whether it's the turn of the second one, for what isn't a punch or a kick
	 * @return the animation of 2011 for that
	 */
	static int getAttack(int animation, boolean second)
	{
		return KICKS.contains(animation) || second && !PUNCHES.contains(animation) ? 14393 : 14307;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
