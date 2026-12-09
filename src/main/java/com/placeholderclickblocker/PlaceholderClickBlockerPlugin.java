package com.placeholderclickblocker;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Placeholder Click Blocker",
	description = "Stops accidental clicks on bank placeholders and keeps 'Always set placeholders' on",
	tags = {"bank", "placeholder", "misclick", "click", "block", "menu", "lock"}
)
public class PlaceholderClickBlockerPlugin extends Plugin
{
	/**
	 * Menu target of the placeholders button in the bank.
	 */
	private static final String PLACEHOLDERS_BUTTON = "Always set placeholders";

	private static final String LOCKED_MESSAGE = "The placeholders button is locked by Placeholder Click Blocker.";

	/**
	 * Game ticks to wait for the server to switch placeholders on after a click on the button.
	 */
	private static final int SWITCH_ON_TICKS = 5;

	@Inject
	private Client client;

	@Inject
	private PlaceholderClickBlockerConfig config;

	/**
	 * True while the right-click menu is open, so clicks chosen from the menu are let through.
	 */
	private boolean menuOpened;

	/**
	 * Game tick of the last click let through to switch placeholders on, or -1.
	 */
	private int switchOnTick = -1;

	@Override
	protected void shutDown()
	{
		menuOpened = false;
		switchOnTick = -1;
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

		final MenuEntry entry = event.getMenuEntry();
		if (config.lockPlaceholders() && isPlaceholdersButton(entry))
		{
			if (placeholdersLocked())
			{
				// Always set placeholders is on: the button does nothing, whether left-clicked or chosen from the menu
				event.consume();
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", LOCKED_MESSAGE, null);
			}
			else
			{
				// Placeholders are off and this click switches them on.
				// Further clicks are blocked until the server has done it, so a double-click can't switch them off again.
				switchOnTick = client.getTickCount();
			}
			return;
		}

		if (fromMenu || allowedByShift())
		{
			return;
		}

		if (isPlaceholderEntry(entry))
		{
			// Left-click on a placeholder: do nothing
			event.consume();
		}
	}

	private boolean placeholdersLocked()
	{
		if (client.getVarbitValue(VarbitID.BANK_LEAVEPLACEHOLDERS) == 1)
		{
			switchOnTick = -1;
			return true;
		}

		if (switchOnTick == -1)
		{
			return false;
		}

		final int elapsed = client.getTickCount() - switchOnTick;
		return elapsed >= 0 && elapsed < SWITCH_ON_TICKS;
	}

	private boolean isPlaceholdersButton(MenuEntry entry)
	{
		if (entry == null || WidgetUtil.componentToInterface(entry.getParam1()) != InterfaceID.BANKMAIN)
		{
			return false;
		}

		final String target = entry.getTarget();
		return entry.getParam1() == InterfaceID.Bankmain.PLACEHOLDER
			|| (target != null && target.contains(PLACEHOLDERS_BUTTON));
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
