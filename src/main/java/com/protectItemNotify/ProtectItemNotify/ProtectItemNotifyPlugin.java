package com.protectItemNotify.ProtectItemNotify;

import com.google.inject.Provides;
import javax.inject.Inject;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.WorldType;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

import java.util.*;

@Slf4j
@PluginDescriptor(
	name = "Protect Item Notify"
)
public class ProtectItemNotifyPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ProtectItemNotifyOverlay protectItemNotifyOverlay;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ProtectItemNotifyConfig config;

	@Getter
    private boolean protectItemOn = true;

	@Getter
	private boolean showIcon = false;

	@Override
	protected void startUp() {
		protectItemOn = true;
		showIcon = false;
		overlayManager.add(protectItemNotifyOverlay);
	}

	@Override
	protected void shutDown() {
		overlayManager.remove(protectItemNotifyOverlay);
	}

	@SuppressWarnings("unused")
	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		if (event.getGameState() != GameState.LOGGED_IN) {
			protectItemOn = true;
			showIcon = false;
		}
	}

	@SuppressWarnings("unused")
    @Subscribe
	public void onGameTick(GameTick event) {
		if (client.getGameState() != GameState.LOGGED_IN) {
			return;
		}
		this.protectItemOn = client.getVarbitValue(VarbitID.PRAYER_PROTECTITEM) == 1
				|| client.getVarbitValue(VarbitID.PRAYER_PROTECT_ITEM_R) == 1;
		this.showIcon = showIcon();
	}

	@Provides
	ProtectItemNotifyConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(ProtectItemNotifyConfig.class);
	}

	private boolean showIcon() {
		if (!config.showPvpOnly() && !protectItemOn) {
			return true;
		}
		EnumSet<WorldType> worldType = client.getWorldType();
		if (worldType.contains(WorldType.HIGH_RISK) && config.hideOnHighRisk()) {
			return false;
		}
		return isInPVP(worldType) && !protectItemOn;
	}

	private boolean isInPVP(EnumSet<WorldType> worldType) {
		if (worldType.contains(WorldType.DEADMAN)
				|| worldType.contains(WorldType.SEASONAL)
				|| worldType.contains(WorldType.TOURNAMENT_WORLD)
				|| worldType.contains(WorldType.PVP_ARENA)) {
			// dmm = can't protect
			// leagues = safe pvp
			// pvp arena = safe
			return false;
		}
		if (worldType.contains(WorldType.PVP) || worldType.contains(WorldType.HIGH_RISK)) {
			// pvp worlds = only outside safe area
			return client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
		}
		return client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1;
	}

	protected Client getClient() {
		return client;
	}
}
