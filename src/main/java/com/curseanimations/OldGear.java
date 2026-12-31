package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import net.runelite.api.PlayerComposition;
import net.runelite.api.kit.KitType;

/**
 * Turns the game's own model of something from 2012 into {@link Gear} for the player.
 */
final class OldGear
{
	/** The colour of skin in models. The game gives it the colour of the player. The other one is a bit darker. */
	private static final int SKIN = 4550;
	private static final int DARK_SKIN = 4540;

	/**
	 * How light each material is, from 0 to 127. This is the average of its texture, because Old School can't show those
	 * textures.
	 */
	private static final int[][] MATERIALS = {
		{90, 88}, {91, 104}, {114, 75}, {125, 116}, {140, 96}, {142, 85}, {169, 105}, {179, 110}, {184, 88}, {205, 113}, {207, 94}, {219, 96},
		{231, 64}, {236, 105}, {239, 106}, {258, 116}, {271, 67}, {281, 85}, {286, 77}, {291, 89}, {294, 114}, {303, 106}, {338, 76}, {435, 90},
		{659, 89}, {660, 102}, {661, 76}, {663, 115}, {724, 106}, {726, 84}, {894, 88}, {927, 37}, {1032, 90}, {1182, 43}, {1295, 116},
		{1392, 97}, {1394, 97}, {1403, 55}, {1417, 47}, {1420, 52}, {1453, 116}, {1513, 123}, {1517, 40}, {1524, 101},
		{1591, 64}, {1592, 64}, {1593, 58}, {1594, 72}, {1603, 47}, {1649, 54}, {1650, 57}, {1653, 54}, {1654, 61},
		{1655, 40}, {1657, 66}, {1661, 115}, {1789, 73}, {1793, 116}
	};
	private static final Map<Integer, Float> LIGHTNESS = new HashMap<>();
	/** The light was a bit stronger back then, at least on things with a texture. */
	private static final float LIGHT = 1.2f;
	/** Flat details of which only the texture says where the holes are. Without that, it's better to leave them out. */
	private static final Set<Integer> LEFT_OUT = Set.of(1401, 1652);
	/** The chain of Verac's flail is flat too, but only the middle of it is the chain. The end has another texture. */
	private static final int CHAIN = 1410;
	private static final Set<Integer> CHAIN_END = Set.of(54, 55, 66);
	private static final float CHAIN_WIDTH = 0.35f;
	private static final float CHAIN_LIGHTNESS = 0.45f;
	/** Of a vine around a whip, there are only some bits left. They're lighter than the rest. */
	private static final int VINE = 1227;
	private static final int VINE_BITS = 3;
	private static final float VINE_LIGHTNESS = 1.6f;
	/** Flames look different everywhere, and they're a bit see-through. */
	private static final int FLAMES = 2113;
	private static final float[] FLAME_LIGHTNESS = {0.75f, 0.3f, 0.95f, 0.55f, 0.15f, 0.85f, 0.45f};
	private static final int FLAME_TRANSPARENCY = 50;
	/** Lava gives light itself, so the side that's away from the light isn't really dark. */
	private static final Set<Integer> LAVA = Set.of(FLAMES, 1669, 2272);
	private static final float LAVA_SHADE = 0.3f;
	/** Old School does have a texture of lava that flows, on the fire cape. With a texture, faces only have a lightness. */
	private static final short LAVA_TEXTURE = 40;
	private static final int LAVA_LIGHTNESS = 120;
	private static final int HALFWAY = 3;
	private static final int BRIGHT = 24;
	private static final int INVISIBLE = 254;

	// the game draws a player layer by layer, unless there's a graphics card to do it
	private static final int LEGS_LAYER = 2;
	private static final int BODY_LAYER = 4;
	/** For whatever can be in front of the body or behind it. */
	private static final int LOOSE_LAYER = 10;
	/** In the old models, this is for things on top of something else. */
	private static final int DETAIL_LAYER = 5;

	static
	{
		for (int[] material : MATERIALS)
		{
			LIGHTNESS.put(material[0], LIGHT * material[1] / Light.LIGHTNESS);
		}
		LIGHTNESS.put(VINE, VINE_LIGHTNESS);
	}

	private OldGear()
	{
	}

	/** @param composition the player that it's for */
	static Gear create(Look look, OldModel model, Build build, PlayerComposition composition)
	{
		int pointCount = model.getPointCount();
		float[][] oldPoints = new float[3][pointCount];
		Part[] parts = new Part[pointCount];
		float[][] points = new float[3][pointCount];
		for (int i = 0; i < pointCount; i++)
		{
			float[] point = {model.points[0][i], model.points[1][i], model.points[2][i]};
			Part part = OldBody.getPart(model.labels[i]);
			boolean shield = look.getSlot() == KitType.SHIELD;
			if (shield || look.getSlot() == KitType.WEAPON)
			{
				// some weapons are in both hands
				Part hand = shield || part == Part.LEFT_FOREARM ? Part.SHIELD : Part.WEAPON;
				point = build == Build.FEMALE && look.isForMan() ? toWoman(hand, point) : point;
				set(points, i, build.getOldJoints().fit(hand, point, build.getJoints()));
				parts[i] = shield ? Part.SHIELD : Part.WEAPON;
			}
			else
			{
				set(points, i, build.getOldJoints().fit(part, point, build.getJoints()));
				parts[i] = OldBody.isLoose(model.labels[i]) ? getLeg(point) : part;
			}
			set(oldPoints, i, point);
		}
		narrowChains(model, points);
		narrowChains(model, oldPoints);
		return new Gear(look, paint(look, model, points, parts, Gear.getSkin(composition)), parts, model.labels, oldPoints);
	}

	/** Old School doesn't know about cloth that hangs down in front, so it goes along with the leg behind it. */
	private static Part getLeg(float[] point)
	{
		return point[0] > 0 ? Part.LEFT_THIGH : Part.RIGHT_THIGH;
	}

	/**
	 * @param hand SHIELD for the left one or WEAPON for the right one
	 * @param point somewhere on a weapon in the hand of a man from 2012
	 * @return the same in the hand of a woman from back then
	 */
	static float[] toWoman(Part hand, float[] point)
	{
		return Build.MALE.getOldJoints().fit(hand, point, Build.FEMALE.getOldJoints());
	}

	private static void set(float[][] points, int i, float[] point)
	{
		for (int axis = 0; axis < point.length; axis++)
		{
			points[axis][i] = point[axis];
		}
	}

	private static void narrowChains(OldModel model, float[][] points)
	{
		boolean[] chain = new boolean[model.getPointCount()];
		for (int i = 0; i < model.getFaceCount(); i++)
		{
			for (int[] corner : model.corners)
			{
				chain[corner[i]] |= isChain(model, i);
			}
		}
		for (int axis : new int[]{0, 2})
		{
			float sum = 0;
			int count = 0;
			for (int i = 0; i < chain.length; i++)
			{
				sum += chain[i] ? points[axis][i] : 0;
				count += chain[i] ? 1 : 0;
			}
			for (int i = 0; i < chain.length; i++)
			{
				points[axis][i] = chain[i] ? sum / count + (points[axis][i] - sum / count) * CHAIN_WIDTH : points[axis][i];
			}
		}
	}

	private static boolean isChain(OldModel model, int face)
	{
		return model.materials[face] == CHAIN
			|| LEFT_OUT.contains(model.materials[face]) && CHAIN_END.contains(model.labels[model.corners[0][face]]);
	}

	private static Mesh paint(Look look, OldModel model, float[][] points, Part[] parts, int skin)
	{
		int[] shown = getShown(model);
		Mesh mesh = paint(model, points, shown, look::getColour, skin, Light.OUTSIDE);
		for (int i = 0; i < shown.length; i++)
		{
			mesh.layers[i] = (byte) getLayer(look.getSlot(), parts[mesh.corners[0][i]], model.layers[shown[i]]);
			if (look == Look.TOKHAAR_KAL && LAVA.contains(model.materials[shown[i]]))
			{
				mesh.textures[i] = LAVA_TEXTURE;
				mesh.textureFaces[i] = 0;
				mesh.transparencies[i] = 0;
				for (int[] corner : mesh.colours)
				{
					corner[i] = LAVA_LIGHTNESS;
				}
			}
		}
		return mesh;
	}

	/**
	 * @param colours turns the colours in the model into other ones
	 * @return the model that's in the picture of an item
	 */
	static Mesh createItem(OldModel model, IntUnaryOperator colours, Light light)
	{
		int[] shown = getShown(model);
		Mesh mesh = paint(model, model.points, shown, colours, SKIN, light);
		for (int i = 0; i < shown.length; i++)
		{
			mesh.layers[i] = (byte) model.layers[shown[i]];
		}
		return mesh;
	}

	private static Mesh paint(OldModel model, float[][] points, int[] shown, IntUnaryOperator newColours, int skin,
		Light light)
	{
		Mesh mesh = new Mesh(points[0].length, shown.length, 1);
		// a texture goes from side to side, and twice from top to bottom
		int top = findPoint(points, 1, 1, 0);
		float half = (points[1][top] + points[1][findPoint(points, 1, -1, 0)]) / 2;
		mesh.textureCorners[0][0] = top;
		mesh.textureCorners[1][0] = findPoint(points, -1, 1, 0);
		mesh.textureCorners[2][0] = findPoint(points, 1, HALFWAY, half);
		int[] colours = new int[shown.length];
		boolean[] flat = new boolean[shown.length];
		for (int i = 0; i < shown.length; i++)
		{
			int face = shown[i];
			for (int corner = 0; corner < mesh.corners.length; corner++)
			{
				mesh.corners[corner][i] = model.corners[corner][face];
			}
			int colour = getColour(newColours.applyAsInt(model.colours[face]), skin);
			colours[i] = Light.change(colour, getLightness(model, face));
			flat[i] = model.flat[face];
			boolean flame = model.materials[face] == FLAMES;
			mesh.transparencies[i] = (byte) (flame ? FLAME_TRANSPARENCY : model.transparencies[face]);
		}

		int[][] shaded = light.shade(points, mesh.corners, colours, flat);
		for (int i = 0; i < shown.length; i++)
		{
			boolean glows = LAVA.contains(model.materials[shown[i]]) && (colours[i] & Light.LIGHTNESS) >= BRIGHT;
			for (int corner = 0; corner < shaded.length && glows; corner++)
			{
				shaded[corner][i] = Light.mix(colours[i], shaded[corner][i], LAVA_SHADE);
			}
		}
		for (int axis = 0; axis < points.length; axis++)
		{
			System.arraycopy(points[axis], 0, mesh.points[axis], 0, points[axis].length);
			System.arraycopy(shaded[axis], 0, mesh.colours[axis], 0, shaded[axis].length);
		}
		return mesh;
	}

	/**
	 * @param left how much it matters that a point is on the left. If that's less than 0, it has to be on the right.
	 * @param up the same for the top, or how much it matters that it's close to a height
	 * @param height that height, or 0 for the top
	 */
	private static int findPoint(float[][] points, int left, int up, float height)
	{
		return IntStream.range(0, points[0].length).boxed()
			.min(Comparator.comparingDouble(i -> left * points[0][i]
				+ up * (height == 0 ? points[1][i] : Math.abs(points[1][i] - height)))).orElse(0);
	}

	private static float getLightness(OldModel model, int face)
	{
		if (model.materials[face] == FLAMES)
		{
			return FLAME_LIGHTNESS[face % FLAME_LIGHTNESS.length];
		}
		return isChain(model, face) ? CHAIN_LIGHTNESS : LIGHTNESS.getOrDefault(model.materials[face], 1f);
	}

	/** @return the faces that can be seen */
	private static int[] getShown(OldModel model)
	{
		int[] shown = new int[model.getFaceCount()];
		int count = 0;
		for (int i = 0; i < shown.length; i++)
		{
			boolean leftOut = LEFT_OUT.contains(model.materials[i]) && !isChain(model, i)
				|| model.materials[i] == VINE && i % VINE_BITS != 0;
			if (!leftOut && model.transparencies[i] < INVISIBLE)
			{
				shown[count++] = i;
			}
		}
		return Arrays.copyOf(shown, count);
	}

	private static int getColour(int colour, int skin)
	{
		switch (colour)
		{
			case SKIN:
				return skin;
			case DARK_SKIN:
				return Light.change(skin, (DARK_SKIN & Light.LIGHTNESS) / (float) (SKIN & Light.LIGHTNESS));
			default:
				return colour;
		}
	}

	private static int getLayer(KitType slot, Part part, int layer)
	{
		int above = layer == DETAIL_LAYER ? 1 : 0;
		switch (slot)
		{
			case HEAD:
				return layer;
			case LEGS:
				return LEGS_LAYER + above;
			case TORSO:
				return part == Part.BODY || part == Part.HIPS ? BODY_LAYER + above : LOOSE_LAYER;
			default:
				return LOOSE_LAYER;
		}
	}
}
