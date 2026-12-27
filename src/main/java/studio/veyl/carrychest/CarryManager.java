package studio.veyl.carrychest;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class CarryManager {
    private final VSCarryChest plugin;
    private final Map<UUID, CarryState> carried = new HashMap<>();

    CarryManager(VSCarryChest plugin) { this.plugin = plugin; }
    boolean isCarrying(Player player) { return carried.containsKey(player.getUniqueId()); }

    boolean pickup(Player player, Block block) {
        if (isCarrying(player)) { plugin.send(player, "already-carrying"); return false; }
        BlockState state = block.getState();
        if (!(state instanceof Container container)) return false;
        if (plugin.getConfig().getBoolean("settings.deny-double-chests", true)
                && state instanceof org.bukkit.block.Chest chest
                && chest.getBlockInventory().getSize() > 27) {
            plugin.send(player, "double-chest"); return false;
        }

        ItemStack[] contents = container.getInventory().getContents().clone();
        BlockData data = block.getBlockData().clone();
        Location origin = block.getLocation().clone();
        BlockDisplay display = player.getWorld().spawn(player.getLocation(), BlockDisplay.class, entity -> {
            entity.setBlock(data);
            entity.setBillboard(Display.Billboard.FIXED);
            double scale = plugin.getConfig().getDouble("settings.display-scale", 0.8);
            double x = plugin.getConfig().getDouble("settings.display-offset.x", -0.4);
            double y = plugin.getConfig().getDouble("settings.display-offset.y", 0.0);
            double z = plugin.getConfig().getDouble("settings.display-offset.z", -0.4);
            entity.setTransformation(new Transformation(new Vector3f((float)x,(float)y,(float)z),
                    new org.joml.AxisAngle4f(), new Vector3f((float)scale,(float)scale,(float)scale),
                    new org.joml.AxisAngle4f()));
            entity.setPersistent(false);
        });

        CarryState carry = new CarryState(data, contents, origin, display, player.getWalkSpeed());
        carried.put(player.getUniqueId(), carry);
        container.getInventory().clear();
        block.setType(Material.AIR, false);
        player.setWalkSpeed((float) plugin.getConfig().getDouble("settings.carry-speed", 0.1));
        display.addPassenger(player);
        plugin.send(player, "picked-up".replace("%type%", data.getMaterial().name().toLowerCase().replace('_',' ')));
        return true;
    }

    boolean place(Player player, Block target) {
        CarryState state = carried.get(player.getUniqueId());
        if (state == null) return false;
        Block destination = target.getRelative(0, 1, 0);
        if (plugin.getConfig().getBoolean("settings.placement-requires-air", true)
                && !destination.isEmpty()) {
            plugin.send(player, "no-space"); return false;
        }
        if (!destination.getType().isAir()) { plugin.send(player, "no-space"); return false; }
        return restore(player, destination.getLocation(), false);
    }

    void recover(Player player, boolean notify) {
        CarryState state = carried.get(player.getUniqueId());
        if (state == null) return;
        Location base = player.getLocation().getBlock().getLocation();
        Block destination = findRecoveryBlock(base);
        if (destination != null) restore(player, destination.getLocation(), notify);
        else dropContentsAndContainer(player, state, player.getLocation());
    }

    private Block findRecoveryBlock(Location base) {
        Block start = base.getBlock();
        if (start.isEmpty() || start.isLiquid()) return start;
        int radius = plugin.getConfig().getInt("settings.recovery-search-radius", 3);
        for (int r=1;r<=radius;r++) {
            for (int x=-r;x<=r;x++) for (int y=-r;y<=r;y++) for (int z=-r;z<=r;z++) {
                Block candidate = start.getRelative(x,y,z);
                if (candidate.isEmpty() || candidate.isLiquid()) return candidate;
            }
        }
        return null;
    }

    private boolean restore(Player player, Location location, boolean notify) {
        CarryState state = carried.remove(player.getUniqueId());
        if (state == null) return false;
        state.display.remove();
        Block block = location.getBlock();
        block.setType(state.data.getMaterial(), false);
        block.setBlockData(state.data, false);
        BlockState placed = block.getState();
        if (placed instanceof Container container) {
            Inventory inventory = container.getInventory();
            inventory.setContents(fitContents(state.contents, inventory.getSize()));
            placed.update(true, false);
        } else {
            dropContentsAndContainer(player, state, location);
        }
        restoreSpeed(player, state);
        if (notify) plugin.send(player, "reset");
        return true;
    }

    private ItemStack[] fitContents(ItemStack[] source, int size) {
        ItemStack[] result = new ItemStack[size];
        System.arraycopy(source, 0, result, 0, Math.min(source.length, size));
        return result;
    }

    private void dropContentsAndContainer(Player player, CarryState state, Location location) {
        for (ItemStack item : state.contents) if (item != null && !item.getType().isAir())
            location.getWorld().dropItemNaturally(location, item);
        location.getWorld().dropItemNaturally(location, new ItemStack(state.data.getMaterial()));
        restoreSpeed(player, state);
    }

    private void restoreSpeed(Player player, CarryState state) {
        player.setWalkSpeed(Math.max(-1.0f, Math.min(1.0f, state.oldSpeed)));
    }

    void shutdown() {
        for (Map.Entry<UUID, CarryState> entry : Map.copyOf(carried).entrySet()) {
            CarryState state = entry.getValue();
            state.display.remove();
            Location location = state.origin;
            Block block = location.getBlock();
            if (block.isEmpty()) {
                block.setType(state.data.getMaterial(), false);
                block.setBlockData(state.data, false);
                BlockState placed = block.getState();
                if (placed instanceof Container container)
                    container.getInventory().setContents(fitContents(state.contents, container.getInventory().getSize()));
            } else {
                for (ItemStack item : state.contents) if (item != null && !item.getType().isAir())
                    location.getWorld().dropItemNaturally(location, item);
                location.getWorld().dropItemNaturally(location, new ItemStack(state.data.getMaterial()));
            }
        }
        carried.clear();
    }

    private record CarryState(BlockData data, ItemStack[] contents, Location origin,
                              BlockDisplay display, float oldSpeed) {}
}