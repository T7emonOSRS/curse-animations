package com.curseanimations;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * Soul Split, for everyone that you've damaged at the moment.
 */
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class SoulSplit
{
	/** How much of what's behind the glow it can cover. */
	private static final float GLOW_LIMIT = 0.55f;

	private final Client client;
	private final List<Drain> drains = new ArrayList<>();
	/** They share this, because painting a glow takes longer than anything else. */
	private final Glow glow = new Glow(OverheadCurse.SOUL_SPLIT.getLight(), GLOW_LIMIT);

	/** @return false if the game is still loading what's needed */
	boolean start(Player player, Actor target)
	{
		Drain drain = Drain.start(client, player, target);
		if (drain != null)
		{
			drains.add(drain);
		}
		return drain != null;
	}

	void tick()
	{
		drains.removeIf(drain ->
		{
			boolean over = !drain.tick();
			if (over)
			{
				drain.stop();
			}
			return over;
		});
	}

	void paint(Graphics2D graphics)
	{
		Player player = client.getLocalPlayer();
		View view = drains.isEmpty() || player == null ? null : View.of(client, player);
		if (view != null)
		{
			drains.forEach(drain -> drain.addLight(player, view, glow));
			glow.paint(graphics, view.getScale());
		}
	}

	void stop()
	{
		drains.forEach(Drain::stop);
		drains.clear();
	}
}
