package com.curseanimations;

import net.runelite.api.Client;

/**
 * The curses that have an animation. If two of them turn on at the same moment, they play together, with the movement of
 * the first one here.
 */
enum Curse
{
	TURMOIL(Movement.TURMOIL)
	{
		@Override
		Spell createSpell(Client client, CurseAnimationsConfig config)
		{
			return Electricity.create(client, config.electricityColour());
		}
	},
	BERSERKER(Movement.BERSERKER)
	{
		@Override
		Spell createSpell(Client client, CurseAnimationsConfig config)
		{
			return Orbs.create(client, config.orbColour());
		}
	};

	private final Movement movement;

	Curse(Movement movement)
	{
		this.movement = movement;
	}

	Movement getMovement()
	{
		return movement;
	}

	/**
	 * @return null if the game is still loading what's needed
	 */
	abstract Spell createSpell(Client client, CurseAnimationsConfig config);
}
