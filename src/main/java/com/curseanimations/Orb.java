package com.curseanimations;

import java.awt.Color;
import java.util.Arrays;
import java.util.function.Supplier;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.Player;

/**
 * An orb that floats near the player. It can be any size, and see-through.
 */
class Orb extends PlayerObject
{
	/** A white ball. The Orb of the Mage Training Arena uses it, for example. Models have no gameval constants. */
	private static final int MODEL = 10589;
	private static final short MODEL_COLOUR = 127;
	private static final float MODEL_RADIUS = 32;
	private static final float MODEL_MIDDLE_Y = -34;
	private static final float MODEL_MIDDLE_Z = -1;

	private final float[] x;
	private final float[] y;
	private final float[] z;
	private final byte[] transparencies;
	private float[] middle;
	private float radius;
	private float opacity;

	private Orb(Client client, Supplier<Player> who, ModelData ball, Color colour)
	{
		super(client, who);
		// the model that this makes uses the same arrays, so it can be changed later
		ModelData own = ball.cloneVertices()
			.cloneTransparencies(true)
			.cloneColors()
			.recolor(MODEL_COLOUR, JagexColor.rgbToHSL(colour.getRGB(), 1.0d));
		transparencies = own.getFaceTransparencies();
		x = own.getVerticesX().clone();
		y = own.getVerticesY().clone();
		z = own.getVerticesZ().clone();
		// lit from above, like the game's own spell effects
		setModel(own.light(ModelData.DEFAULT_AMBIENT + 16, 1200, -30, -50, -30));
	}

	/** @return null if the game is still loading the model */
	static Orb create(Client client, Supplier<Player> who, Color colour)
	{
		ModelData ball = client.loadModelData(MODEL);
		return ball == null ? null : new Orb(client, who, ball, colour);
	}

	/**
	 * @param middle where it is, in the player's model
	 * @param opacity from 0 to 1, which is solid
	 */
	void set(float[] middle, float radius, float opacity)
	{
		this.middle = middle;
		this.radius = radius;
		this.opacity = opacity;
	}

	/** @return its radius in model units. RuneLite uses getRadius for something else. */
	float getSize()
	{
		return radius;
	}

	/** @return how much light it gives: more if it's larger, and less if it's more see-through */
	float getLight()
	{
		return radius * radius * opacity;
	}

	@Override
	protected float[] getMiddle()
	{
		return middle;
	}

	@Override
	public Model getModel()
	{
		Model model = super.getModel();
		float scale = radius / MODEL_RADIUS;
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			model.getVerticesX()[i] = x[i] * scale;
			model.getVerticesY()[i] = (y[i] - MODEL_MIDDLE_Y) * scale;
			model.getVerticesZ()[i] = (z[i] - MODEL_MIDDLE_Z) * scale;
		}
		Arrays.fill(transparencies, (byte) Math.round(255 * (1 - opacity)));
		model.translate(0, 0, 0); // makes the game measure it again
		return model;
	}
}
