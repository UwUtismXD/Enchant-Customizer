package com.uwutismxd.enchantcustomizer.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** One page of the right side of {@link EnchantScreen}. */
interface Tab {
	/** Adds this tab's widgets below the enchantment's name. */
	void init(int x, int y, int width, int bottom);

	/** The selected enchantment or its values changed. */
	void refresh();

	/** Something changed; update what can be clicked. */
	void updateState();

	void draw(GuiGraphicsExtractor graphics);

	boolean canReset();

	void reset();

	boolean canResetAll();

	void resetAll();

	/** False while something typed can't be saved. */
	boolean isValid();
}
