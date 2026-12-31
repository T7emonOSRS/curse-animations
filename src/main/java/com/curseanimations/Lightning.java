package com.curseanimations;

import java.awt.Color;
import java.util.Random;
import java.util.function.Supplier;
import lombok.Getter;
import net.runelite.api.AnimationController;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.Player;
import net.runelite.api.gameval.AnimationID;

/**
 * A strand of electricity between the player's fists.
 * <p>
 * It's the Turmoil bolt that Old School has for Nex, stretched from one fist to the other.
 */
class Lightning extends PlayerObject
{
	/** Model used by SpotanimID.NEX_TURMOIL. Models have no gameval constants. */
	private static final int MODEL = 43211;
	private static final short MODEL_COLOUR = (short) 32472;
	/** The bolt is a chain of 11 joints, which start out 6 units apart from x = -30 to x = 30. */
	private static final int JOINTS = 11;
	private static final int FIRST_JOINT_X = -30;
	private static final float JOINT_SPACING = 6;
	/** The frames of its animation that show the whole bolt, each in a different shape. */
	private static final int FIRST_SHAPE = 3;
	private static final int SHAPES = 27;

	private final Random random = new Random();
	private float[] from;
	private float[] to;
	private float thickness;
	private float zigzag;
	private float arc;
	/** Where the joints were when the game last drew this. */
	@Getter
	private float[][] joints = {};

	private Lightning(Client client, Supplier<Player> who, ModelData model, Color colour)
	{
		super(client, who);
		// lit brighter and flatter than usual, so it glows instead of looking like a solid object
		setModel(model.cloneColors()
			.recolor(MODEL_COLOUR, JagexColor.rgbToHSL(colour.getRGB(), 1.0d))
			.light(ModelData.DEFAULT_AMBIENT + 64, ModelData.DEFAULT_CONTRAST + 2000,
				ModelData.DEFAULT_X, ModelData.DEFAULT_Y, ModelData.DEFAULT_Z));
		setAnimationController(new AnimationController(client, AnimationID.NEX_TURMOIL_SPOTANIM));
	}

	/** @return null if the game is still loading the model */
	static Lightning create(Client client, Supplier<Player> who, Color colour)
	{
		ModelData model = client.loadModelData(MODEL);
		return model == null ? null : new Lightning(client, who, model, colour);
	}

	/**
	 * Jumps to another shape.
	 *
	 * @param thickness 1 is as thick as the original
	 * @param zigzag how tall the zigzag is. At 1 it's as tall as it is wide.
	 */
	void crackle(float thickness, float zigzag)
	{
		AnimationController controller = getAnimationController();
		int shape = controller.getFrame() - FIRST_SHAPE;
		controller.setFrame(FIRST_SHAPE + Math.floorMod(shape + 1 + random.nextInt(SHAPES - 1), SHAPES));
		this.thickness = thickness;
		this.zigzag = zigzag;
	}

	/**
	 * @param from the right fist, in the player's model
	 * @param to the left fist
	 * @param arc how far the middle bows upwards
	 */
	void connect(float[] from, float[] to, float arc)
	{
		this.from = from;
		this.to = to;
		this.arc = arc;
	}

	@Override
	protected float[] getMiddle()
	{
		return new float[]{0, 0, (from[2] + to[2]) / 2};
	}

	@Override
	public Model getModel()
	{
		// the animated model is a fresh copy every time, so its points can be moved freely
		Model model = super.getModel();
		stretch(model.getVerticesX(), from[0], to[0], 0);
		stretch(model.getVerticesY(), from[1], to[1], -arc); // up is negative
		float middle = getMiddle()[2];
		stretch(model.getVerticesZ(), from[2] - middle, to[2] - middle, 0);

		float[] x = model.getVerticesX();
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			x[i] = Math.max(from[0], Math.min(to[0], x[i]));
		}
		joints = findJoints(model);
		return model;
	}

	private float[][] findJoints(Model model)
	{
		float[] restX = getBaseModel().getVerticesX();
		int count = getBaseModel().getVerticesCount();
		float[][] middles = new float[JOINTS][3];
		for (int i = 0; i < count; i++)
		{
			float[] middle = middles[joint(restX[i])];
			middle[0] += model.getVerticesX()[i] * JOINTS / count;
			middle[1] += model.getVerticesY()[i] * JOINTS / count;
			middle[2] += model.getVerticesZ()[i] * JOINTS / count;
		}
		return middles;
	}

	/**
	 * Moves the bolt's joints along one axis, so the first is at one fist, the last is at the other, and the rest
	 * zigzag in between.
	 */
	private void stretch(float[] points, float first, float last, float bow)
	{
		float[] restX = getBaseModel().getVerticesX();
		int count = getBaseModel().getVerticesCount();
		float[] joints = new float[JOINTS];
		for (int i = 0; i < count; i++)
		{
			joints[joint(restX[i])] += points[i] * JOINTS / count;
		}

		for (int i = 0; i < count; i++)
		{
			int joint = joint(restX[i]);
			float along = joint / (JOINTS - 1f);
			float offset = joints[joint] - mix(joints[0], joints[JOINTS - 1], along);
			float target = mix(first, last, along) + offset * zigzag + bow * 4 * along * (1 - along);
			points[i] = target + (points[i] - joints[joint]) * thickness;
		}
	}

	private static int joint(float restX)
	{
		return Math.round((restX - FIRST_JOINT_X) / JOINT_SPACING);
	}

	private static float mix(float from, float to, float progress)
	{
		return from + (to - from) * progress;
	}
}
