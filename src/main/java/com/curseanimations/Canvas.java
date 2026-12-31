package com.curseanimations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/**
 * A model that any mesh can be put into. RuneLite can't make a model out of nothing, so this one starts as a pile of
 * others, with enough points and faces for a player with all their gear.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
class Canvas
{
	/** Has 90 textures in it. Models have no gameval constants. */
	private static final int TEXTURED_MODEL = 28954;
	/** Has more than 600 points and 1100 faces. */
	private static final int LARGE_MODEL = 43216;
	/** The game would join points that are in the same place, so each of them is put somewhere else. */
	private static final int APART = 3000;
	/** The game can't draw anything with more than 6500 points or faces. */
	private static final int MOST_COPIES = 10;
	private static final int NOT_DRAWN = -2;

	private final Model model;
	/** What's in it now. */
	private Mesh mesh;
	private boolean[] hidden;

	/**
	 * @param points how many points have to fit
	 * @param faces how many faces have to fit
	 * @return null if the game is still loading the models
	 */
	@Nullable
	static Canvas create(Client client, int points, int faces)
	{
		List<ModelData> pile = new ArrayList<>();
		pile.add(client.loadModelData(TEXTURED_MODEL));
		for (int i = 1; i <= MOST_COPIES; i++)
		{
			ModelData next = client.loadModelData(LARGE_MODEL);
			if (next == null || pile.get(0) == null)
			{
				return null;
			}
			pile.add(next.cloneVertices().translate(0, APART * i, 0));
			if (i * next.getVerticesCount() > points && i * next.getFaceCount() > faces)
			{
				Model model = client.mergeModels(pile.toArray(new ModelData[0])).cloneTransparencies(true).light();
				if (model.getVerticesCount() >= points && model.getFaceCount() >= faces)
				{
					return new Canvas(model);
				}
			}
		}
		return null;
	}

	boolean fits(Mesh mesh)
	{
		return model.getVerticesCount() >= mesh.getPointCount() && model.getFaceCount() >= mesh.getFaceCount();
	}

	/**
	 * @param hidden which faces to leave out, or null for none
	 * @param points where the points of the mesh are now
	 * @param transparencies how see-through its faces are now
	 */
	Model draw(Mesh mesh, @Nullable boolean[] hidden, float[][] points, byte[] transparencies)
	{
		if (mesh != this.mesh || hidden != this.hidden)
		{
			this.mesh = mesh;
			this.hidden = hidden;
			putFaces();
		}

		int count = mesh.getPointCount();
		System.arraycopy(points[0], 0, model.getVerticesX(), 0, count);
		System.arraycopy(points[1], 0, model.getVerticesY(), 0, count);
		System.arraycopy(points[2], 0, model.getVerticesZ(), 0, count);
		System.arraycopy(transparencies, 0, model.getFaceTransparencies(), 0, mesh.getFaceCount());
		model.translate(0, 0, 0); // makes the game measure it again
		return model;
	}

	private void putFaces()
	{
		int count = mesh.getFaceCount();
		int[][] corners = {model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3()};
		int[][] colours = {model.getFaceColors1(), model.getFaceColors2(), model.getFaceColors3()};
		int[][] textureCorners = {model.getTexIndices1(), model.getTexIndices2(), model.getTexIndices3()};
		int textures = Math.min(mesh.textureCorners[0].length, textureCorners[0].length);
		for (int corner = 0; corner < corners.length; corner++)
		{
			// whatever is left over has no size
			Arrays.fill(corners[corner], 0);
			System.arraycopy(mesh.corners[corner], 0, corners[corner], 0, count);
			System.arraycopy(mesh.colours[corner], 0, colours[corner], 0, count);
			Arrays.fill(textureCorners[corner], 0);
			System.arraycopy(mesh.textureCorners[corner], 0, textureCorners[corner], 0, textures);
		}
		for (int i = 0; i < model.getFaceCount(); i++)
		{
			boolean drawn = i < count && (hidden == null || !hidden[i]);
			if (!drawn)
			{
				colours[2][i] = NOT_DRAWN;
			}
			boolean textured = drawn && mesh.textures[i] != -1;
			model.getFaceTextures()[i] = textured ? mesh.textures[i] : -1;
			model.getTextureFaces()[i] = textured && (mesh.textureFaces[i] & 0xFF) < textures ? mesh.textureFaces[i] : -1;
			model.getFaceRenderPriorities()[i] = i < count ? mesh.layers[i] : 0;
		}
		if (model.getFaceBias() != null)
		{
			Arrays.fill(model.getFaceBias(), (byte) 0);
			System.arraycopy(mesh.forwards, 0, model.getFaceBias(), 0, count);
		}
		Arrays.fill(model.getVerticesX(), 0);
		Arrays.fill(model.getVerticesY(), 0);
		Arrays.fill(model.getVerticesZ(), 0);
		Arrays.fill(model.getFaceTransparencies(), (byte) 0);
	}
}
