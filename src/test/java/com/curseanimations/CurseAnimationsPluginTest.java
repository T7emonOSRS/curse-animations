package com.curseanimations;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class CurseAnimationsPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(CurseAnimationsPlugin.class);
		RuneLite.main(args);
	}
}
