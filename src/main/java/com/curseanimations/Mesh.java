package com.curseanimations;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.runelite.api.Model;

/**
 * The points and faces of a model. This is a copy, because the game uses the arrays of its own models for the next one.
 */
class Mesh
{
	private static final int CORNERS = 3;
	private static final short NO_TEXTURE = -1;

	/** The x, y and z of every point. Up is negative. */
	final float[][] points;
	/** Which points every face goes between. */
	final int[][] corners;
	/** The colour of every face at each of its corners. */
	final int[][] colours;
	/** The game draws the faces of a player layer by layer. */
	final byte[] layers;
	/** How far each face moves towards the camera, so that it wins from something else in the same place. */
	final byte[] forwards;
	/** From 0 to 255, which is completely see-through. */
	final byte[] transparencies;
	final short[] textures;
	/** Which three points each face's texture is stretched between, or -1 for its own corners. */
	final byte[] textureFaces;
	final int[][] textureCorners;

	/** An empty one. */
	Mesh(int pointCount, int faceCount, int textureCount)
	{
		points = new float[CORNERS][pointCount];
		corners = new int[CORNERS][faceCount];
		colours = new int[CORNERS][faceCount];
		layers = new byte[faceCount];
		forwards = new byte[faceCount];
		transparencies = new byte[faceCount];
		textures = new short[faceCount];
		textureFaces = new byte[faceCount];
		textureCorners = new int[CORNERS][textureCount];
		Arrays.fill(textures, NO_TEXTURE);
		Arrays.fill(textureFaces, (byte) -1);
	}

	Mesh(Model model)
	{
		this(model.getVerticesCount(), model.getFaceCount(), getTextureCount(model));
		copy(getPoints(model), points, 0);
		copy(new int[][]{model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3()}, corners, 0);
		copy(new int[][]{model.getFaceColors1(), model.getFaceColors2(), model.getFaceColors3()}, colours, 0);
		// a model only has these if it needs them
		copy(model.getFaceRenderPriorities(), layers);
		copy(model.getFaceBias(), forwards);
		copy(model.getFaceTransparencies(), transparencies);
		copy(model.getFaceTextures(), textures);
		copy(model.getTextureFaces(), textureFaces);
		if (textureCorners[0].length > 0)
		{
			copy(new int[][]{model.getTexIndices1(), model.getTexIndices2(), model.getTexIndices3()}, textureCorners, 0);
		}
	}

	private static int getTextureCount(Model model)
	{
		return model.getTextureFaces() == null || model.getTexIndices1() == null ? 0 : model.getTexIndices1().length;
	}

	private static float[][] getPoints(Model model)
	{
		return new float[][]{model.getVerticesX(), model.getVerticesY(), model.getVerticesZ()};
	}

	/** @return a copy of where the points of a model are now, by axis */
	static float[][] copyPoints(Model model)
	{
		float[][] points = new float[CORNERS][model.getVerticesCount()];
		copy(getPoints(model), points, 0);
		return points;
	}

	/** @return both together. The points and faces of the other one come last. */
	Mesh join(Mesh other)
	{
		int pointCount = getPointCount();
		int[] own = IntStream.range(0, pointCount).toArray();
		int[] others = IntStream.range(pointCount, pointCount + other.getPointCount()).toArray();
		return join(List.of(this, other), List.of(own, others), pointCount + others.length);
	}

	/**
	 * @param places for every mesh, which number each of its points gets. Some of them can share a point.
	 * @param pointCount how many points that makes
	 * @return all of them together. The faces are in the same order.
	 */
	static Mesh join(List<Mesh> meshes, List<int[]> places, int pointCount)
	{
		Mesh all = new Mesh(pointCount, meshes.stream().mapToInt(Mesh::getFaceCount).sum(),
			meshes.stream().mapToInt(mesh -> mesh.textureCorners[0].length).sum());
		int face = 0;
		int texture = 0;
		for (int i = 0; i < meshes.size(); i++)
		{
			all.add(meshes.get(i), places.get(i), face, texture);
			face += meshes.get(i).getFaceCount();
			texture += meshes.get(i).textureCorners[0].length;
		}
		return all;
	}

	/**
	 * @param wanted some of the faces
	 * @param pointsOfThose the points that those go between
	 * @return only those
	 */
	Mesh pick(int[] wanted, int[] pointsOfThose)
	{
		int[] places = new int[getPointCount()];
		Mesh picked = new Mesh(pointsOfThose.length, wanted.length, textureCorners[0].length);
		for (int i = 0; i < pointsOfThose.length; i++)
		{
			places[pointsOfThose[i]] = i;
			for (int axis = 0; axis < CORNERS; axis++)
			{
				picked.points[axis][i] = points[axis][pointsOfThose[i]];
			}
		}
		for (int i = 0; i < wanted.length; i++)
		{
			int face = wanted[i];
			picked.layers[i] = layers[face];
			picked.forwards[i] = forwards[face];
			picked.transparencies[i] = transparencies[face];
			picked.textures[i] = textures[face];
			picked.textureFaces[i] = textureFaces[face];
			for (int corner = 0; corner < CORNERS; corner++)
			{
				picked.corners[corner][i] = places[corners[corner][face]];
				picked.colours[corner][i] = colours[corner][face];
			}
		}
		for (int corner = 0; corner < CORNERS; corner++)
		{
			for (int i = 0; i < textureCorners[corner].length; i++)
			{
				picked.textureCorners[corner][i] = places[textureCorners[corner][i]];
			}
		}
		return picked;
	}

	/** @return the points that a face goes between, and those that its texture is stretched between */
	int[] getPoints(int face)
	{
		int texture = textureFaces[face] == -1 ? textureCorners[0].length : textureFaces[face] & 0xFF;
		int[] all = new int[texture < textureCorners[0].length ? 2 * CORNERS : CORNERS];
		for (int corner = 0; corner < CORNERS; corner++)
		{
			all[corner] = corners[corner][face];
			if (all.length > CORNERS)
			{
				all[CORNERS + corner] = textureCorners[corner][texture];
			}
		}
		return all;
	}

	private void add(Mesh other, int[] places, int firstFace, int firstTexture)
	{
		int faceCount = other.getFaceCount();
		for (int axis = 0; axis < CORNERS; axis++)
		{
			for (int i = 0; i < places.length; i++)
			{
				points[axis][places[i]] = other.points[axis][i];
			}
		}
		copy(other.colours, colours, firstFace);
		System.arraycopy(other.layers, 0, layers, firstFace, faceCount);
		System.arraycopy(other.forwards, 0, forwards, firstFace, faceCount);
		System.arraycopy(other.transparencies, 0, transparencies, firstFace, faceCount);
		System.arraycopy(other.textures, 0, textures, firstFace, faceCount);
		for (int i = 0; i < faceCount; i++)
		{
			textureFaces[firstFace + i] = (byte) (other.textureFaces[i] == -1 ? -1 : other.textureFaces[i] + firstTexture);
		}
		for (int corner = 0; corner < CORNERS; corner++)
		{
			for (int i = 0; i < faceCount; i++)
			{
				corners[corner][firstFace + i] = places[other.corners[corner][i]];
			}
			for (int i = 0; i < other.textureCorners[corner].length; i++)
			{
				textureCorners[corner][firstTexture + i] = places[other.textureCorners[corner][i]];
			}
		}
	}

	int getPointCount()
	{
		return points[0].length;
	}

	/** @return whether the faces of a model go between the same points as these. Where those are doesn't matter. */
	boolean hasSameFaces(Model model)
	{
		int count = getFaceCount();
		return model.getVerticesCount() == getPointCount()
			&& model.getFaceCount() == count
			&& Arrays.equals(corners[0], 0, count, model.getFaceIndices1(), 0, count)
			&& Arrays.equals(corners[1], 0, count, model.getFaceIndices2(), 0, count);
	}

	/**
	 * @param which some of the faces
	 * @return whether those are the same in a model with the same faces. A lot of tools only have another colour.
	 */
	boolean hasSameColours(Model model, int[] which)
	{
		for (int face : which)
		{
			if (colours[0][face] != model.getFaceColors1()[face]
				|| model.getFaceTextures() != null && textures[face] != model.getFaceTextures()[face])
			{
				return false;
			}
		}
		return true;
	}

	int getFaceCount()
	{
		return layers.length;
	}

	private static void copy(float[][] from, float[][] to, int start)
	{
		for (int axis = 0; axis < CORNERS; axis++)
		{
			int count = Math.min(from[axis].length, to[axis].length - start);
			System.arraycopy(from[axis], 0, to[axis], start, count);
		}
	}

	private static void copy(int[][] from, int[][] to, int start)
	{
		for (int corner = 0; corner < CORNERS; corner++)
		{
			int count = Math.min(from[corner].length, to[corner].length - start);
			System.arraycopy(from[corner], 0, to[corner], start, count);
		}
	}

	private static void copy(byte[] from, byte[] to)
	{
		if (from != null)
		{
			System.arraycopy(from, 0, to, 0, to.length);
		}
	}

	private static void copy(short[] from, short[] to)
	{
		if (from != null)
		{
			System.arraycopy(from, 0, to, 0, to.length);
		}
	}
}
