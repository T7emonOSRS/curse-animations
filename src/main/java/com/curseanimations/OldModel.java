package com.curseanimations;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;

/**
 * One of the models that the game had in 2012, in the size that Old School uses.
 */
class OldModel
{
	/** Models from this version on were made four times as large. */
	private static final int LARGE_VERSION = 13;
	private static final int LARGE = 4;
	private static final int FLAT = 1;
	/** This kind of face is only there for the game itself. */
	private static final int HIDDEN = 2;
	private static final int KIND = 3;
	private static final int INVISIBLE = 255;
	/** Stands for a point without a label. */
	private static final int UNLABELLED = 255;

	/** The x, y and z of every point. Up is negative. */
	final float[][] points;
	/** Animations move all points with the same label together. */
	final int[] labels;
	/** The three points of every face. */
	final int[][] corners;
	/** The colour of every face, in the game's format. */
	final int[] colours;
	/** What every face is made of, or -1. */
	final int[] materials;
	/** The layer that every face is drawn in. */
	final int[] layers;
	/** From 0 to 255, which is completely see-through. */
	final int[] transparencies;
	/** Animations change the colour of all faces with the same label together. */
	final int[] faceLabels;
	/** Whether each face has sharp edges. */
	final boolean[] flat;

	/** From the archive that already has everything in a more common format. It made the older models larger too. */
	OldModel(Gson gson, byte[] file)
	{
		this(new Glb(gson, file));
	}

	private OldModel(Glb glb)
	{
		this(glb.getPoints(), glb.getFaces(), glb.getParts()[0]);
	}

	private OldModel(float[][] points, int[][] corners, Glb.Details details)
	{
		this(points, corners, details.version >= LARGE_VERSION - 1 ? LARGE : 1, details.vertexSkins, details.colours,
			details.materials, details.priorities, details.footer.priority, details.alphas, details.faceSkins,
			details.renderTypes);
	}

	/** From the archive that has everything the way the game had it. */
	OldModel(GameModel model)
	{
		this(model.points, model.corners, model.version >= LARGE_VERSION ? LARGE : 1, model.labels, model.colours,
			model.materials, model.layers, model.layer, model.transparencies, model.faceLabels, model.types);
	}

	private OldModel(float[][] allPoints, int[][] corners, float size, @Nullable int[] pointLabels, int[] colours,
		@Nullable int[] materials, @Nullable int[] layers, int layer, @Nullable int[] transparencies,
		@Nullable int[] faceLabels, @Nullable int[] types)
	{
		this.corners = corners;

		// some points only say where a texture goes
		int[] numbers = new int[allPoints[0].length];
		Arrays.fill(numbers, -1);
		int count = 0;
		for (int[] corner : corners)
		{
			for (int i = 0; i < corner.length; i++)
			{
				if (numbers[corner[i]] == -1)
				{
					numbers[corner[i]] = count++;
				}
				corner[i] = numbers[corner[i]];
			}
		}

		points = new float[3][count];
		labels = new int[count];
		for (int i = 0; i < numbers.length; i++)
		{
			if (numbers[i] != -1)
			{
				boolean labelled = pointLabels != null && pointLabels[i] != UNLABELLED;
				labels[numbers[i]] = labelled ? pointLabels[i] : OldBody.NO_LABEL;
				for (int axis = 0; axis < points.length; axis++)
				{
					points[axis][numbers[i]] = allPoints[axis][i] / size;
				}
			}
		}

		int faceCount = corners[0].length;
		this.colours = colours;
		this.materials = orElse(materials, faceCount, -1);
		this.layers = orElse(layers, faceCount, layer);
		this.transparencies = orElse(transparencies, faceCount, 0);
		this.faceLabels = orElse(faceLabels, faceCount, -1);
		this.flat = new boolean[faceCount];
		for (int i = 0; i < faceCount; i++)
		{
			flat[i] = types != null && (types[i] & FLAT) != 0;
			if (types != null && (types[i] & KIND) == HIDDEN)
			{
				this.transparencies[i] = INVISIBLE;
			}
		}
	}

	private static int[] orElse(@Nullable int[] list, int count, int same)
	{
		if (list != null)
		{
			return list;
		}
		int[] all = new int[count];
		Arrays.fill(all, same);
		return all;
	}

	int getPointCount()
	{
		return labels.length;
	}

	int getFaceCount()
	{
		return colours.length;
	}

	/** Makes another version of a model. */
	static class Builder
	{
		private final OldModel from;
		private final List<float[]> points = new ArrayList<>();
		private final List<Integer> labels = new ArrayList<>();
		/** The three points of each face, and which face it was in the model that this is made from. */
		private final List<int[]> faces = new ArrayList<>();

		Builder(OldModel from)
		{
			this.from = from;
			for (int i = 0; i < from.getPointCount(); i++)
			{
				int label = from.labels[i] == OldBody.NO_LABEL ? UNLABELLED : from.labels[i];
				addPoint(new float[]{from.points[0][i], from.points[1][i], from.points[2][i]}, label);
			}
		}

		/** @return the number of the point */
		int addPoint(float[] point, int label)
		{
			points.add(point);
			labels.add(label);
			return points.size() - 1;
		}

		/** @param like which face of the other model it looks like */
		void addFace(int like, int a, int b, int c)
		{
			faces.add(new int[]{a, b, c, like});
		}

		OldModel build()
		{
			float[][] allPoints = new float[3][points.size()];
			int[][] corners = new int[3][faces.size()];
			for (int axis = 0; axis < allPoints.length; axis++)
			{
				for (int i = 0; i < points.size(); i++)
				{
					allPoints[axis][i] = points.get(i)[axis];
				}
				for (int i = 0; i < faces.size(); i++)
				{
					corners[axis][i] = faces.get(i)[axis];
				}
			}
			return new OldModel(allPoints, corners, 1, labels.stream().mapToInt(label -> label).toArray(),
				pick(from.colours), pick(from.materials), pick(from.layers), 0, pick(from.transparencies),
				pick(from.faceLabels), faces.stream().mapToInt(face -> from.flat[face[3]] ? FLAT : 0).toArray());
		}

		private int[] pick(int[] list)
		{
			return faces.stream().mapToInt(face -> list[face[3]]).toArray();
		}
	}
}
