package com.curseanimations;

import java.util.function.Supplier;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * The curses that have an animation. If two of them turn on at the same moment, they play together, with the movement of
 * the first one here.
 */
@RequiredArgsConstructor
enum Curse
{
	TURMOIL(Movement.TURMOIL)
	{
		@Override
		Spell createSpell(Client client, Supplier<Player> who, CurseAnimationsConfig config)
		{
			return Electricity.create(client, who, config.electricityColour(), config.hdEffects());
		}
	},
	BERSERKER(Movement.BERSERKER)
	{
		@Override
		Spell createSpell(Client client, Supplier<Player> who, CurseAnimationsConfig config)
		{
			return Orbs.create(client, who, config.orbColour(), config.hdEffects());
		}
	};

	@Getter
	private final Movement movement;

	/** @return null if the game is still loading what's needed */
	abstract Spell createSpell(Client client, Supplier<Player> who, CurseAnimationsConfig config);
}
