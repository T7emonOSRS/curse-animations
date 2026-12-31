package com.curseanimations;

import com.curseanimations.Pose.Part;
import java.awt.Color;
import java.awt.Graphics2D;
import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.Player;

/**
 * Blocking a hit with one of the deflect curses. The left arm swings out with streaks of light in front of it, while the
 * rest of the body carries on with what it was doing.
 */
class Deflect
{
	/** How long it takes to blend what the arm was doing with the movement, and back again, in client ticks. */
	private static final float FADE_IN = 4;
	private static final float FADE_OUT = 8;

	private final Client client;
	private final Streaks streaks;
	private final int worldView;
	/** Whether the arm joins in. Without it, there's only the light. */
	private boolean swinging;
	private int time;

	private Deflect(Client client, Player player, Streaks streaks)
	{
		this.client = client;
		this.streaks = streaks;
		this.worldView = player.getLocalLocation().getWorldView();
		this.swinging = !Combat.isBusy(player);
	}

	/** @return null if the game is still loading what's needed */
	@Nullable
	static Deflect start(Client client, Player player, Color colour, boolean hd)
	{
		Streaks streaks = Streaks.create(client, colour, hd);
		return streaks == null ? null : new Deflect(client, player, streaks);
	}

	boolean tick()
	{
		time++;
		Player player = client.getLocalPlayer();
		if (time >= Movement.DEFLECT.getLength()
			|| player == null
			|| player.getLocalLocation().getWorldView() != worldView) // stepped onto a boat
		{
			return false;
		}

		swinging &= !Combat.isBusy(player);
		streaks.update(player, time);
		return true;
	}

	Act getAct()
	{
		return swinging ? this::swing : null;
	}

	private void swing(Skeleton skeleton, float[][] points)
	{
		Pose pose = Pose.leftArm(Movement.DEFLECT.at(time), skeleton.getJoints(), skeleton.getPlace(Part.BODY, points));
		float strength = Math.min(1, Math.min(time / FADE_IN, (Movement.DEFLECT.getLength() - time) / FADE_OUT));
		skeleton.apply(points, pose, Act.ease(strength), 0);
	}

	void paint(Graphics2D graphics)
	{
		Player player = client.getLocalPlayer();
		View view = player == null ? null : View.of(client, player);
		if (view != null)
		{
			streaks.paint(graphics, view);
		}
	}

	void stop()
	{
		streaks.stop();
	}
}
