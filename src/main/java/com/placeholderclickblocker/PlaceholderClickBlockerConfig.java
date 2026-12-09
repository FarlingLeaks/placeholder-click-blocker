package com.placeholderclickblocker;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(PlaceholderClickBlockerConfig.GROUP)
public interface PlaceholderClickBlockerConfig extends Config
{
	String GROUP = "placeholderclickblocker";

	@ConfigItem(
		keyName = "lockPlaceholders",
		name = "Lock the placeholders button",
		description = "While 'Always set placeholders' is on, the placeholders button in the bank does nothing, so it stays on.<br>"
			+ "While it is off, the button works so you can switch it on.",
		position = 0
	)
	default boolean lockPlaceholders()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideOptions",
		name = "Hide right-click options",
		description = "Also remove the placeholder's options (Release, Examine, etc.) from the right-click menu.<br>"
			+ "When off, left-clicking a placeholder does nothing, but its options are still in the right-click menu.",
		position = 1
	)
	default boolean hideOptions()
	{
		return false;
	}

	@ConfigItem(
		keyName = "disableWithShift",
		name = "Allow clicks while holding Shift",
		description = "Placeholders work normally while Shift is held down. The placeholders button stays locked.",
		position = 2
	)
	default boolean disableWithShift()
	{
		return true;
	}
}
