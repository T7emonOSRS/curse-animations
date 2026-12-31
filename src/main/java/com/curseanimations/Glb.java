package com.curseanimations;

import com.google.gson.Gson;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A file with one of the game's old models, or with the frames of old animations. It begins with a text that describes
 * everything in it. For models, the points and faces come after that, as plain numbers.
 */
class Glb
{
	// what comes before the text: a few numbers, like how long the whole file is and how long the text is
	private static final int FILE_LENGTH = 8;
	private static final int TEXT_LENGTH = 12;
	private static final int TEXT = 20;
	/** What comes between the text and the numbers. */
	private static final int NUMBERS_HEADER = 8;
	/** How numbers are written, in this kind of file. */
	private static final int TWO_BYTES = 5123;

	private final Contents contents;
	private final ByteBuffer numbers;

	/**
	 * @param file the whole file
	 * @throws RuntimeException if it's damaged
	 */
	Glb(Gson gson, byte[] file)
	{
		ByteBuffer header = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
		if (header.getInt(FILE_LENGTH) != file.length)
		{
			throw new IllegalArgumentException("Some of the file is missing");
		}
		int length = header.getInt(TEXT_LENGTH);
		contents = gson.fromJson(
			new InputStreamReader(new ByteArrayInputStream(file, TEXT, length), StandardCharsets.UTF_8), Contents.class);
		int start = Math.min(file.length, TEXT + length + NUMBERS_HEADER);
		numbers = ByteBuffer.wrap(file, start, file.length - start).slice().order(ByteOrder.LITTLE_ENDIAN);
	}

	/** @return what the game's own file said about each part of this one. A model has only one. */
	Details[] getParts()
	{
		Details[] parts = new Details[contents.nodes.length];
		for (int i = 0; i < parts.length; i++)
		{
			parts[i] = contents.nodes[i].extras.rs;
		}
		return parts;
	}

	Frame[] getFrames()
	{
		return contents.scenes[0].extras.rs.frames;
	}

	/** @return the x, y and z of every point of the model */
	float[][] getPoints()
	{
		Numbers points = contents.accessors[contents.meshes[0].primitives[0].attributes.get("POSITION")];
		float[][] result = new float[3][points.count];
		int at = getStart(points);
		for (int i = 0; i < points.count; i++)
		{
			for (int axis = 0; axis < result.length; axis++, at += Float.BYTES)
			{
				result[axis][i] = numbers.getFloat(at);
			}
		}
		return result;
	}

	/** @return the three points of every face of the model */
	int[][] getFaces()
	{
		Numbers faces = contents.accessors[contents.meshes[0].primitives[0].indices];
		int size = faces.componentType == TWO_BYTES ? Short.BYTES : Integer.BYTES;
		int[][] result = new int[3][faces.count / 3];
		int at = getStart(faces);
		for (int i = 0; i < faces.count; i++, at += size)
		{
			result[i % 3][i / 3] = size == Short.BYTES ? numbers.getShort(at) & 0xFFFF : numbers.getInt(at);
		}
		return result;
	}

	private int getStart(Numbers which)
	{
		return contents.bufferViews[which.bufferView].byteOffset + which.byteOffset;
	}

	// these all have the names that they have in the file

	private static class Contents
	{
		private Numbers[] accessors;
		private Block[] bufferViews;
		private Shape[] meshes;
		private Part[] nodes;
		private Part[] scenes;
	}

	private static class Numbers
	{
		private int bufferView;
		private int byteOffset;
		private int componentType;
		private int count;
	}

	private static class Block
	{
		private int byteOffset;
	}

	private static class Shape
	{
		private Primitive[] primitives;
	}

	private static class Primitive
	{
		private Map<String, Integer> attributes;
		private int indices;
	}

	private static class Part
	{
		private Extras extras;
	}

	private static class Extras
	{
		private Details rs;
	}

	/** Everything that the game knows about a model, a group of labels in its animations, or a file of frames. */
	static class Details
	{
		/** For a model. The lists have a number for every point or face. If they aren't there, it doesn't need them. */
		int version;
		int[] vertexSkins;
		int[] faceSkins;
		int[] colours;
		int[] materials;
		int[] priorities;
		int[] alphas;
		int[] renderTypes;
		Footer footer;
		/** For a group: what it does, and to what. */
		int type;
		int[] labels;
		/** For frames. */
		private Frame[] frames;
	}

	static class Footer
	{
		/** The priority of every face, if they're all the same. */
		int priority;
	}

	/** One frame of an animation. */
	static class Frame
	{
		int file;
		/** The groups that do something in this frame. */
		int[] transforms;
		/** For each of those: which of x, y and z are in the list of values. */
		int[] flags;
		int[] values;
	}
}
