package com.curseanimations;

import com.curseanimations.Pose.Setting;

/**
 * How the body moves during a curse, traced from recordings on the RuneScape Wiki.
 */
final class Movement
{
	/** Brace yourself, hunch over while the charge builds up between your fists, then throw it upwards. */
	static final Movement TURMOIL = new Movement(
		new Setting[]{
			Setting.CROUCH, Setting.THRUST, Setting.LEAN, Setting.NOD, Setting.SWING, Setting.OUT, Setting.INWARD,
			Setting.ELBOW, Setting.STEP_BACK, Setting.STEP_UP, Setting.LEFT_HEEL, Setting.RIGHT_HEEL, Setting.CHARGE,
			Setting.TREMBLE
		},
		new float[][]{
			// tick  crouch  thrust   lean    nod   swing   out  inward   elbow   back   up heels       charge tremble
			{     0,      2,      0,     1,     0,      2,    2,      6,     12,    26,   0,    5,   0,      0,      0},
			{     4,      5,     -1,     0,     0,      4,    8,     14,     28,    32,   7,   18,   0,      0,      0},
			{     8,      7,     -1,     2,     2,      6,   12,     18,     42,    38,   0,   26,   0,      0,      0},
			{    11,      7,     -1,     6,    10,      6,   14,     20,     54,    38,   0,   27,   0,   0.1f,   0.1f},
			{    15,      9,     -2,    11,    18,      4,   15,     24,     73,    38,   0,   29,   0,  0.25f,   0.2f},
			{    20,     11,     -2,    16,    26,      2,   17,     27,     92,    38,   0,   31,   0,   0.4f,   0.4f},
			{    32,     14,     -3,    21,    32,      0,   18,     28,    112,    38,   0,   34,   0,  0.65f,   0.7f},
			{    43,     17,     -4,    27,    36,     -2,   18,     28,    130,    38,   0,   37,   0,      1,      1},
			{    47,     17,     -4,    27,    36,     -4,   18,     28,    132,    38,   0,   37,   0,      1,      1},
			{    50,      9,      2,     4,    16,     40,   20,     36,    116,    38,   0,   40,   4,   1.1f,      0},
			{    53,      2,      9,   -17,   -14,    118,   20,     52,     74,    38,   0,   46,  12,   1.3f,      0},
			{    57,      1,     11,   -21,   -26,    148,   14,     64,     38,    38,   0,   48,  14,   1.5f,   0.8f},
			{    64,      3,     11,   -21,   -26,    148,   14,     64,     38,    38,   0,   46,   8,      1,   0.7f},
			{    78,      4,      9,   -19,   -22,    142,   15,     60,     42,    38,   0,   42,   2,   0.5f,   0.3f},
			{    82,      3,      8,   -15,   -16,    130,   19,     50,     54,    38,   0,   38,   0,      0,      0},
			{    87,      3,      6,   -11,    -9,    104,   24,     30,     82,    38,   0,   34,   0,      0,      0},
			{    92,      3,      2,    -4,    -2,     56,   28,     12,    112,    38,   0,   29,   0,      0,      0},
			{    97,      4,      1,    -1,     0,     14,   25,      8,    104,    38,   0,   25,   0,      0,      0},
			{   102,      4,      0,     0,     0,      4,   15,      8,     56,    33,   4,   17,   0,      0,      0},
			{   106,      3,      0,     1,     0,      3,    7,      7,     24,    27,   3,    8,   0,      0,      0},
			{   110,      2,      0,     1,     0,      2,    2,      6,     12,    26,   0,    5,   0,      0,      0},
		});

	/** Bow your head, double over with your fists clenched, then rise up and throw them over your head. */
	static final Movement BERSERKER = new Movement(
		new Setting[]{
			Setting.CROUCH, Setting.THRUST, Setting.LEAN, Setting.TWIST, Setting.NOD, Setting.TURN, Setting.SWING,
			Setting.OUT, Setting.INWARD, Setting.ELBOW, Setting.STEP_BACK, Setting.STEP_UP, Setting.LEFT_HEEL
		},
		new float[][]{
			// tick  crouch  thrust  lean  twist   nod  turn  swing   out  inward  elbow  back    up  heel
			{    0,       2,       0,     1,      0,     0,     0,      2,     2,       6,     12,    26,     0,     5},
			{    5,       3,      -3,     3,     -6,     4,   -12,      3,     9,      20,     12,    33,     7,    18},
			{    8,       5,      -5,     5,    -13,    16,   -22,     -2,    18,      27,     19,    37,     3,    24},
			{   13,       6,      -7,     8,    -19,    25,   -21,     -6,    26,      28,     31,    38,     0,    27},
			{   20,       8,      -8,    11,    -14,    33,   -21,     -9,    21,      20,     38,    38,     0,    29},
			{   24,      10,      -9,    15,     -9,    38,   -13,    -14,    17,      17,     58,    38,     0,    31},
			{   26,      11,     -10,    18,     -5,    40,    -6,    -21,    14,      18,     72,    38,     0,    32},
			{   29,      13,     -11,    24,      1,    42,     0,    -28,    13,      21,    101,    38,     0,    33},
			{   36,       9,      -8,    16,      4,    22,    -9,    -13,    15,      17,    114,    38,     0,    32},
			{   39,       6,      -6,    11,     10,     4,    -9,     -1,    19,       9,    123,    38,     0,    31},
			{   42,       5,      -5,     8,     12,    -5,    -9,     15,    24,       8,    118,    38,     0,    30},
			{   45,       2,      -3,    -1,      3,   -14,    -7,     75,    18,      23,     81,    38,     0,    31},
			{   49,       1,      -2,    -3,     -1,   -20,    -2,     89,    16,      20,     76,    38,     0,    33},
			{   53,       1,      -1,    -6,     -1,   -24,     0,    123,    18,      29,     56,    38,     0,    35},
			{   57,       1,      -1,    -6,     -2,   -24,     0,    151,    12,      39,     40,    38,     0,    36},
			{   59,       1,      -1,    -6,     -2,   -24,     0,    162,    14,      55,     33,    38,     0,    36},
			{   66,       1,      -1,    -6,     -2,   -24,     0,    176,    12,      70,     25,    38,     0,    36},
			{   72,       1,      -1,    -7,     -3,   -21,     0,    146,    18,      44,     42,    38,     0,    34},
			{   76,       1,      -1,    -7,     -3,   -15,     0,    108,    24,      30,     76,    38,     0,    32},
			{   79,       1,      -1,    -6,     -2,    -8,     0,     55,    22,      14,    106,    38,     0,    30},
			{   82,       1,      -2,    -6,     -2,    -4,     0,      8,    14,       4,    106,    38,     0,    27},
			{   87,       2,      -2,    -4,     -1,    -2,     0,     -2,     7,       1,     74,    35,     4,    18},
			{   93,       2,       0,     1,      0,     0,     0,      2,     2,       6,     12,    26,     0,     5},
		});

	private final Setting[] columns;
	/** The value of each column at certain ticks. The rest is filled in smoothly. */
	private final float[][] keys;

	/**
	 * @param columns what's in the table, after the tick. Settings that aren't in there stay at 0.
	 */
	private Movement(Setting[] columns, float[][] keys)
	{
		this.columns = columns;
		this.keys = keys;
	}

	/**
	 * @return how long it takes, in client ticks of 20 ms
	 */
	int getLength()
	{
		return (int) keys[keys.length - 1][0];
	}

	/**
	 * @return the value of every {@link Setting} at this tick
	 */
	float[] at(float tick)
	{
		int key = 0;
		while (key < keys.length - 2 && keys[key + 1][0] <= tick)
		{
			key++;
		}

		float[] settings = new float[Setting.COUNT];
		for (int i = 0; i < columns.length; i++)
		{
			settings[columns[i].ordinal()] = between(key, i + 1, tick);
		}

		float tremble = Pose.get(settings, Setting.TREMBLE);
		tremble(settings, Setting.ELBOW, tremble * 3.5f, tick * 2.2f);
		tremble(settings, Setting.OUT, tremble * 2, tick * 2.9f + 1);
		tremble(settings, Setting.LEAN, tremble * 0.8f, tick * 1.9f + 2);
		tremble(settings, Setting.NOD, tremble * 2, tick * 2.5f + 3);
		return settings;
	}

	private static void tremble(float[] settings, Setting setting, float strength, float phase)
	{
		settings[setting.ordinal()] += strength * (float) Math.sin(phase);
	}

	/** A smooth curve through the keys that never goes past them. */
	private float between(int key, int column, float tick)
	{
		float[] from = keys[key];
		float[] to = keys[key + 1];
		float length = to[0] - from[0];
		float t = Math.max(0, Math.min(1, (tick - from[0]) / length));
		float a = slope(key, column) * length;
		float b = slope(key + 1, column) * length;
		float t2 = t * t;
		float t3 = t2 * t;
		return (2 * t3 - 3 * t2 + 1) * from[column] + (t3 - 2 * t2 + t) * a
			+ (3 * t2 - 2 * t3) * to[column] + (t3 - t2) * b;
	}

	private float slope(int key, int column)
	{
		if (key == 0 || key == keys.length - 1)
		{
			return 0;
		}

		float before = (keys[key][column] - keys[key - 1][column]) / (keys[key][0] - keys[key - 1][0]);
		float after = (keys[key + 1][column] - keys[key][column]) / (keys[key + 1][0] - keys[key][0]);
		return before * after <= 0 ? 0 : 2 * before * after / (before + after);
	}
}
