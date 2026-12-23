package com.uwutismxd.enchantcustomizer.client;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uwutismxd.enchantcustomizer.EnchantPair;
import com.uwutismxd.enchantcustomizer.InfuserTable;
import com.uwutismxd.enchantcustomizer.Overrides;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** Unsaved edits. Values equal to the enchantment's default aren't stored, so resetting leaves nothing behind. */
final class Draft {
	private final Overrides base;
	private final Map<Identifier, Integer> maxLevels;
	private final Map<EnchantPair, Boolean> conflicts;
	private final Map<InfuserTable, Map<Identifier, Boolean>> infusers = new EnumMap<>(InfuserTable.class);

	Draft(Overrides base) {
		this.base = base;
		this.maxLevels = new HashMap<>(base.maxLevels());
		this.conflicts = new HashMap<>(base.conflicts());

		for (InfuserTable table : InfuserTable.values()) {
			this.infusers.put(table, new HashMap<>(base.shownIn(table)));
		}
	}

	static int defaultMaxLevel(Holder<Enchantment> enchantment) {
		return enchantment.value().definition().maxLevel();
	}

	static boolean defaultConflict(Holder<Enchantment> a, Holder<Enchantment> b) {
		return a.value().exclusiveSet().contains(b) || b.value().exclusiveSet().contains(a);
	}

	int maxLevel(Holder.Reference<Enchantment> enchantment) {
		return maxLevels.getOrDefault(id(enchantment), defaultMaxLevel(enchantment));
	}

	void setMaxLevel(Holder.Reference<Enchantment> enchantment, int level) {
		if (level == defaultMaxLevel(enchantment)) {
			maxLevels.remove(id(enchantment));
		} else {
			maxLevels.put(id(enchantment), level);
		}
	}

	boolean conflict(Holder.Reference<Enchantment> a, Holder.Reference<Enchantment> b) {
		Boolean override = conflicts.get(pair(a, b));
		return override != null ? override : defaultConflict(a, b);
	}

	void setConflict(Holder.Reference<Enchantment> a, Holder.Reference<Enchantment> b, boolean conflict) {
		if (conflict == defaultConflict(a, b)) {
			conflicts.remove(pair(a, b));
		} else {
			conflicts.put(pair(a, b), conflict);
		}
	}

	boolean isConflictChanged(Holder.Reference<Enchantment> a, Holder.Reference<Enchantment> b) {
		return conflicts.containsKey(pair(a, b));
	}

	static boolean defaultShown(Holder<Enchantment> enchantment, InfuserTable table) {
		return enchantment.is(table.tag());
	}

	boolean shown(Holder.Reference<Enchantment> enchantment, InfuserTable table) {
		return infusers.get(table).getOrDefault(id(enchantment), defaultShown(enchantment, table));
	}

	void setShown(Holder.Reference<Enchantment> enchantment, InfuserTable table, boolean shown) {
		if (shown == defaultShown(enchantment, table)) {
			infusers.get(table).remove(id(enchantment));
		} else {
			infusers.get(table).put(id(enchantment), shown);
		}
	}

	boolean isShownChanged(Holder.Reference<Enchantment> enchantment, InfuserTable table) {
		return infusers.get(table).containsKey(id(enchantment));
	}

	boolean isChanged(Holder.Reference<Enchantment> enchantment) {
		Identifier id = id(enchantment);
		return maxLevels.containsKey(id)
				|| infusers.values().stream().anyMatch(shown -> shown.containsKey(id))
				|| conflicts.keySet().stream().anyMatch(pair -> pair.first().equals(id) || pair.second().equals(id));
	}

	void reset(Holder.Reference<Enchantment> enchantment) {
		Identifier id = id(enchantment);
		maxLevels.remove(id);
		infusers.values().forEach(shown -> shown.remove(id));
		conflicts.keySet().removeIf(pair -> pair.first().equals(id) || pair.second().equals(id));
	}

	void resetAll() {
		maxLevels.clear();
		conflicts.clear();
		infusers.values().forEach(Map::clear);
	}

	boolean hasAnyOverrides() {
		return !toOverrides().equals(Overrides.EMPTY);
	}

	boolean isDirty() {
		return !toOverrides().equals(base);
	}

	/** Puts only what was edited here on top of the latest settings, so two admins don't undo each other. */
	Overrides mergeInto(Overrides latest) {
		return new Overrides(
				merge(base.maxLevels(), maxLevels, latest.maxLevels()),
				merge(base.conflicts(), conflicts, latest.conflicts()),
				merge(base.infuser(), infusers.get(InfuserTable.NORMAL), latest.infuser()),
				merge(base.advancedInfuser(), infusers.get(InfuserTable.ADVANCED), latest.advancedInfuser()));
	}

	private Overrides toOverrides() {
		return new Overrides(maxLevels, conflicts, infusers.get(InfuserTable.NORMAL), infusers.get(InfuserTable.ADVANCED));
	}

	private static <K, V> Map<K, V> merge(Map<K, V> base, Map<K, V> edited, Map<K, V> latest) {
		Map<K, V> result = new HashMap<>(latest);
		Set<K> keys = new HashSet<>(base.keySet());
		keys.addAll(edited.keySet());

		for (K key : keys) {
			V value = edited.get(key);

			if (Objects.equals(base.get(key), value)) {
				continue;
			}

			if (value == null) {
				result.remove(key);
			} else {
				result.put(key, value);
			}
		}

		return result;
	}

	private static Identifier id(Holder.Reference<Enchantment> enchantment) {
		return enchantment.key().identifier();
	}

	private static EnchantPair pair(Holder.Reference<Enchantment> a, Holder.Reference<Enchantment> b) {
		return new EnchantPair(id(a), id(b));
	}
}
