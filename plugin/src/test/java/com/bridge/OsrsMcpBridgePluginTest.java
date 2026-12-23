package com.bridge;

import com.dropHighlighter.DropHighlighterPlugin;
import com.araxxor.AraxxorHelperPlugin;
import com.blowpipe.BlowpipeDartsPlugin;
import com.cerberus.CerberusHelperPlugin;
import com.cursorlock.CursorLockPlugin;
import com.doom.DoomHelperPlugin;
import com.farmrun.FarmRunPlugin;
import com.kalphite.KalphiteFlinchPlugin;
import com.maggotking.MaggotKingHelperPlugin;
import com.sailing.SailingSteeringPlugin;
import com.spawntimer.SpawnTimerPlugin;
import com.wardens.WardensHelperPlugin;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class OsrsMcpBridgePluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(
			OsrsMcpBridgePlugin.class,
			CerberusHelperPlugin.class,
			AraxxorHelperPlugin.class,
			DropHighlighterPlugin.class,
			KalphiteFlinchPlugin.class,
			FarmRunPlugin.class,
			SailingSteeringPlugin.class,
			SpawnTimerPlugin.class,
			DoomHelperPlugin.class,
			WardensHelperPlugin.class,
			CursorLockPlugin.class,
			BlowpipeDartsPlugin.class,
			MaggotKingHelperPlugin.class);
		RuneLite.main(args);
	}
}
