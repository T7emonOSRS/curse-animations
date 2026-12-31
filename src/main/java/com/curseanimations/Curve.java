package com.curseanimations;

import lombok.RequiredArgsConstructor;

/**
 * A table of values at certain moments, with a smooth line through them.
 */
@RequiredArgsConstructor
final class Curve
{
	/** Each row starts with the moment, and the rest are the values at that moment. */
	private final float[][] rows;

	/** @return the last moment in the table */
	float getEnd()
	{
		return rows[rows.length - 1][0];
	}

	/** @return the values of all columns at this moment */
	float[] at(float moment)
	{
		int row = 0;
		while (row < rows.length - 2 && rows[row + 1][0] <= moment)
		{
			row++;
		}

		float[] values = new float[rows[0].length - 1];
		for (int i = 0; i < values.length; i++)
		{
			values[i] = between(row, i + 1, moment);
		}
		return values;
	}

	/** Goes through the rows, but never past them. */
	private float between(int row, int column, float moment)
	{
		float[] from = rows[row];
		float[] to = rows[row + 1];
		float length = to[0] - from[0];
		float t = Math.max(0, Math.min(1, (moment - from[0]) / length));
		float a = slope(row, column) * length;
		float b = slope(row + 1, column) * length;
		float t2 = t * t;
		float t3 = t2 * t;
		return (2 * t3 - 3 * t2 + 1) * from[column] + (t3 - 2 * t2 + t) * a
			+ (3 * t2 - 2 * t3) * to[column] + (t3 - t2) * b;
	}

	private float slope(int row, int column)
	{
		if (row == 0 || row == rows.length - 1)
		{
			return 0;
		}

		float before = (rows[row][column] - rows[row - 1][column]) / (rows[row][0] - rows[row - 1][0]);
		float after = (rows[row + 1][column] - rows[row][column]) / (rows[row + 1][0] - rows[row][0]);
		return before * after <= 0 ? 0 : 2 * before * after / (before + after);
	}
}
