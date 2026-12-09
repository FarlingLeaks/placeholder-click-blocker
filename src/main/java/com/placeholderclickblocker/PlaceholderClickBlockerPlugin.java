package com.placeholderclickblocker;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Placeholder Click Blocker",
	description = "Stops accidental clicks on bank placeholders",
	tags = {"bank", "placeholder", "misclick", "click", "block", "menu"}
)
public class PlaceholderClickBlockerPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private PlaceholderClickBlockerConfig config;

	/**
	 * True while the right-click menu is open, so clicks chosen from the menu are let through.
	 */
	private boolean menuOpened;

	@Override
	protected void shutDown()
	{
		menuOpened = false;
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		menuOpened = true;
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (!client.isMenuOpen())
		{
			menuOpened = false;
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!config.hideOptions() || allowedByShift())
		{
			return;
		}

		final MenuEntry entry = event.getMenuEntry();
		if (isPlaceholderEntry(entry))
		{
			client.getMenu().removeMenuEntry(entry);
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		final boolean fromMenu = menuOpened;
		menuOpened = false;

		if (fromMenu || allowedByShift())
		{
			return;
		}

		if (isPlaceholderEntry(event.getMenuEntry()))
		{
			// Left-click on a placeholder: do nothing
			event.consume();
		}
	}

	private boolean allowedByShift()
	{
		// The client's own key state, which is also cleared when the window loses focus
		return config.disableWithShift() && client.isKeyPressed(KeyCode.KC_SHIFT);
	}

	private boolean isPlaceholderEntry(MenuEntry entry)
	{
		if (entry == null || entry.getParam1() != InterfaceID.Bankmain.ITEMS)
		{
			return false;
		}

		// The item in the clicked bank slot, from the slot widget or else from the menu entry
		final Widget widget = entry.getWidget();
		final int itemId = widget != null && widget.getItemId() > 0 ? widget.getItemId() : entry.getItemId();
		if (itemId <= 0)
		{
			return false;
		}

		final ItemComposition composition = client.getItemDefinition(itemId);
		return composition.getPlaceholderTemplateId() != -1;
	}

	@Provides
	PlaceholderClickBlockerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PlaceholderClickBlockerConfig.class);
	}
}
