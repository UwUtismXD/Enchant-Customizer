package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.uwutismxd.enchantcustomizer.InfuserTable;
import com.uwutismxd.enchantcustomizer.Overrides;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.Enchantment;

/** Max level, conflicts, and which infusers offer the enchantment. */
final class RulesTab implements Tab {
	static final boolean HAS_INFUSER = FabricLoader.getInstance().isModLoaded(InfuserTable.MOD_ID);

	private final EnchantScreen screen;
	private final Draft draft;
	private final Map<InfuserTable, Button> infuserButtons = new EnumMap<>(InfuserTable.class);

	private String conflictSearch = "";
	private int conflictCount;
	private boolean levelValid = true;

	private int x;
	private int y;
	private int conflictsY;
	private ConflictList conflictList;
	private EditBox levelBox;
	private Button minusButton;
	private Button plusButton;
	private Button allowAllButton;

	RulesTab(EnchantScreen screen) {
		this.screen = screen;
		this.draft = screen.rules;
	}

	@Override
	public void init(int x, int y, int width, int bottom) {
		int right = x + width;
		this.x = x;
		this.y = y;
		Tooltip stepHint = Tooltip.create(Component.translatable("enchant-customizer.max_level.step"));

		this.minusButton = this.screen.add(Button.builder(Component.literal("-"), button -> this.changeLevel(-1))
				.bounds(right - 72, y + 2, 16, 16).tooltip(stepHint).build());
		this.levelBox = this.screen.add(new EditBox(this.font(), right - 54, y + 2, 36, 16, Component.translatable("enchant-customizer.max_level")));
		this.levelBox.setMaxLength(3);
		this.levelBox.setCentered(true);
		this.levelBox.setEditable(this.screen.canEditRules());
		this.levelBox.setResponder(this::levelTyped);
		this.plusButton = this.screen.add(Button.builder(Component.literal("+"), button -> this.changeLevel(1))
				.bounds(right - 16, y + 2, 16, 16).tooltip(stepHint).build());

		this.conflictsY = y + 24;

		if (HAS_INFUSER) {
			int buttonWidth = (width - 4) / 2;
			this.infuserButtons.put(InfuserTable.NORMAL, this.screen.add(this.infuserButton(InfuserTable.NORMAL, x, buttonWidth)));
			this.infuserButtons.put(InfuserTable.ADVANCED, this.screen.add(this.infuserButton(InfuserTable.ADVANCED, right - buttonWidth, buttonWidth)));
			this.conflictsY += 20;
		}

		this.allowAllButton = this.screen.add(Button.builder(Component.translatable("enchant-customizer.allow_all"), button -> {
			for (Holder.Reference<Enchantment> other : this.screen.enchantments) {
				if (other != this.screen.selected) {
					this.draft.setConflict(this.screen.selected, other, false);
				}
			}

			this.screen.updateState();
		}).bounds(right - 56, this.conflictsY, 56, 16).build());

		EditBox searchBox = this.screen.add(this.screen.searchBox(x, this.conflictsY + 20, width, this.conflictSearch));
		int listY = this.conflictsY + 42;
		this.conflictList = this.screen.add(new ConflictList(width, bottom - listY, listY));
		this.conflictList.setX(x);
		searchBox.setResponder(text -> {
			this.conflictSearch = text;
			this.conflictList.refill();
		});
	}

	private Font font() {
		return this.screen.getFont();
	}

	private Button infuserButton(InfuserTable table, int x, int width) {
		return Button.builder(Component.empty(), button -> {
			boolean shown = !this.draft.shown(this.screen.selected, table);

			if (Minecraft.getInstance().hasShiftDown()) {
				this.screen.listed().forEach(enchantment -> this.draft.setShown(enchantment, table, shown));
			}

			this.draft.setShown(this.screen.selected, table, shown);
			this.screen.updateState();
		}).bounds(x, this.y + 24, width, 16).build();
	}

	static Component infuserState(Draft draft, Holder.Reference<Enchantment> enchantment, InfuserTable table) {
		return Component.translatable(
				table == InfuserTable.NORMAL ? "enchant-customizer.infuser" : "enchant-customizer.advanced_infuser",
				shownText(draft.shown(enchantment, table)));
	}

	private static Component shownText(boolean shown) {
		return Component.translatable(shown ? "enchant-customizer.shown" : "enchant-customizer.hidden");
	}

	@Override
	public void refresh() {
		Holder.Reference<Enchantment> selected = this.screen.selected;
		this.levelBox.setValue(selected == null ? "" : Integer.toString(this.draft.maxLevel(selected)));
		this.conflictList.refill();
	}

	@Override
	public void updateState() {
		Holder.Reference<Enchantment> selected = this.screen.selected;
		boolean editable = this.screen.canEditRules() && selected != null;
		int level = editable ? this.draft.maxLevel(selected) : 0;
		this.conflictCount = selected == null ? 0 : (int) this.screen.enchantments.stream()
				.filter(other -> other != selected && this.draft.conflict(selected, other)).count();
		this.minusButton.active = editable && level > 1;
		this.plusButton.active = editable && level < Overrides.LEVEL_LIMIT;
		this.allowAllButton.active = editable && this.conflictCount > 0;

		if (selected == null) {
			return;
		}

		this.infuserButtons.forEach((table, button) -> {
			Component state = infuserState(this.draft, selected, table);
			button.active = editable;
			button.setMessage(this.draft.isShownChanged(selected, table) ? state.copy().withColor(EnchantRows.CHANGED) : state);
			button.setTooltip(Tooltip.create(Component.translatable("enchant-customizer.infuser.tooltip",
					Component.translatable(table == InfuserTable.NORMAL
							? "block.enchantinginfuser.enchanting_infuser" : "block.enchantinginfuser.advanced_enchanting_infuser"),
					shownText(Draft.defaultShown(selected, table)))));
		});
	}

	@Override
	public boolean canReset() {
		return this.screen.canEditRules() && this.draft.isChanged(this.screen.selected);
	}

	@Override
	public void reset() {
		this.draft.reset(this.screen.selected);
	}

	@Override
	public boolean canResetAll() {
		return this.screen.canEditRules() && this.draft.hasAnyOverrides();
	}

	@Override
	public void resetAll() {
		this.draft.resetAll();
	}

	@Override
	public boolean isValid() {
		return this.levelValid;
	}

	private void changeLevel(int direction) {
		int step = Minecraft.getInstance().hasShiftDown() ? 10 : 1;
		int level = Mth.clamp(this.draft.maxLevel(this.screen.selected) + direction * step, 1, Overrides.LEVEL_LIMIT);
		this.levelBox.setValue(Integer.toString(level));
	}

	private void levelTyped(String text) {
		Holder.Reference<Enchantment> selected = this.screen.selected;
		int level = text.matches("[0-9]{1,3}") ? Integer.parseInt(text) : 0;
		this.levelValid = selected == null || level >= 1 && level <= Overrides.LEVEL_LIMIT;
		this.levelBox.setTextColor(this.levelValid ? EnchantRows.WHITE : EnchantRows.RED);
		this.levelBox.setTooltip(this.levelValid ? null
				: Tooltip.create(Component.translatable("enchant-customizer.max_level.range", Overrides.LEVEL_LIMIT)));

		if (this.levelValid && selected != null) {
			this.draft.setMaxLevel(selected, level);
		}

		this.screen.updateState();
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics) {
		int defaultLevel = Draft.defaultMaxLevel(this.screen.selected);
		boolean changed = this.draft.maxLevel(this.screen.selected) != defaultLevel;
		graphics.text(this.font(), Component.translatable("enchant-customizer.max_level"), this.x, this.y + 2, changed ? EnchantRows.CHANGED : EnchantRows.WHITE);
		graphics.text(this.font(), Component.translatable("enchant-customizer.max_level.default", defaultLevel), this.x, this.y + 12, EnchantRows.GRAY);
		graphics.text(this.font(), Component.translatable("enchant-customizer.conflicts.count", this.conflictCount), this.x, this.conflictsY + 4, EnchantRows.WHITE);
	}

	private class ConflictList extends EnchantRows.SideList<ConflictRow> {
		ConflictList(int width, int height, int y) {
			super(width, height, y);
		}

		/** Current conflicts go first. The order is only worked out here, so rows don't jump when clicked. */
		void refill() {
			Holder.Reference<Enchantment> selected = RulesTab.this.screen.selected;
			List<ConflictRow> conflicting = new ArrayList<>();
			List<ConflictRow> allowed = new ArrayList<>();

			if (selected != null) {
				for (Holder.Reference<Enchantment> other : RulesTab.this.screen.enchantments) {
					if (other != selected && EnchantRows.matches(other, RulesTab.this.conflictSearch)) {
						(RulesTab.this.draft.conflict(selected, other) ? conflicting : allowed).add(new ConflictRow(other));
					}
				}
			}

			conflicting.addAll(allowed);
			this.replaceEntries(conflicting);
			this.setScrollAmount(0);
		}

		@Override
		protected boolean entriesCanBeSelected() {
			return this.minecraft.getLastInputType().isKeyboard();
		}
	}

	private class ConflictRow extends EnchantRows.Row<ConflictRow> {
		ConflictRow(Holder.Reference<Enchantment> enchantment) {
			super(RulesTab.this.font(), enchantment);
		}

		private boolean conflicts() {
			return RulesTab.this.draft.conflict(RulesTab.this.screen.selected, this.enchantment);
		}

		private Component state() {
			return Component.translatable(this.conflicts() ? "enchant-customizer.conflict.yes" : "enchant-customizer.conflict.no");
		}

		private void toggle() {
			if (RulesTab.this.screen.canEditRules()) {
				RulesTab.this.draft.setConflict(RulesTab.this.screen.selected, this.enchantment, !this.conflicts());
				RulesTab.this.screen.updateState();
				Button.playButtonClickSound(Minecraft.getInstance().getSoundManager());
			}
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			if (event.button() == 0) {
				this.toggle();
			}

			return true;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.isSelection()) {
				this.toggle();
				return true;
			}

			return false;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			Holder.Reference<Enchantment> selected = RulesTab.this.screen.selected;
			this.draw(graphics, hovered, this.state().getString(), this.conflicts() ? EnchantRows.RED : EnchantRows.GREEN,
					RulesTab.this.draft.isConflictChanged(selected, this.enchantment) ? EnchantRows.CHANGED : EnchantRows.WHITE, Style.EMPTY);

			if (hovered) {
				this.tooltip(graphics, mouseX, mouseY, List.of(Component.translatable(Draft.defaultConflict(selected, this.enchantment)
						? "enchant-customizer.conflict.default_yes" : "enchant-customizer.conflict.default_no")));
			}
		}

		@Override
		public Component getNarration() {
			return CommonComponents.joinForNarration(this.enchantment.value().description(), this.state());
		}
	}
}
