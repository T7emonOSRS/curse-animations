package com.curseanimations;

import java.util.Map;
import lombok.RequiredArgsConstructor;

/**
 * All old models, animations and pictures that this plugin uses.
 */
@RequiredArgsConstructor
class OldLibrary
{
	private final Map<Integer, OldModel> models;
	private final Map<Integer, OldAnimation> animations;
	private final Map<String, OldPicture> pictures;

	OldModel getModel(int id)
	{
		return models.get(id);
	}

	OldAnimation getAnimation(int id)
	{
		return animations.get(id);
	}

	/** @param path where it is in the archive */
	OldPicture getPicture(String path)
	{
		return pictures.get(path);
	}
}
