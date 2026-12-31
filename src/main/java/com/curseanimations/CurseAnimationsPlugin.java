package com.curseanimations;

import com.google.inject.Provides;
import java.awt.Graphics2D;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Renderable;
import net.runelite.api.Scene;
import net.runelite.api.TileObject;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Pre EOC",
	internalName = "curse-animations",
	description = "Makes your prayers, attacks and gear look the way they did from 2009 to 2012. Only you can see it.",
	tags = {"curse animations", "2009", "2010", "2011", "2012", "prayer", "piety", "zeal", "preserve", "rapid heal", "protect",
		"smite", "overhead", "turmoil", "berserker", "deflect", "soul split", "stance", "whip", "bow", "barrows", "dharok",
		"voidwaker", "korasi", "godsword", "dragon scimitar", "cosmetic", "nostalgia"}
)
public class CurseAnimationsPlugin extends Plugin implements RenderCallback
{
	/** How long to wait for the game to load what's needed, in client ticks of 20 ms. */
	private static final int PATIENCE = 50;
	/** How long to wait for other prayers that turn on at the same moment, because the game can report them separately. */
	private static final int MOMENT = 2;
	/** The same as PATIENCE, but for a hit. It would look odd if that took any longer. */
	private static final int HIT_PATIENCE = 10;
	private static final int UNKNOWN = -1;
	/** Hitpoints come back by themselves all the time, one by one. That isn't worth showing. */
	private static final int REGENERATION = 1;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private RenderCallbackManager renderCallbackManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private GlowOverlay glowOverlay;

	@Inject
	private OverheadIcon overheadIcon;

	@Inject
	private PrayerBook prayerBook;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private OldFiles oldFiles;

	@Inject
	private People people;

	@Inject
	private SoulSplit soulSplit;

	@Inject
	private SpellEffects spellEffects;

	@Inject
	private Hitsplats hitsplats;

	@Inject
	private HitStyles hitStyles;

	@Inject
	private Icons icons;

	@Inject
	private CurseAnimationsConfig config;

	@Nullable
	private Deflect deflect;
	/** The prayers that have just turned on, with what they should play, and how much longer to keep trying. */
	private final Map<Integer, Curse> turnedOn = new HashMap<>();
	private int waiting;
	private final Map<Integer, Instant> lastTurnedOff = new HashMap<>();
	/** Everyone who was just hit, and how much longer to keep trying to play something for that. */
	private final Map<Actor, Integer> hits = new HashMap<>();
	/** The player's hitpoints, and how many came back since the last game tick. */
	private int hitpoints = UNKNOWN;
	private int healed;
	/** Whether the player knows that they need the old files for what they wear. The settings change on another thread. */
	private volatile boolean hinted;

	@Provides
	CurseAnimationsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(CurseAnimationsConfig.class);
	}

	@Override
	protected void startUp()
	{
		hinted = false;
		renderCallbackManager.register(this);
		overlayManager.add(glowOverlay);
		overlayManager.add(hitsplats);
		overheadIcon.getOverlays().forEach(overlayManager::add);
		clientThread.invoke(prayerBook::update);
		loadOldFiles();
	}

	@Override
	protected void shutDown()
	{
		oldFiles.stop();
		renderCallbackManager.unregister(this);
		overlayManager.remove(glowOverlay);
		overlayManager.remove(hitsplats);
		overheadIcon.getOverlays().forEach(overlayManager::remove);
		clientThread.invoke(() ->
		{
			reset();
			people.forget();
			prayerBook.restore();
			hitsplats.restore();
			icons.clear();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (event.getGroup().equals(CurseAnimationsConfig.GROUP))
		{
			if (event.getKey().equals(CurseAnimationsConfig.OLD_FILES))
			{
				hinted = true; // they've found it
				loadOldFiles();
			}
			else if (Boolean.parseBoolean(event.getNewValue()))
			{
				hinted = false; // whoever turns something on expects to see it
			}
			clientThread.invoke(this::refresh);
		}
	}

	/** Shows everything with the settings and files that there are now. */
	private boolean refresh()
	{
		people.clear();
		icons.clear();
		if (hitsplats.update())
		{
			report("log out and back in to finish switching the hitsplats.");
		}
		return prayerBook.update();
	}

	/** Gets the game's own models and animations from 2012, if the player wants those. */
	private void loadOldFiles()
	{
		oldFiles.stop();
		if (!config.oldFiles())
		{
			return;
		}

		try
		{
			oldFiles.start(getPluginDirectory(), () -> clientThread.invoke(this::refresh), this::report);
		}
		catch (IOException e)
		{
			log.warn("There's no place for the old files", e);
		}
	}

	/** Tells the player something in the chat. */
	private void report(String message)
	{
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Pre EOC: " + message, null);
			}
		});
	}

	/** Most of the old looks need the old files, and those are off at first. That's easy to miss. */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		people.choose();
		if (healed > REGENERATION && client.getLocalPlayer() != null)
		{
			hitsplats.heal(healed);
		}
		healed = 0;
		Player player = client.getLocalPlayer();
		Person me = people.getMe();
		if (!hinted && !config.oldFiles() && player != null
			&& (me.getWardrobe().isInOldFiles(player) || me.getCombat().isInOldFiles(player)))
		{
			hinted = true;
			report("turn on \"Use the original files\" in this plugin's settings to see your gear and attacks of 2012.");
		}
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
			turnedOn.put(prayer, curse);
			waiting = PATIENCE;
		}
	}

	/** @return the curse that belongs to a prayer, or null if there's none or if it's off in the settings */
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
	public void onHitsplatApplied(HitsplatApplied event)
	{
		Hitsplat hitsplat = event.getHitsplat();
		hitsplats.add(event.getActor(), hitsplat);
		// either the player blocked something, or they damaged someone else
		if (hitsplat.getAmount() > 0)
		{
			people.hit(event.getActor());
		}
		boolean onPlayer = event.getActor() == client.getLocalPlayer();
		if (hitsplat.isMine() && onPlayer == (hitsplat.getAmount() == 0))
		{
			hits.put(event.getActor(), HIT_PATIENCE);
		}
	}

	/** The game doesn't show a hitsplat when the player heals. */
	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() == Skill.HITPOINTS)
		{
			healed += hitpoints == UNKNOWN ? 0 : Math.max(0, event.getBoostedLevel() - hitpoints);
			hitpoints = event.getBoostedLevel();
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		tick();
		spellEffects.tick();
	}

	private void tick()
	{
		people.tickOthers();
		Player player = client.getLocalPlayer();
		Person me = people.getMe();
		if (player != null)
		{
			me.getWardrobe().update(player, () -> isOutfitNeeded(player), true);
		}
		if (deflect != null && !deflect.tick())
		{
			stopDeflecting();
		}
		soulSplit.tick();
		if (player == null)
		{
			me.stop();
			return;
		}

		me.tick(player);
		playTurnedOn(player);
		hits.entrySet().removeIf(hit -> react(player, hit.getKey()) || hit.setValue(hit.getValue() - 1) == 0);
		boolean deflects = !me.getCombat().isAttacking() && deflect != null && deflect.getAct() != null;
		me.show(player, deflects ? List.of(deflect.getAct()) : List.of(), people.isShown(player),
			!people.isLeavingOut());
	}

	/** Having a look at what the player wears takes a moment, so that only happens if something is going to need it. */
	private boolean isOutfitNeeded(Player player)
	{
		Person me = people.getMe();
		return !turnedOn.isEmpty() || me.getCurses().isPlaying() || getDeflect(player) != null
			|| me.getCombat().isOutfitNeeded(player) || me.getWardrobe().isChanged(player);
	}

	private void playTurnedOn(Player player)
	{
		if (turnedOn.isEmpty() || waiting-- > PATIENCE - MOMENT)
		{
			return;
		}

		boolean started = Skeleton.hasOne(player)
			&& people.getMe().getCurses().start(player, EnumSet.copyOf(turnedOn.values()),
				people.getMe().getCombat().isAttacking());
		if (started || waiting == 0)
		{
			turnedOn.clear();
		}
	}

	/**
	 * Plays what goes with a hit, if there is anything.
	 *
	 * @param actor who was hit
	 * @return false if the game is still loading what's needed
	 */
	private boolean react(Player player, Actor actor)
	{
		if (actor != player)
		{
			boolean smite = OverheadCurse.of(player.getOverheadIcon()) == OverheadCurse.SOUL_SPLIT;
			boolean plays = smite && config.soulSplitAnimation() && actor.getWorldView() == player.getWorldView();
			return !plays || soulSplit.start(player, actor);
		}

		OverheadCurse curse = getDeflect(player);
		if (curse == null || deflect != null)
		{
			return true;
		}

		deflect = Deflect.start(client, player, curse.getLight(), config.hdEffects());
		return deflect != null;
	}

	/**
	 * @return the deflect curse that the player should block with now, or null if there's none or if it's off in the
	 * settings
	 */
	private OverheadCurse getDeflect(Player player)
	{
		OverheadCurse curse = OverheadCurse.of(player.getOverheadIcon());
		return curse == OverheadCurse.SOUL_SPLIT || !config.deflectAnimation() ? null : curse;
	}

	@Subscribe
	public void onGraphicChanged(GraphicChanged event)
	{
		hitStyles.change(event.getActor());
		spellEffects.change(event.getActor());
	}

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		hitStyles.move(event.getProjectile());
		spellEffects.move(event.getProjectile());
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		icons.update();
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned event)
	{
		people.remove(event.getPlayer());
		hitsplats.remove(event.getPlayer());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		hitsplats.remove(event.getNpc());
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOADING:
				soulSplit.stop(); // the player could have left whoever it was
				break;
			case LOGIN_SCREEN:
			case HOPPING:
				reset();
				break;
		}
	}

	/** Paints the HD effects that go over the game. */
	void paint(Graphics2D graphics)
	{
		soulSplit.paint(graphics);
		people.paint(graphics);
		if (deflect != null)
		{
			deflect.paint(graphics);
		}
	}

	private void reset()
	{
		turnedOn.clear();
		hits.clear();
		soulSplit.stop();
		stopDeflecting();
		people.getMe().stop();
		people.stopOthers();
		spellEffects.stop();
		hitsplats.clear();
		hitpoints = UNKNOWN;
		healed = 0;
	}

	private void stopDeflecting()
	{
		if (deflect != null)
		{
			deflect.stop();
			deflect = null;
		}
	}

	/**
	 * Leaves out the real player while a stand-in is there. The game has already worked out what you can click on by then,
	 * so nothing changes about that.
	 */
	@Override
	public boolean drawObject(Scene scene, TileObject object)
	{
		return !(object instanceof GameObject) || !people.isReplacing(((GameObject) object).getRenderable());
	}

	/**
	 * Not everything that can do the drawing asks about the above. If it doesn't, this hides the real player. Their prayer
	 * icon, hitpoints bar and so on stay visible. It also hides spells that look different.
	 *
	 * @param ui whether it's about those
	 */
	@Override
	public boolean addEntity(Renderable renderable, boolean ui)
	{
		if (spellEffects.isReplacing(renderable))
		{
			return false;
		}
		return ui || people.isLeavingOut() || people.isAsking() || !(renderable instanceof Actor)
			|| !people.getMe().getStandIn().isHiding((Actor) renderable);
	}
}
