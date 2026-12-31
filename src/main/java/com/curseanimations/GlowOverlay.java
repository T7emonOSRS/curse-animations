package com.curseanimations;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Paints the glow over the game, but under the interfaces.
 */
class GlowOverlay extends Overlay
{
	private final CurseAnimationsPlugin plugin;
	private final CurseAnimationsConfig config;

	@Inject
	private GlowOverlay(CurseAnimationsPlugin plugin, CurseAnimationsConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (config.hdEffects())
		{
			plugin.paint(graphics);
		}
		return null;
	}
}
