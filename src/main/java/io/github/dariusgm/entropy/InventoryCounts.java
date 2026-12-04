package io.github.dariusgm.entropy;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Reads the stack counts of selected items from a player's inventory. */
final class InventoryCounts {

	private InventoryCounts() {
	}

	static Map<String, Integer> of(ServerPlayer player, Set<String> itemIds) {
		Map<String, Integer> counts = new HashMap<>();
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			if (itemIds.contains(id)) {
				counts.merge(id, stack.getCount(), Integer::sum);
			}
		}
		return counts;
	}
}
