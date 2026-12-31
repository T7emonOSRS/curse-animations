package com.curseanimations;

import java.awt.Color;
import net.runelite.api.Client;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/**
 * A model of flat ribbons that can be bent into any shape. Each of them is a Turmoil bolt that Old School has for Nex,
 * but pulled straight.
 */
class Ribbons
{
	/** A bolt is a chain of this many joints. */
	static final int JOINTS = 11;

	/** Model used by SpotanimID.NEX_TURMOIL. Models have no gameval constants. */
	private static final int MODEL = 43211;
	private static final short MODEL_COLOUR = (short) 32472;
	/** The joints are 6 units apart, from x = -30 to x = 30. Each has four points, 1 unit away from y = -70 and z = 0. */
	private static final int FIRST_JOINT_X = -30;
	private static final int JOINT_SPACING = 6;
	private static final int MODEL_MIDDLE_Y = -70;
	/** How far apart the bolts are when they're put together, to be able to tell them apart afterwards. */
	private static final int SPREAD = 10;
	private static final float THICKNESS = 2;

	private final Model model;
	/** Which ribbon and which joint every point belongs to, and which corner of it. */
	private final int[] ribbons;
	private final int[] joints;
	private final int[] sides;
	private final int[] fronts;
	private final float[][][] middles;
	private final float[][][] edges;

	private Ribbons(ModelData bolts, int count, Color colour)
	{
		// the model that this makes uses the same arrays, so it can be changed later
		ModelData own = bolts.cloneVertices()
			.cloneColors()
			.recolor(MODEL_COLOUR, JagexColor.rgbToHSL(colour.getRGB(), 1.0d));
		int points = own.getVerticesCount();
		ribbons = new int[points];
		joints = new int[points];
		sides = new int[points];
		fronts = new int[points];
		for (int i = 0; i < points; i++)
		{
			ribbons[i] = Math.round(own.getVerticesZ()[i] / SPREAD);
			joints[i] = Math.round((own.getVerticesX()[i] - FIRST_JOINT_X) / JOINT_SPACING);
			sides[i] = Math.round(own.getVerticesY()[i] - MODEL_MIDDLE_Y);
			fronts[i] = Math.round(own.getVerticesZ()[i] - ribbons[i] * SPREAD);
		}
		middles = new float[count][JOINTS][3];
		edges = new float[count][JOINTS][3];
		// the light comes from above, so one edge is brighter than the other
		model = own.light(ModelData.DEFAULT_AMBIENT + 28, 750, 0, -50, -20);
	}

	/** @return null if the game is still loading the model */
	static Ribbons create(Client client, int count, Color colour)
	{
		ModelData[] bolts = new ModelData[count];
		for (int i = 0; i < count; i++)
		{
			ModelData bolt = client.loadModelData(MODEL);
			if (bolt == null)
			{
				return null;
			}
			bolts[i] = bolt.cloneVertices().translate(0, 0, i * SPREAD);
		}
		return new Ribbons(client.mergeModels(bolts), count, colour);
	}

	/**
	 * @param middles where each joint of the ribbon is
	 * @param edges from there to the lower edge, for each joint. The upper edge is just as far away on the other side.
	 */
	void bend(int ribbon, float[][] middles, float[][] edges)
	{
		this.middles[ribbon] = middles;
		this.edges[ribbon] = edges;
	}

	/** @return where the joints of a ribbon are */
	float[][] getJoints(int ribbon)
	{
		return middles[ribbon];
	}

	Model getModel()
	{
		float[][][] fronts = new float[middles.length][JOINTS][];
		for (int ribbon = 0; ribbon < middles.length; ribbon++)
		{
			for (int joint = 0; joint < JOINTS; joint++)
			{
				fronts[ribbon][joint] = getFront(ribbon, joint);
			}
		}

		for (int i = 0; i < joints.length; i++)
		{
			float[] middle = middles[ribbons[i]][joints[i]];
			float[] edge = edges[ribbons[i]][joints[i]];
			float[] front = fronts[ribbons[i]][joints[i]];
			model.getVerticesX()[i] = middle[0] + sides[i] * edge[0] + this.fronts[i] * front[0];
			model.getVerticesY()[i] = middle[1] + sides[i] * edge[1] + this.fronts[i] * front[1];
			model.getVerticesZ()[i] = middle[2] + sides[i] * edge[2] + this.fronts[i] * front[2];
		}
		model.translate(0, 0, 0); // makes the game measure it again
		return model;
	}

	/** @return from the middle to the front of the ribbon, at right angles to both the ribbon and its edge */
	private float[] getFront(int ribbon, int joint)
	{
		float[] before = middles[ribbon][Math.max(0, joint - 1)];
		float[] after = middles[ribbon][Math.min(JOINTS - 1, joint + 1)];
		float[] along = {after[0] - before[0], after[1] - before[1], after[2] - before[2]};
		float[] edge = edges[ribbon][joint];
		float x = along[1] * edge[2] - along[2] * edge[1];
		float y = along[2] * edge[0] - along[0] * edge[2];
		float z = along[0] * edge[1] - along[1] * edge[0];
		float scale = THICKNESS / 2 / Math.max(0.001f, (float) Math.sqrt(x * x + y * y + z * z));
		return new float[]{x * scale, y * scale, z * scale};
	}
}
