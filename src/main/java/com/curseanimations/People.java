package com.curseanimations;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.Renderable;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.game.ItemManager;

/**
 * Everyone who can look different: you, and the people around you.
 */
@Singleton
class People
{
	/** How many people to do at once. They're the ones closest to you. */
	private static final int MOST = 40;
	/** How many of them can move as smoothly as you do. With more, everyone but you takes larger steps. */
	private static final int SMOOTH = 6;
	/**
	 * How long it takes to find out whether the plugin can leave the drawing of someone out, in client ticks. That's a lot
	 * better than hiding them from the game, because then you couldn't click on them.
	 */
	private static final int TRIAL = 50;
	/** How long ago the game can have drawn someone who's still there. */
	private static final int RECENTLY = 10;
	private static final int TILE_MASK = Perspective.LOCAL_TILE_SIZE - 1;

	private final Client client;
	private final CurseAnimationsConfig config;
	private final RenderCallbackManager renderCallbackManager;
	private final Pieces pieces;
	private final Supplier<OldLibrary> library;
	private final Function<Supplier<Player>, Person> maker;
	@Getter
	private final Person me;
	private final Map<Player, Person> others = new LinkedHashMap<>();
	/** How many people and monsters are standing on each tile. The game only draws one of them. */
	private final Map<LocalPoint, Integer> tiles = new HashMap<>();
	/** When the game last drew each of the others, or wanted to. */
	private final Map<Player, Integer> drawn = new HashMap<>();
	/** Whether the plugin can leave the drawing of someone out. That depends on which plugin does the drawing. */
	@Getter
	private boolean leavingOut = true;
	/** When the game last asked about that. */
	private int lastAsked;
	/** How long it hasn't, even though there's someone to ask about. */
	private int silence;
	/** The last one who had a turn to have a look at what they wear. */
	@Nullable
	private Player lastTurn;
	/** Whether this is asking the other plugins about someone. */
	@Getter
	private boolean asking;

	@Inject
	private People(Client client, CurseAnimationsConfig config, RenderCallbackManager renderCallbackManager,
		OldFiles oldFiles, ItemManager itemManager, Pieces pieces)
	{
		this.client = client;
		this.config = config;
		this.renderCallbackManager = renderCallbackManager;
		this.pieces = pieces;
		this.library = oldFiles::getLibrary;
		this.maker = who -> new Person(client, config, oldFiles, itemManager, pieces, who);
		this.me = maker.apply(client::getLocalPlayer);
	}

	/** Decides who to do. It's enough to call this on every game tick. */
	void choose()
	{
		Player local = client.getLocalPlayer();
		WorldView worldView = client.getTopLevelWorldView();
		if (!config.others() || !leavingOut || local == null || worldView == null)
		{
			stopOthers();
			return;
		}

		LocalPoint middle = local.getLocalLocation();
		List<Player> chosen = new ArrayList<>();
		for (Player player : worldView.players())
		{
			if (player != null && player != local && isInteresting(player))
			{
				chosen.add(player);
			}
		}
		if (chosen.size() > MOST)
		{
			chosen.sort(Comparator.comparingInt(player -> player.getLocalLocation().distanceTo(middle)));
			chosen = chosen.subList(0, MOST);
		}

		List<Player> now = chosen;
		others.entrySet().removeIf(entry ->
		{
			boolean gone = !now.contains(entry.getKey());
			if (gone)
			{
				entry.getValue().stop();
				drawn.remove(entry.getKey());
			}
			return gone;
		});
		for (Player player : now)
		{
			others.computeIfAbsent(player, p -> maker.apply(() -> others.containsKey(p) ? p : null));
		}
	}

	/** @return whether there's anything about someone else that could look different */
	private boolean isInteresting(Player player)
	{
		if (!Skeleton.hasOne(player))
		{
			return false;
		}

		PlayerComposition composition = player.getPlayerComposition();
		boolean oldFiles = library.get() != null;
		return oldFiles && !Look.getAll(composition, config, false).isEmpty()
			|| oldFiles && Weapon.of(composition, config, false) != null
			|| oldFiles && config.bowShot() && player.getInteracting() != null;
	}

	/** Has to be called on every client tick. */
	void tickOthers()
	{
		findOut();
		if (!leavingOut)
		{
			stopOthers();
		}
		if (others.isEmpty())
		{
			return;
		}

		findTiles();
		int pause = (others.size() + SMOOTH - 1) / SMOOTH;
		Player turn = findTurn();
		for (Map.Entry<Player, Person> entry : others.entrySet())
		{
			Player player = entry.getKey();
			Person person = entry.getValue();
			person.getWardrobe().update(player, () -> true, player == turn);
			person.tick(player);
			person.getStandIn().setPause(pause);
			person.show(player, List.of(), isDrawn(player) && isShown(player), false);
		}
	}

	/** Having a look at someone takes a moment, so that's one person at a time. */
	@Nullable
	private Player findTurn()
	{
		List<Player> waiting = others.entrySet().stream()
			.filter(entry -> entry.getValue().getWardrobe()
				.isWaitingForTurn())
			.map(Map.Entry::getKey)
			.collect(Collectors.toList());
		if (!waiting.isEmpty())
		{
			lastTurn = waiting.get((waiting.indexOf(lastTurn) + 1) % waiting.size());
			return lastTurn;
		}
		return null;
	}

	/**
	 * Finds out whether the plugin can leave the drawing of someone out. The game asks about everyone that it draws, unless
	 * whatever does the drawing doesn't work that way.
	 */
	private void findOut()
	{
		if (client.getGameCycle() - lastAsked <= RECENTLY)
		{
			leavingOut = true;
			silence = 0;
		}
		else if (me.getStandIn().isOnScreen() && ++silence > TRIAL)
		{
			leavingOut = false;
		}
	}

	private void findTiles()
	{
		tiles.clear();
		WorldView worldView = client.getTopLevelWorldView();
		for (Actor actor : worldView.players())
		{
			addTile(actor);
		}
		for (Actor actor : worldView.npcs())
		{
			addTile(actor);
		}
	}

	private void addTile(@Nullable Actor actor)
	{
		LocalPoint tile = actor == null ? null : getTile(actor);
		if (tile != null)
		{
			tiles.merge(tile, 1, Integer::sum);
		}
	}

	/** @return whether the game draws someone else, as far as it goes by where they are */
	private boolean isDrawn(Player player)
	{
		LocalPoint tile = getTile(player);
		return tile == null || tiles.getOrDefault(tile, 0) <= 1
			|| client.getGameCycle() - drawn.getOrDefault(player, -RECENTLY - 1) <= RECENTLY;
	}

	/**
	 * @return where someone stands, or null if they're on their way to another tile, because then the game always draws them
	 */
	@Nullable
	private static LocalPoint getTile(Actor actor)
	{
		LocalPoint location = actor.getLocalLocation();
		return (location.getX() & TILE_MASK) == Perspective.LOCAL_HALF_TILE_SIZE
			&& (location.getY() & TILE_MASK) == Perspective.LOCAL_HALF_TILE_SIZE ? location : null;
	}

	/** @return whether the other plugins let the game draw someone. Some of them hide people. */
	boolean isShown(Player player)
	{
		asking = true;
		try
		{
			return renderCallbackManager.addEntity(player, false);
		}
		finally
		{
			asking = false;
		}
	}

	/**
	 * Has to be called when the game is about to draw something.
	 *
	 * @return whether the plugin draws that now, so the game doesn't have to
	 */
	boolean isReplacing(Renderable renderable)
	{
		if (!(renderable instanceof Player))
		{
			return renderable instanceof ActorSpotAnim && (me.isReplacing(renderable)
				|| others.values().stream().anyMatch(other -> other.isReplacing(renderable)));
		}

		lastAsked = client.getGameCycle();
		if (renderable == client.getLocalPlayer())
		{
			return me.isReplacing(renderable);
		}
		Person other = others.get(renderable);
		if (other == null)
		{
			return false;
		}
		drawn.put((Player) renderable, lastAsked);
		return other.isReplacing(renderable);
	}

	/** For when someone leaves. */
	void remove(Player player)
	{
		drawn.remove(player);
		Person other = others.remove(player);
		if (other != null)
		{
			other.stop();
		}
	}

	void stopOthers()
	{
		others.values().forEach(other -> other.stop());
		others.clear();
		drawn.clear();
		tiles.clear();
	}

	/** For when it's all going to look different. */
	void clear()
	{
		me.getWardrobe().clear();
		others.values().forEach(other -> other.getWardrobe().clear());
	}

	/** For when none of it is needed any more. */
	void forget()
	{
		clear();
		pieces.clear();
	}

	/** For when someone takes damage. */
	void hit(Actor actor)
	{
		me.getCombat().hit(actor);
		others.values().forEach(other -> other.getCombat().hit(actor));
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		me.paint(graphics);
		others.values().forEach(other -> other.paint(graphics));
	}
}
