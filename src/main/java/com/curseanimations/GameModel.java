package com.curseanimations;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;

/**
 * Reads a model the way the game itself had it, from 2008 on. Everything is in separate lists of bytes, one after another,
 * and the end of the file says how long those are.
 */
class GameModel
{
	/** What comes before the actual file: how it's compressed, and how long it is before and after that. */
	private static final int HEADER = 9;
	private static final int GZIP = 2;
	private static final int FOOTER = 23;
	/** The last two bytes of a file in this format. */
	private static final byte MARK = -1;
	// what's in there
	private static final int HAS_TYPES = 1;
	private static final int HAS_VERSION = 8;
	private static final int YES = 1;
	/** Every face has its own layer. Otherwise, this is the layer of all of them. */
	private static final int SEPARATE = 255;
	/** Models without a version are this one. */
	private static final int OLDEST_VERSION = 12;
	/** Which coordinates of a point are different from the one before it. */
	private static final int[] AXES = {1, 2, 4};
	// how a face goes on from the one before it
	private static final int NEW = 1;
	private static final int FAN = 2;
	private static final int STRIP = 3;
	private static final int TURNED = 4;
	private static final int TYPE = 7;

	final int version;
	final float[][] points;
	final int[][] corners;
	final int[] colours;
	/** These are null if none of the faces or points have one. */
	final int[] labels;
	final int[] faceLabels;
	final int[] types;
	final int[] layers;
	final int[] transparencies;
	final int[] materials;
	/** The layer of all faces, if they don't have their own. */
	final int layer;

	private final byte[] data;

	/** A place in the file to read from. */
	private class Reader
	{
		private int place;

		private Reader(int place)
		{
			this.place = place;
		}

		private int next()
		{
			return data[place++] & 0xFF;
		}

		private int nextTwo()
		{
			return next() << 8 | next();
		}

		/** Small numbers take up one byte, and larger ones two. They can be below 0. */
		private int nextStep()
		{
			return data[place] >= 0 ? next() - 0x40 : nextTwo() - 0xC000;
		}
	}

	/** @param file a compressed file, as it was in the game */
	GameModel(byte[] file) throws IOException
	{
		if (file.length < HEADER || file[0] != GZIP)
		{
			throw new IOException("This isn't compressed the way models are");
		}
		try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(file, HEADER, file.length - HEADER)))
		{
			data = in.readAllBytes();
		}
		int end = data.length;
		if (end < FOOTER || data[end - 1] != MARK || data[end - 2] != MARK)
		{
			throw new IOException("This isn't a model from 2008 or later");
		}

		Reader footer = new Reader(end - FOOTER);
		int pointCount = footer.nextTwo();
		int faceCount = footer.nextTwo();
		int textureCount = footer.next();
		int flags = footer.next();
		layer = footer.next();
		boolean hasTransparencies = footer.next() == YES;
		boolean hasFaceLabels = footer.next() == YES;
		boolean hasMaterials = footer.next() == YES;
		boolean hasLabels = footer.next() == YES;
		int[] coordinateLengths = {footer.nextTwo(), footer.nextTwo(), footer.nextTwo()};
		int cornerLength = footer.nextTwo();
		int textureLength = footer.nextTwo();
		version = (flags & HAS_VERSION) == 0 ? OLDEST_VERSION : data[end - FOOTER - 1] & 0xFF;

		Reader changes = new Reader(textureCount);
		int place = textureCount + pointCount;
		boolean hasTypes = (flags & HAS_TYPES) != 0;
		types = hasTypes ? readAll(place, faceCount) : null;
		place += hasTypes ? faceCount : 0;
		Reader cornerTypes = new Reader(place);
		place += faceCount;
		layers = layer == SEPARATE ? readAll(place, faceCount) : null;
		place += layer == SEPARATE ? faceCount : 0;
		faceLabels = hasFaceLabels ? readAll(place, faceCount) : null;
		place += hasFaceLabels ? faceCount : 0;
		labels = hasLabels ? readAll(place, pointCount) : null;
		place += hasLabels ? pointCount : 0;
		transparencies = hasTransparencies ? readAll(place, faceCount) : null;
		place += hasTransparencies ? faceCount : 0;
		corners = readCorners(cornerTypes, new Reader(place), faceCount);
		place += cornerLength;
		materials = hasMaterials ? readAllTwo(place, faceCount) : null;
		if (hasMaterials)
		{
			Arrays.setAll(materials, i -> materials[i] - 1); // 0 is for none
		}
		place += (hasMaterials ? 2 * faceCount : 0) + textureLength;
		colours = readAllTwo(place, faceCount);
		points = readPoints(changes, place + 2 * faceCount, coordinateLengths, pointCount);
	}

	private int[] readAll(int place, int count)
	{
		Reader reader = new Reader(place);
		int[] all = new int[count];
		Arrays.setAll(all, i -> reader.next());
		return all;
	}

	private int[] readAllTwo(int place, int count)
	{
		Reader reader = new Reader(place);
		int[] all = new int[count];
		Arrays.setAll(all, i -> reader.nextTwo());
		return all;
	}

	private float[][] readPoints(Reader changes, int place, int[] lengths, int count)
	{
		Reader[] steps = {new Reader(place), new Reader(place + lengths[0]), new Reader(place + lengths[0] + lengths[1])};
		float[][] all = new float[steps.length][count];
		int[] now = new int[steps.length];
		for (int i = 0; i < count; i++)
		{
			int change = changes.next();
			for (int axis = 0; axis < now.length; axis++)
			{
				now[axis] += (change & AXES[axis]) != 0 ? steps[axis].nextStep() : 0;
				all[axis][i] = now[axis];
			}
		}
		return all;
	}

	private static int[][] readCorners(Reader types, Reader steps, int count)
	{
		int[][] all = new int[3][count];
		int a = 0;
		int b = 0;
		int c = 0;
		for (int i = 0; i < count; i++)
		{
			switch (types.next() & TYPE)
			{
				case NEW:
					a = c + steps.nextStep();
					b = a + steps.nextStep();
					c = b + steps.nextStep();
					break;
				case FAN:
					b = c;
					c += steps.nextStep();
					break;
				case STRIP:
					a = c;
					c += steps.nextStep();
					break;
				case TURNED:
					int first = a;
					a = b;
					b = first;
					c += steps.nextStep();
					break;
			}
			all[0][i] = a;
			all[1][i] = b;
			all[2][i] = c;
		}
		return all;
	}
}
