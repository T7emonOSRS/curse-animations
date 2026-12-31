package com.curseanimations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Some flat parts of old models only get their shape from a picture on them, which is see-through around it. Old School
 * can't show those pictures. So this cuts the shape out of the model.
 */
final class CutOut
{
	/** The symbol of Bandos on the handle of his godsword. */
	private static final int MATERIAL = 1032;
	private static final String PICTURE = "graphics/5728/0.png";
	/** How many rows and columns the picture is divided into. */
	private static final int CELLS = 24;
	/** How light a part of the picture has to be to count, from 0 to 1. */
	private static final float SOLID = 0.3f;
	private static final int UNLABELLED = 255;

	private CutOut()
	{
	}

	static List<String> getPictures()
	{
		return List.of(PICTURE);
	}

	/**
	 * @param picture gives a picture by where it is in the archive
	 * @return the same model if there's nothing to cut
	 */
	static OldModel cut(OldModel model, Function<String, OldPicture> picture)
	{
		if (Arrays.stream(model.materials).noneMatch(material -> material == MATERIAL))
		{
			return model;
		}

		OldModel.Builder result = new OldModel.Builder(model);
		List<int[]> strips = getStrips(picture.apply(PICTURE));
		for (int i = 0; i < model.getFaceCount(); i++)
		{
			if (model.materials[i] != MATERIAL)
			{
				result.addFace(i, model.corners[0][i], model.corners[1][i], model.corners[2][i]);
				continue;
			}

			// two faces make a square: the first one has its first three corners, and the next one also has the last
			int[] square = {model.corners[0][i], model.corners[1][i], model.corners[2][i], model.corners[2][i + 1]};
			for (int[] strip : strips)
			{
				int[] corners = {
					addPoint(result, model, square, strip[1], strip[0]), addPoint(result, model, square, strip[2], strip[0]),
					addPoint(result, model, square, strip[2], strip[0] + 1), addPoint(result, model, square, strip[1], strip[0] + 1)
				};
				result.addFace(i, corners[0], corners[1], corners[2]);
				result.addFace(i, corners[0], corners[2], corners[3]);
			}
			i++;
		}
		return result.build();
	}

	/** @return for every solid strip its row, and the columns where it starts and ends */
	private static List<int[]> getStrips(OldPicture picture)
	{
		List<int[]> strips = new ArrayList<>();
		for (int row = 0; row < CELLS; row++)
		{
			int start = -1;
			for (int column = 0; column <= CELLS; column++)
			{
				boolean solid = column < CELLS && picture.getLight(column, row, CELLS) >= SOLID;
				if (solid && start == -1)
				{
					start = column;
				}
				else if (!solid && start != -1)
				{
					strips.add(new int[]{row, start, column});
					start = -1;
				}
			}
		}
		return strips;
	}

	private static int addPoint(OldModel.Builder result, OldModel model, int[] square, int column, int row)
	{
		float across = (float) column / CELLS;
		float down = (float) row / CELLS;
		float[] point = new float[3];
		for (int axis = 0; axis < point.length; axis++)
		{
			float[] all = model.points[axis];
			float top = all[square[0]] + (all[square[1]] - all[square[0]]) * across;
			float bottom = all[square[3]] + (all[square[2]] - all[square[3]]) * across;
			point[axis] = top + (bottom - top) * down;
		}
		return result.addPoint(point, model.labels[square[0]] == OldBody.NO_LABEL ? UNLABELLED : model.labels[square[0]]);
	}
}
