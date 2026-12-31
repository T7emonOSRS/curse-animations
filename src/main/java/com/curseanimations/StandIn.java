package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.Getter;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * Stands in for the player whenever something about them has to look different: in the same place, doing the same, but
 * with other gear or in a pose of our own.
 */
class StandIn extends PlayerObject
{
	/** In client ticks. Longer than a frame takes, even on a slow computer. */
	private static final int RECENTLY = 25;
	private static final int ROUNDING = 3;
	/** How many points and faces there's room for. That's enough for almost everything that a player can wear. */
	private static final int ROOM = 3000;
	private static final int TILE_MASK = Perspective.LOCAL_TILE_SIZE - 1;

	private final Client client;
	private final Wardrobe wardrobe;
	private final Supplier<Player> who;
	/** What the body does instead of what the game says. The later ones build on the earlier ones. */
	private List<Act> acts = List.of();
	@Nullable
	private Canvas canvas;
	/** How the player holds an arrow now, or null if that's how the game has it. */
	@Getter
	@Nullable
	private Grip grip;
	private int lastDrawn = -RECENTLY - 1;
	private int lastShared = -RECENTLY - 1;
	/** How many client ticks to go on with the same model, to save time in a crowd. */
	private int pause = 1;
	@Nullable
	private Model lastModel;
	private int lastStep;

	/** @param who gives the player that this is for, or null if they aren't there */
	StandIn(Client client, Wardrobe wardrobe, Supplier<Player> who)
	{
		super(client, who);
		this.client = client;
		this.wardrobe = wardrobe;
		this.who = who;
	}

	/** @param acts what the body does instead of what the game says. The later ones build on the earlier ones. */
	void setActs(List<Act> acts)
	{
		this.acts = acts;
	}

	/**
	 * Has to be called on every client tick. Without a reason to be there, the player is drawn by the game itself.
	 *
	 * @param shown whether anyone should see the player at all
	 */
	void update(Player player, boolean shown)
	{
		Outfit outfit = wardrobe.getOutfit();
		boolean needed = shown && outfit != null && (!acts.isEmpty() || outfit.isChanged());
		if (needed && (canvas == null || !canvas.fits(outfit.getMesh())))
		{
			canvas = Canvas.create(client, Math.max(ROOM, outfit.getMesh().getPointCount()),
				Math.max(ROOM, outfit.getMesh().getFaceCount()));
		}
		// Players are drawn layer by layer, to keep clothing from showing through whatever is on top of it. The armour of
		// 2012 doesn't have layers, because the graphics card already worked out what's in front of what by then.
		boolean byDepth = outfit != null && outfit.isByDepth() && client.isGpu();
		setRenderMode(byDepth ? Renderable.RENDERMODE_DEFAULT : player.getRenderMode());
		setVisible(player, needed && canvas != null);
	}

	/** @param pause how many client ticks to go on with the same model, to save time in a crowd */
	void setPause(int pause)
	{
		this.pause = pause;
	}

	/** @return whether it's safe to hide the real player. If the game doesn't draw this for whatever reason, it's not. */
	boolean isOnScreen()
	{
		return isActive() && client.getGameCycle() - lastDrawn <= RECENTLY;
	}

	/**
	 * This is only for when the plugin can't leave the drawing out, so it has to take the player out of the game's list.
	 * The game only draws one person on each tile, and it starts with the player. If it can't draw the player, it goes
	 * on to the next one, but they have to stay hidden behind the stand-in.
	 */
	boolean isHiding(Actor actor)
	{
		Player player = who.get();
		if (player == null || !isOnScreen())
		{
			return false;
		}
		if (actor == player)
		{
			return true;
		}

		LocalPoint tile = player.getLocalLocation();
		boolean shared = tile.equals(actor.getLocalLocation())
			&& (tile.getX() & TILE_MASK) == Perspective.LOCAL_HALF_TILE_SIZE
			&& (tile.getY() & TILE_MASK) == Perspective.LOCAL_HALF_TILE_SIZE
			&& actor.getWorldArea().getWidth() == 1;
		if (shared)
		{
			lastShared = client.getGameCycle();
		}
		return shared;
	}

	@Override
	public Model getModel()
	{
		Player player = who.get();
		Model real = player == null ? null : player.getModel();
		if (real == null)
		{
			return null;
		}

		lastDrawn = client.getGameCycle();
		if (player != client.getLocalPlayer())
		{
			return getModel(player, real);
		}

		Model model = draw(real);
		if (model != real && !isMeasured(model))
		{
			model = player.getModel(); // anything is better than nobody
		}
		if (client.getGameCycle() - lastShared <= RECENTLY)
		{
			addToMenu(player, model);
		}
		return model;
	}

	/** For someone else. That can be a whole crowd, so they don't get a new model every time. */
	private Model getModel(Player player, Model real)
	{
		// not everyone at the same moment, or that one frame would take a lot longer
		int step = (client.getGameCycle() + player.getId()) / pause;
		if (lastModel != null && step == lastStep)
		{
			return lastModel;
		}

		Model model = draw(real);
		boolean fits = model != real && isMeasured(model);
		lastModel = fits ? model : null; // the game uses the real one for everybody, so that can't be kept
		lastStep = step;
		return fits ? model : real;
	}

	private Model draw(Model real)
	{
		Outfit outfit = wardrobe.getOutfit();
		Hands hands = outfit == null ? null : outfit.look(real);
		if (hands == null || canvas == null || !outfit.fits(canvas))
		{
			return real; // the player is just changing gear, for example
		}

		float[][] points = outfit.follow(hands.getPoints(real));
		float[][] other = hands.getOther() == null ? null : hands.getOtherPoints(real);
		Skeleton body = outfit.getBody();
		Placement before = body.getPlace(Part.WEAPON, points);
		Placement armBefore = body.getPlace(hands.getArm(), points);
		acts.forEach(act -> act.move(body, points));
		float[] fist = body.getJoints().fist;
		grip = acts.isEmpty() ? null : new Grip(
			body.getPlace(Part.WEAPON, points).after(before.undo()),
			body.getPlace(Part.LEFT_FOREARM, points).apply(fist),
			body.getPlace(Part.RIGHT_FOREARM, points).apply(new float[]{-fist[0], fist[1], fist[2]}));
		if (other != null && !acts.isEmpty())
		{
			body.getPlace(hands.getArm(), points).after(armBefore.undo()).move(other);
		}
		return outfit.draw(canvas, real, points, other, acts);
	}

	/**
	 * Right-clicking the player lists everyone on their tile. The game can't do that for someone it doesn't draw, so
	 * this tells it that they're here.
	 */
	private void addToMenu(Player player, Model model)
	{
		WorldView worldView = player.getWorldView();
		if (worldView.isTopLevel())
		{
			// this is how the game numbers players
			long id = (player.getId() & 0xFFFFFFFFL) << 20 | (worldView.getId() & 0xFFFL) << 52;
			client.checkClickbox(worldView.getCanvasProjection(), model, getOrientation(), getX(), getZ(), getY(), id);
		}
	}

	/** Checks that the game's measurements of a model are right, because drawing goes wrong if it's larger than that. */
	private static boolean isMeasured(Model model)
	{
		model.calculateBoundsCylinder();
		float up = 0;
		float down = 0;
		float square = 0;
		float[] xs = model.getVerticesX();
		float[] ys = model.getVerticesY();
		float[] zs = model.getVerticesZ();
		for (int i = 0; i < model.getVerticesCount(); i++)
		{
			up = Math.max(up, -ys[i]);
			down = Math.max(down, ys[i]);
			square = Math.max(square, xs[i] * xs[i] + zs[i] * zs[i]);
		}
		double sideways = Math.sqrt(square);
		int below = model.getDiameter() - model.getRadius();
		return model.getRadius() + ROUNDING >= Math.hypot(sideways, up) && below + ROUNDING >= Math.hypot(sideways, down);
	}
}
