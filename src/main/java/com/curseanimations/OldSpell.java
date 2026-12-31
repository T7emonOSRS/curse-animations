package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Projectile;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;

/**
 * One of the effects that the game had in 2012, around a player or a monster, or on its way to one.
 */
class OldSpell extends RuneLiteObject
{
	private static final int INVISIBLE = 255;
	/** How much of that there is in one of the game's units. */
	private static final int FADE = 8;
	/** Magic gives light itself, so the side that's away from the light isn't really dark. */
	private static final float SHADE = 0.15f;
	/** Which faces to use as a source of light: every so many of them, if they're not too see-through and not too small. */
	private static final int LIGHT_STEP = 4;
	private static final int DARK = 200;
	private static final float SMALLEST = 1;

	private final Client client;
	/** Null if it's on its way. */
	@Getter
	@Nullable
	private final Actor actor;
	/** What the game has on its way now, or null if it's around someone. */
	@Nullable
	private final Projectile projectile;
	/** Whether that goes over the ground instead of through the air. */
	private final boolean onGround;
	private final int height;
	private final int worldView;
	private final OldModel model;
	private final OldAnimation animation;
	private final OldBody body;
	private final Clouds clouds;
	private final Mesh mesh;
	private final Canvas canvas;
	/** In the game's own count of client ticks. */
	private final int start;

	private OldSpell(Client client, @Nullable Actor actor, @Nullable Projectile projectile, boolean onGround,
		OldModel model, OldAnimation animation, int start, int height, Mesh mesh, Canvas canvas)
	{
		super(client);
		this.client = client;
		this.actor = actor;
		this.projectile = projectile;
		this.onGround = onGround;
		this.worldView = actor == null ? client.getTopLevelWorldView().getId() : actor.getLocalLocation().getWorldView();
		this.model = model;
		this.animation = animation;
		this.start = start;
		this.height = height;
		this.mesh = mesh;
		this.canvas = canvas;
		this.clouds = new Clouds(model);
		this.body = new OldBody();
		Part[] parts = new Part[model.getPointCount()];
		Arrays.fill(parts, Part.BODY);
		body.add(model.points, model.labels, parts);
	}

	/**
	 * @param delay how long to wait on top of what the effect says, in client ticks
	 * @return null if the game is still loading what's needed
	 */
	@Nullable
	static OldSpell start(Client client, OldLibrary library, OldEffect effect, Actor actor, int delay)
	{
		return start(client, library, effect, actor, null, false, client.getGameCycle() + effect.delay + delay);
	}

	/**
	 * @param projectile what the game shows now, which this goes along with
	 * @param onGround whether it goes over the ground instead of through the air
	 * @return null if the game is still loading what's needed
	 */
	@Nullable
	static OldSpell start(Client client, OldLibrary library, OldEffect effect, Projectile projectile, boolean onGround)
	{
		return start(client, library, effect, null, projectile, onGround, projectile.getStartCycle());
	}

	@Nullable
	private static OldSpell start(Client client, OldLibrary library, OldEffect effect, @Nullable Actor actor,
		@Nullable Projectile projectile, boolean onGround, int start)
	{
		OldModel model = library.getModel(effect.model);
		Mesh mesh = new Mesh(model.getPointCount(), model.getFaceCount(), 0);
		int[][] shaded = Light.OUTSIDE.shade(model.points, model.corners, model.colours, model.flat);
		for (int corner = 0; corner < shaded.length; corner++)
		{
			System.arraycopy(model.corners[corner], 0, mesh.corners[corner], 0, mesh.getFaceCount());
			for (int i = 0; i < mesh.getFaceCount(); i++)
			{
				mesh.colours[corner][i] = Light.mix(model.colours[i], shaded[corner][i], SHADE);
			}
		}
		Canvas canvas = Canvas.create(client, mesh.getPointCount(), mesh.getFaceCount());
		if (canvas == null)
		{
			return null;
		}
		OldSpell spell = new OldSpell(client, actor, projectile, onGround, model,
			library.getAnimation(effect.animation), start, effect.height, mesh, canvas);
		spell.update();
		return spell;
	}

	/** Has to be called on every client tick. */
	void update()
	{
		follow();
		setActive(getTime() >= 0 && !isOver());
	}

	/** @return how long ago it started, in client ticks. That's less than 0 if it still has to start. */
	int getTime()
	{
		return client.getGameCycle() - start;
	}

	boolean isOver()
	{
		if (projectile != null)
		{
			return client.getGameCycle() > projectile.getEndCycle();
		}
		return getTime() >= animation.getLength()
			|| actor.getLocalLocation().getWorldView() != worldView; // stepped onto a boat
	}

	@Override
	public void tick(int ticksSinceLastFrame)
	{
		follow();
	}

	private void follow()
	{
		if (isOver() || client.getLocalPlayer() == null)
		{
			return;
		}
		if (projectile != null)
		{
			LocalPoint location = new LocalPoint((int) projectile.getX(), (int) projectile.getY(), worldView);
			setLocation(location, projectile.getSourceLevel());
			setZ(onGround ? Perspective.getTileHeight(client, location, projectile.getSourceLevel())
				: (int) projectile.getZ());
			setOrientation(projectile.getOrientation());
			return;
		}
		setLocation(actor.getLocalLocation(), actor.getWorldView().getPlane());
		setZ(Drain.getFloor(client, actor) - height);
		setOrientation(actor.getCurrentOrientation());
	}

	@Override
	public Model getModel()
	{
		if (getTime() < 0 || isOver())
		{
			return null;
		}

		List<OldAnimation.Step> steps = animation.at(getTime(), projectile != null);
		byte[] transparencies = getTransparencies(steps);
		clouds.paint(mesh.colours, transparencies, getTime());
		Model drawn = canvas.draw(mesh, null, getPoints(steps), transparencies);
		drawn.calculateBoundsCylinder();
		return drawn;
	}

	/** @return some points in the model that give light now, or none if it isn't there */
	float[][] getLights()
	{
		List<float[]> lights = new ArrayList<>();
		if (getTime() >= 0 && !isOver())
		{
			List<OldAnimation.Step> steps = animation.at(getTime(), projectile != null);
			float[][] points = getPoints(steps);
			byte[] transparencies = getTransparencies(steps);
			for (int i = 0; i < transparencies.length; i += LIGHT_STEP)
			{
				float[] corner = getPoint(points, model.corners[0][i]);
				float[] other = getPoint(points, model.corners[1][i]);
				double size = Math.hypot(Math.hypot(other[0] - corner[0], other[1] - corner[1]), other[2] - corner[2]);
				if ((transparencies[i] & INVISIBLE) < DARK && size > SMALLEST)
				{
					lights.add(corner);
				}
			}
		}
		return lights.toArray(new float[0][]);
	}

	private static float[] getPoint(float[][] points, int i)
	{
		return new float[]{points[0][i], points[1][i], points[2][i]};
	}

	private float[][] getPoints(List<OldAnimation.Step> steps)
	{
		Placement[] places = body.pose(steps);
		float[][] points = new float[3][model.getPointCount()];
		for (int i = 0; i < model.getPointCount(); i++)
		{
			float[] point = getPoint(model.points, i);
			if (model.labels[i] != OldBody.NO_LABEL)
			{
				point = places[model.labels[i]].apply(point);
			}
			points[0][i] = point[0];
			points[1][i] = point[1];
			points[2][i] = point[2];
		}
		return points;
	}

	private byte[] getTransparencies(List<OldAnimation.Step> steps)
	{
		float[] transparencies = new float[model.getFaceCount()];
		for (int i = 0; i < transparencies.length; i++)
		{
			transparencies[i] = model.transparencies[i];
		}
		for (OldAnimation.Step step : steps)
		{
			if (step.type == OldAnimation.FADE)
			{
				for (int i = 0; i < transparencies.length; i++)
				{
					int label = model.faceLabels[i];
					boolean fades = Arrays.stream(step.labels).anyMatch(l -> l == label);
					transparencies[i] += fades ? step.amount[0] * FADE : 0;
				}
			}
		}

		byte[] result = new byte[transparencies.length];
		for (int i = 0; i < result.length; i++)
		{
			result[i] = (byte) Math.round(Math.max(0, Math.min(INVISIBLE, transparencies[i])));
		}
		return result;
	}
}
