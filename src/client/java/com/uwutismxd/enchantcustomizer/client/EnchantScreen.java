package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.uwutismxd.enchantcustomizer.InfuserTable;
import com.uwutismxd.enchantcustomizer.client.EnchantCustomizerClient.RulesAccess;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/** Enchantments on the left; the selected one's rules (max level, conflicts) or look (colour, description) on the right. */
public class EnchantScreen extends Screen {
	private static boolean lastTabWasLook;

	final List<Holder.Reference<Enchantment>> enchantments;
	final Draft rules = new Draft(EnchantCustomizerClient.current());
	final LookDraft look = new LookDraft();
	final RulesAccess access;

	private final Tab rulesTab = new RulesTab(this);
	private final Tab lookTab = new LookTab(this);
	private Tab tab;

	Holder.@Nullable Reference<Enchantment> selected;
	private String search = "";
	private boolean confirmingResetAll;

	private int left;
	private int rightX;
	private int rightWidth;
	private EnchantList enchantList;
	private Button resetButton;
	private Button resetAllButton;
	private Button saveButton;

	public EnchantScreen(RegistryAccess registries, RulesAccess access) {
		super(Component.translatable("enchant-customizer.title"));
		this.access = access;
		this.tab = lastTabWasLook ? this.lookTab : this.rulesTab;
		this.enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
				.sorted(Comparator.comparing((Holder.Reference<Enchantment> e) -> EnchantRows.name(e).toLowerCase(Locale.ROOT)).thenComparing(EnchantRows::id))
				.toList();
		this.selected = this.enchantments.isEmpty() ? null : this.enchantments.getFirst();
	}

	@Override
	protected void init() {
		int contentWidth = Math.min(this.width - 16, 500);
		int leftWidth = contentWidth * 42 / 100;
		int listBottom = this.height - 34;
		this.left = (this.width - contentWidth) / 2;
		this.rightX = this.left + leftWidth + 10;
		this.rightWidth = this.left + contentWidth - this.rightX;
		int rightEdge = this.rightX + this.rightWidth;

		EditBox searchBox = this.addRenderableWidget(this.searchBox(this.left, 24, leftWidth, this.search));
		this.enchantList = this.addRenderableWidget(new EnchantList(leftWidth, listBottom - 46, 46));
		this.enchantList.setX(this.left);
		searchBox.setResponder(text -> {
			this.search = text;
			this.enchantList.refill();
		});

		int tabWidth = (this.rightWidth - 4) / 2;
		Button rulesButton = this.addTabButton(this.rulesTab,
				this.access == RulesAccess.ALLOWED ? "enchant-customizer.tab.rules" : "enchant-customizer.tab.rules.locked", this.rightX, tabWidth);
		rulesButton.setTooltip(Tooltip.create(Component.translatable(switch (this.access) {
			case ALLOWED -> "enchant-customizer.tab.rules.tooltip";
			case NOT_OPERATOR -> "enchant-customizer.tab.rules.not_operator";
			case NOT_ON_SERVER -> "enchant-customizer.tab.rules.not_on_server";
		})));
		this.addTabButton(this.lookTab, "enchant-customizer.tab.look", rightEdge - tabWidth, tabWidth)
				.setTooltip(Tooltip.create(Component.translatable("enchant-customizer.tab.look.tooltip")));

		this.resetButton = this.addRenderableWidget(Button.builder(Component.translatable("enchant-customizer.reset"), button -> {
			this.tab.reset();
			this.refresh();
		}).bounds(rightEdge - 40, 24, 40, 16).build());

		int buttonWidth = Math.min(100, (contentWidth - 8) / 3);
		int buttonY = this.height - 26;
		this.resetAllButton = this.addRenderableWidget(Button.builder(Component.empty(), button -> {
			if (!this.confirmingResetAll) {
				this.confirmingResetAll = true;
				button.setMessage(Component.translatable("enchant-customizer.reset_all.confirm").withStyle(ChatFormatting.RED));
				return;
			}

			this.tab.resetAll();
			this.refresh();
		}).bounds(this.left, buttonY, buttonWidth, 20)
				.tooltip(Tooltip.create(Component.translatable("enchant-customizer.reset_all.tooltip"))).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose())
				.bounds(rightEdge - buttonWidth * 2 - 4, buttonY, buttonWidth, 20).build());
		this.saveButton = this.addRenderableWidget(Button.builder(Component.translatable("enchant-customizer.save"), button -> this.save())
				.bounds(rightEdge - buttonWidth, buttonY, buttonWidth, 20).build());

		this.tab.init(this.rightX, 46, this.rightWidth, listBottom);
		this.enchantList.refill();
		this.refresh();
		this.setInitialFocus(searchBox);
	}

	private Button addTabButton(Tab target, String name, int x, int width) {
		Button button = this.addRenderableWidget(Button.builder(Component.translatable(name), b -> {
			this.tab = target;
			lastTabWasLook = target == this.lookTab;
			this.rebuildWidgets();
		}).bounds(x, 4, width, 16).build());
		button.active = this.tab != target;
		return button;
	}

	/** Lets the tabs add widgets. */
	<T extends GuiEventListener & Renderable & NarratableEntry> T add(T widget) {
		return this.addRenderableWidget(widget);
	}

	EditBox searchBox(int x, int y, int width, String text) {
		Component hint = Component.translatable("enchant-customizer.search");
		EditBox box = new EditBox(this.font, x, y, width, 16, hint);
		box.setHint(hint.copy().withStyle(EditBox.SEARCH_HINT_STYLE));
		box.setValue(text);
		return box;
	}

	/** Enchantments that match the search on the left. */
	List<Holder.Reference<Enchantment>> listed() {
		return this.enchantList.children().stream().map(row -> row.enchantment).toList();
	}

	boolean canEditRules() {
		return this.access == RulesAccess.ALLOWED;
	}

	private void select(Holder.Reference<Enchantment> enchantment) {
		if (this.selected != enchantment) {
			this.selected = enchantment;
			this.refresh();
		}
	}

	private void refresh() {
		this.tab.refresh();
		this.updateState();
	}

	void updateState() {
		this.tab.updateState();
		this.resetButton.active = this.selected != null && this.tab.canReset();
		this.resetAllButton.active = this.tab.canResetAll();
		this.saveButton.active = this.tab.isValid() && this.isDirty();
		this.confirmingResetAll = false;
		this.resetAllButton.setMessage(Component.translatable("enchant-customizer.reset_all"));
	}

	private boolean isDirty() {
		return this.look.isDirty() || this.canEditRules() && this.rules.isDirty();
	}

	private void save() {
		if (this.look.isDirty()) {
			LookSettings.save(this.look.toSettings());
		}

		if (this.canEditRules() && this.rules.isDirty()) {
			EnchantCustomizerClient.save(this.rules.mergeInto(EnchantCustomizerClient.current()));
		}

		this.minecraft.setScreen(null);
	}

	@Override
	public void onClose() {
		if (!this.isDirty()) {
			super.onClose();
			return;
		}

		this.minecraft.setScreen(new ConfirmScreen(
				discard -> this.minecraft.setScreen(discard ? null : this),
				Component.translatable("enchant-customizer.discard"),
				CommonComponents.EMPTY,
				Component.translatable("enchant-customizer.discard.yes"),
				Component.translatable("enchant-customizer.discard.no")));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.text(this.font, this.title, this.left, 9, EnchantRows.WHITE);

		if (this.selected != null) {
			int width = this.rightWidth - 46;
			graphics.text(this.font, EnchantRows.styledName(this.font, EnchantRows.name(this.selected), this.look.style(this.selected), width),
					this.rightX, 24, EnchantRows.WHITE);
			graphics.text(this.font, EnchantRows.fit(this.font, EnchantRows.id(this.selected).toString(), width), this.rightX, 35, EnchantRows.GRAY);
			this.tab.draw(graphics);
		}
	}

	private class EnchantList extends EnchantRows.SideList<EnchantRow> {
		EnchantList(int width, int height, int y) {
			super(width, height, y);
		}

		void refill() {
			this.replaceEntries(EnchantScreen.this.enchantments.stream()
					.filter(enchantment -> EnchantRows.matches(enchantment, EnchantScreen.this.search))
					.map(EnchantRow::new)
					.toList());
			this.refreshScrollAmount();
			this.children().stream()
					.filter(row -> row.enchantment == EnchantScreen.this.selected)
					.findFirst()
					.ifPresent(this::setSelected);
		}

		@Override
		public void setSelected(@Nullable EnchantRow row) {
			super.setSelected(row);

			if (row != null) {
				EnchantScreen.this.select(row.enchantment);
			}
		}
	}

	private class EnchantRow extends EnchantRows.Row<EnchantRow> {
		EnchantRow(Holder.Reference<Enchantment> enchantment) {
			super(EnchantScreen.this.font, enchantment);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			Draft rules = EnchantScreen.this.rules;
			int level = rules.maxLevel(this.enchantment);
			int defaultLevel = Draft.defaultMaxLevel(this.enchantment);
			this.draw(graphics, hovered, Integer.toString(level), level == defaultLevel ? EnchantRows.GRAY : EnchantRows.CHANGED,
					rules.isChanged(this.enchantment) ? EnchantRows.CHANGED : EnchantRows.WHITE, EnchantScreen.this.look.style(this.enchantment));

			if (hovered) {
				List<Component> details = new ArrayList<>();
				details.add(Component.translatable("enchant-customizer.max_level.default", defaultLevel));

				if (RulesTab.HAS_INFUSER) {
					details.add(RulesTab.infuserState(rules, this.enchantment, InfuserTable.NORMAL));
					details.add(RulesTab.infuserState(rules, this.enchantment, InfuserTable.ADVANCED));
				}

				this.tooltip(graphics, mouseX, mouseY, details);
			}
		}

		@Override
		public Component getNarration() {
			return this.enchantment.value().description();
		}
	}
}
