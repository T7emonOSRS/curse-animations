package com.curseanimations;

import java.util.function.Supplier;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;

/**
 * Something that's drawn where the player is, facing the same way.
 */
abstract class PlayerObject extends RuneLiteObject
{
	private final Client client;
	private final Supplier<Player> who;

	/** @param who gives the player, or null if they aren't there */
	PlayerObject(Client client, Supplier<Player> who)
	{
		super(client);
		this.client = client;
		this.who = who;
	}

	void setVisible(Player player, boolean visible)
	{
		if (visible != isActive())
		{
			follow(player);
			setActive(visible);
		}
	}

	@Override
	public void tick(int ticksSinceLastFrame)
	{
		Player player = who.get();
		if (player != null)
		{
			follow(player);
		}
	}

	private void follow(Player player)
	{
		LocalPoint location = player.getLocalLocation();
		int plane = player.getWorldView().getPlane();
		int orientation = player.getCurrentOrientation();
		double sine = Math.sin(orientation * Perspective.UNIT);
		double cosine = Math.cos(orientation * Perspective.UNIT);
		float[] middle = getMiddle();
		setOrientation(orientation);
		setLocation(location.plus(
			(int) Math.round(middle[0] * cosine + middle[2] * sine),
			(int) Math.round(middle[2] * cosine - middle[0] * sine)), plane);
		// from the height the game draws the player at, which is slightly above the ground
		setZ(Perspective.getFootprintTileHeight(client, location, plane, player.getFootprintSize())
			- player.getAnimationHeightOffset() + Math.round(middle[1]));
	}

	/**
	 * Where the middle of this object is, in the player's model. The game draws whatever is closest to the camera on
	 * top, and it goes by the middle.
	 */
	protected float[] getMiddle()
	{
		return new float[3];
	}
}
