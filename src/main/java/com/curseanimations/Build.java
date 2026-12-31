package com.curseanimations;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Player;

/**
 * The body of a man or a woman.
 */
@RequiredArgsConstructor
enum Build
{
	MALE(
		new Joints(new float[]{0, -196, -6}, new float[]{0, -167, -3}, new float[]{0, -110, 0}, new float[]{24, -153, 0},
			new float[]{27, -131, 1}, new float[]{31, -96, 1}, new float[]{10, -94, 0}, new float[]{9, -53, -1},
			new float[]{10, -9, 2}),
		new Joints(new float[]{0, -201, -6}, new float[]{0, -172.5f, 0}, new float[]{0, -110, 0}, new float[]{24, -157, 1},
			new float[]{28, -128, 1}, new float[]{32, -89, -2}, new float[]{10, -97, -2}, new float[]{9, -57, -2},
			new float[]{10, -15, 0})),
	FEMALE(
		new Joints(new float[]{0, -190, -3}, new float[]{0, -166, 1}, new float[]{0, -117, -1}, new float[]{21, -148, 1},
			new float[]{22, -127, 2}, new float[]{26, -92, 1}, new float[]{9, -99, 1}, new float[]{8, -52, -1},
			new float[]{8, -9, 2}),
		new Joints(new float[]{0, -198, -1}, new float[]{0, -174.5f, 3.5f}, new float[]{0, -112, 2},
			new float[]{21, -153, 5}, new float[]{24, -136, 4}, new float[]{28, -101, 5}, new float[]{10, -98, -1},
			new float[]{9, -56, 1}, new float[]{9, -15, 3}));

	/** Where the joints are in the game's resting model. */
	@Getter
	private final Joints joints;
	/** The same for the body that the game had in 2012, which had slightly different proportions. */
	@Getter
	private final Joints oldJoints;

	static Build of(Player player)
	{
		return player.getPlayerComposition().getGender() == 0 ? MALE : FEMALE;
	}
}
