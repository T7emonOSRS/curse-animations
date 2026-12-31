package com.curseanimations;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/**
 * One of the animations that the game had in 2012. At any moment it's a list of steps. A step does something with all
 * points or faces that have certain labels.
 */
class OldAnimation
{
	// what a step can do, in the game's own numbers
	/** Finds the joint that the next steps turn or stretch things around: the middle of everything with these labels. */
	static final int JOINT = 0;
	static final int MOVE = 1;
	static final int TURN = 2;
	static final int STRETCH = 3;
	static final int FADE = 5;

	private static final int FILE_BITS = 16;
	private static final int FILE_MASK = (1 << FILE_BITS) - 1;
	private static final int AXES = 3;
	/** How many of the game's units there are in one of Old School's, for distances. */
	private static final float DISTANCE = 4;
	private static final float FULL_TURN = 4096;
	private static final float FULL_SIZE = 128;
	private static final int[] NO_LABELS = {};
	private static final float[] NOTHING = new float[AXES];
	private static final float[] SAME_SIZE = {1, 1, 1};

	/** What can be done, and to what. */
	private final Glb.Details[] groups;
	/** For every frame: how much of that is done, for x, y and z, or null for nothing. */
	private final float[][][] frames;
	/** When every frame starts, in client ticks. */
	private final float[] starts;
	/** How long it takes, in client ticks. */
	@Getter
	private final float length;

	/**
	 * @param file the text that says which frames it has, and how long each of them takes
	 * @param archives the files with those frames, by number
	 */
	OldAnimation(Gson gson, byte[] file, Map<Integer, Glb> archives)
	{
		Timing timing = gson.fromJson(new String(file, StandardCharsets.UTF_8), Timing.class);
		int count = timing.frames.length;
		Glb archive = archives.get(timing.frames[0] >> FILE_BITS); // they're all in the same one
		groups = archive.getParts();
		frames = new float[count][][];
		starts = new float[count];
		float time = 0;
		for (int i = 0; i < count; i++)
		{
			for (Glb.Frame frame : archive.getFrames())
			{
				if (frame.file == (timing.frames[i] & FILE_MASK))
				{
					frames[i] = read(frame);
				}
			}
			starts[i] = time;
			time += timing.durations[i];
		}
		length = time;
	}

	private float[][] read(Glb.Frame frame)
	{
		float[][] amounts = new float[groups.length][];
		int value = 0;
		for (int i = 0; i < frame.transforms.length; i++)
		{
			int type = groups[frame.transforms[i]].type;
			float[] amount = getDefault(type).clone();
			for (int axis = 0; axis < AXES; axis++)
			{
				if ((frame.flags[i] >> axis & 1) != 0)
				{
					amount[axis] = frame.values[value++] * getUnit(type);
				}
			}
			amounts[frame.transforms[i]] = amount;
		}
		return amounts;
	}

	private static float[] getDefault(int type)
	{
		return type == STRETCH ? SAME_SIZE : NOTHING;
	}

	private static float getUnit(int type)
	{
		switch (type)
		{
			case JOINT:
			case MOVE:
				return 1 / DISTANCE;
			case TURN:
				return (float) (2 * Math.PI) / FULL_TURN;
			case STRETCH:
				return 1 / FULL_SIZE;
			default:
				return 1;
		}
	}

	/**
	 * @param repeats whether the first frame comes after the last one
	 * @return the steps at this time, which can be in between two frames
	 */
	List<Step> at(float time, boolean repeats)
	{
		int frame = 0;
		while (frame < starts.length - 1 && starts[frame + 1] <= time)
		{
			frame++;
		}
		boolean isLast = frame == starts.length - 1;
		float[][] from = frames[frame];
		float[][] to = !isLast ? frames[frame + 1] : repeats ? frames[0] : from;
		float end = isLast ? length : starts[frame + 1];
		float progress = Math.max(0, Math.min(1, (time - starts[frame]) / (end - starts[frame])));

		List<Step> steps = new ArrayList<>();
		int last = -1;
		for (int i = 0; i < groups.length; i++)
		{
			if (from[i] == null && to[i] == null)
			{
				continue;
			}

			// a joint that's simply in the middle isn't in the frame, but it does come before what turns around it
			for (int j = i - 1; j > last && groups[i].type != JOINT; j--)
			{
				if (groups[j].type == JOINT)
				{
					steps.add(new Step(groups[j], NOTHING));
					break;
				}
			}
			steps.add(new Step(groups[i], getBetween(groups[i].type, from[i], to[i], progress)));
			last = i;
		}
		return steps;
	}

	private static float[] getBetween(int type, float[] from, float[] to, float progress)
	{
		float[] start = from == null ? getDefault(type) : from;
		float[] end = to == null ? getDefault(type) : to;
		float[] between = new float[AXES];
		for (int axis = 0; axis < AXES; axis++)
		{
			float change = end[axis] - start[axis];
			// turns go the shortest way
			change = type == TURN ? (float) Math.IEEEremainder(change, 2 * Math.PI) : change;
			between[axis] = start[axis] + change * progress;
		}
		return between;
	}

	static class Step
	{
		final int type;
		final int[] labels;
		/** For x, y and z. Distances are in Old School's units and angles in radians. A size of 1 stays the same. */
		final float[] amount;

		private Step(Glb.Details group, float[] amount)
		{
			this.type = group.type;
			this.labels = group.labels == null ? NO_LABELS : group.labels;
			this.amount = amount;
		}
	}

	/** This has the names from the file. */
	private static class Timing
	{
		private int[] frames;
		private int[] durations;
	}
}
