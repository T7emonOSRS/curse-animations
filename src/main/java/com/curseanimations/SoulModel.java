package com.curseanimations;

import java.util.function.IntPredicate;
import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/**
 * The model that Old School uses for the Soul Split of Nex. There's more in it than the game shows: besides the soul, it
 * still has the original wisps that rise up around whoever is drained, and something of another curse.
 */
final class SoulModel
{
	/** The points of the wisps come one wisp after the other. */
	static final int FIRST_WISP = 192;
	static final int WISPS = 8;
	static final int WISP_POINTS = 37;

	/** Model used by SpotanimID.NEX_SOULSPLIT_PROJANIM. Models have no gameval constants. */
	private static final int MODEL = 43216;
	/** The two ranges of points that belong to the other curse. */
	private static final int FIRST_OTHER = 52;
	private static final int AFTER_FIRST_OTHER = 117;
	private static final int SECOND_OTHER = 488;
	private static final int AFTER_SECOND_OTHER = 521;
	private static final byte INVISIBLE = (byte) 255;
	/** The rest is this much less see-through than it is for Nex, to be easier to see. */
	private static final float CLEARER = 0.6f;

	private SoulModel()
	{
	}

	/** @return null if the game is still loading the model */
	@Nullable
	static Model createSoul(Client client)
	{
		return create(client, point -> !isWisp(point)
			&& (point < FIRST_OTHER || point >= AFTER_FIRST_OTHER)
			&& (point < SECOND_OTHER || point >= AFTER_SECOND_OTHER));
	}

	/** @return null if the game is still loading the model */
	@Nullable
	static Model createWisps(Client client)
	{
		return create(client, SoulModel::isWisp);
	}

	private static boolean isWisp(int point)
	{
		return point >= FIRST_WISP && point < FIRST_WISP + WISPS * WISP_POINTS;
	}

	/** @param points which points of the model to show */
	private static Model create(Client client, IntPredicate points)
	{
		ModelData model = client.loadModelData(MODEL);
		if (model == null)
		{
			return null;
		}

		ModelData own = model.cloneVertices().cloneTransparencies(true);
		byte[] transparencies = own.getFaceTransparencies();
		for (int i = 0; i < transparencies.length; i++)
		{
			boolean shown = points.test(own.getFaceIndices1()[i]);
			transparencies[i] = shown ? (byte) Math.round((transparencies[i] & 0xFF) * CLEARER) : INVISIBLE;
		}
		// lit the way the game does it for Nex
		return own.light(ModelData.DEFAULT_AMBIENT + 64, 850, -30, -50, -30);
	}
}
