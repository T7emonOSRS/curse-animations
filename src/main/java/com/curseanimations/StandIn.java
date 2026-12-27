package com.curseanimations;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Player;

/**
 * Stands in for the player: the same model in the same place, but in a pose of our own.
 */
class StandIn extends PlayerObject
{
	/** In client ticks. Longer than a frame takes, even on a slow computer. */
	private static final int RECENTLY = 25;
	private static final int ROUNDING = 3;

	private final Client client;
	private Skeleton skeleton;
	private Pose pose;
	private float strength;
	private float legStrength;
	private int lastDrawn = -RECENTLY - 1;
	private boolean failed;

	StandIn(Client client, Player player)
	{
		super(client);
		this.client = client;
		// players are drawn in a way that keeps layers of clothing from showing through each other
		setRenderMode(player.getRenderMode());
	}

	/**
	 * @see Skeleton#apply
	 */
	void set(Skeleton skeleton, Pose pose, float strength, float legStrength)
	{
		this.skeleton = skeleton;
		this.pose = pose;
		this.strength = strength;
		this.legStrength = legStrength;
	}

	/**
	 * @return whether it's safe to hide the real player. If the game doesn't draw this for whatever reason, it's not.
	 */
	boolean isOnScreen()
	{
		return isActive() && client.getGameCycle() - lastDrawn <= RECENTLY;
	}

	/**
	 * @return whether the game can't draw this, so the real player should come back
	 */
	boolean hasFailed()
	{
		return failed;
	}

	@Override
	public Model getModel()
	{
		Player player = client.getLocalPlayer();
		Model model = player == null ? null : Skeleton.modelWithEmptyHands(player);
		if (model == null)
		{
			return null;
		}

		if (skeleton.fits(model))
		{
			skeleton.apply(model, pose, strength, legStrength);
			// the game has already measured the model, and it only does that again after a model has been moved
			model.translate(0, 0, 0);
			if (!isMeasured(model))
			{
				failed = true;
				return null;
			}
		}
		lastDrawn = client.getGameCycle();
		return model;
	}

	/**
	 * Checks that the game's measurements of a model are right, because drawing goes wrong if it's larger than that.
	 */
	private static boolean isMeasured(Model model)
	{
		model.calculateBoundsCylinder();
		float up = 0;
		float down = 0;
		double sideways = 0;
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			up = Math.max(up, -model.getVerticesY()[i]);
			down = Math.max(down, model.getVerticesY()[i]);
			sideways = Math.max(sideways, Math.hypot(model.getVerticesX()[i], model.getVerticesZ()[i]));
		}
		int below = model.getDiameter() - model.getRadius();
		return model.getRadius() + ROUNDING >= Math.hypot(sideways, up) && below + ROUNDING >= Math.hypot(sideways, down);
	}
}
