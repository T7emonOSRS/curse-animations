package com.curseanimations;

import com.google.inject.Provides;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Curse Animations",
	description = "Plays the old Turmoil and Berserker animations when you turn on certain prayers. Only you can see them.",
	tags = {"prayer", "piety", "zeal", "preserve", "rapid heal", "turmoil", "berserker", "cosmetic", "nostalgia"}
)
public class CurseAnimationsPlugin extends Plugin implements RenderCallback
{
	/** How long to wait for the player to be free and for the game to load what's needed, in client ticks of 20 ms. */
	private static final int PATIENCE = 50;
	/** How long to wait for other prayers that turn on at the same moment, because the game can report them separately. */
	private static final int MOMENT = 2;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private RenderCallbackManager renderCallbackManager;

	@Inject
	private CurseAnimationsConfig config;

	private CurseEffect effect;
	/** The prayers that have just turned on, with what they should play, and how much longer to keep trying. */
	private final Map<Integer, Curse> turnedOn = new HashMap<>();
	private int waiting;
	private final Map<Integer, Instant> lastTurnedOff = new HashMap<>();

	@Provides
	CurseAnimationsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CurseAnimationsConfig.class);
	}

	@Override
	protected void startUp()
	{
		renderCallbackManager.register(this);
	}

	@Override
	protected void shutDown()
	{
		renderCallbackManager.unregister(this);
		clientThread.invoke(() ->
		{
			turnedOn.clear();
			stop();
		});
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		int prayer = event.getVarbitId();
		Curse curse = getCurse(prayer);
		if (curse == null)
		{
			return;
		}

		if (event.getValue() == 0)
		{
			lastTurnedOff.put(prayer, Instant.now());
			turnedOn.remove(prayer);
			return;
		}

		Duration off = Duration.between(lastTurnedOff.getOrDefault(prayer, Instant.EPOCH), Instant.now());
		if (client.getGameState() == GameState.LOGGED_IN && off.toMillis() >= config.flickTime())
		{
			stop();
			turnedOn.put(prayer, curse);
			waiting = PATIENCE;
		}
	}

	/**
	 * @return the curse that belongs to a prayer, or null if there's none or if it's off in the settings
	 */
	private Curse getCurse(int prayer)
	{
		switch (prayer)
		{
			case VarbitID.PRAYER_PIETY:
				return config.piety() ? Curse.TURMOIL : null;
			case VarbitID.PRAYER_ZEAL:
				return config.zeal() ? Curse.TURMOIL : null;
			case VarbitID.PRAYER_PRESERVE:
				return config.preserve() ? Curse.BERSERKER : null;
			case VarbitID.PRAYER_RAPIDHEAL:
				return config.rapidHeal() ? Curse.BERSERKER : null;
			default:
				return null;
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (effect != null && !effect.tick())
		{
			stop();
		}

		Player player = client.getLocalPlayer();
		if (player == null || turnedOn.isEmpty() || waiting-- > PATIENCE - MOMENT)
		{
			return;
		}

		effect = CurseEffect.start(client, config, player, EnumSet.copyOf(turnedOn.values()));
		if (effect != null || waiting == 0)
		{
			turnedOn.clear();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			turnedOn.clear();
			stop();
		}
	}

	private void stop()
	{
		if (effect != null)
		{
			effect.stop();
			effect = null;
		}
	}

	/**
	 * Hides the real player while the stand-in is there. Their prayer icon, hitpoints bar and so on stay visible.
	 */
	@Override
	public boolean addEntity(Renderable renderable, boolean ui)
	{
		return ui || effect == null || !effect.isPlayerHidden() || renderable != client.getLocalPlayer();
	}
}
