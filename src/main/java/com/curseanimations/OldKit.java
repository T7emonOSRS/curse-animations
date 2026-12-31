package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import net.runelite.api.kit.KitType;

/**
 * What the default man and woman of 2012 look like, with a cape. This is never drawn, but old animations go by it.
 */
@RequiredArgsConstructor
enum OldKit
{
	HEAD(KitType.HAIR, 230, 403),
	JAW(KitType.JAW, 246, null),
	TORSO(KitType.TORSO, 292, 456),
	ARMS(KitType.ARMS, 151, 332),
	HANDS(KitType.HANDS, 176, 353),
	LEGS(KitType.LEGS, 40250, 40489),
	FEET(KitType.BOOTS, 181, 358),
	CAPE(KitType.CAPE, 323, 481);

	private final KitType slot;
	private final int man;
	@Nullable
	private final Integer woman;

	/** Adds all of it to a body, except what's replaced by gear. */
	static void addTo(OldBody body, OldLibrary library, Build build, Set<KitType> replaced)
	{
		for (OldKit kit : values())
		{
			Integer id = build == Build.MALE ? (Integer) kit.man : kit.woman;
			if (id != null && !replaced.contains(kit.slot))
			{
				OldModel model = library.getModel(id);
				Part[] parts = new Part[model.getPointCount()];
				for (int i = 0; i < parts.length; i++)
				{
					parts[i] = OldBody.getPart(model.labels[i]);
				}
				body.add(model.points, model.labels, parts);
			}
		}
	}

	static Collection<Integer> getModels()
	{
		List<Integer> models = new ArrayList<>();
		for (OldKit kit : values())
		{
			models.add(kit.man);
			if (kit.woman != null)
			{
				models.add(kit.woman);
			}
		}
		return models;
	}
}
