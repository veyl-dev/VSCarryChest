package studio.veyl.carrychest;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.inventory.EquipmentSlot;

final class CarryListener implements Listener {
    private final VSCarryChest plugin;
    private final CarryManager manager;
    CarryListener(VSCarryChest plugin, CarryManager manager) { this.plugin=plugin; this.manager=manager; }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=false)
    public void onInteract(PlayerInteractEvent event) {
        Player player=event.getPlayer();
        if (!player.isSneaking() || event.getHand()!=EquipmentSlot.HAND) return;
        if (event.getAction()==Action.LEFT_CLICK_BLOCK && event.getClickedBlock()!=null) {
            Block block=event.getClickedBlock();
            if (!isAllowed(block.getType()) || (plugin.getConfig().getBoolean("settings.require-empty-hand",true)
                    && player.getInventory().getItemInMainHand().getType()!=Material.AIR)) return;
            if (manager.isCarrying(player)) { plugin.send(player,"already-carrying"); return; }
            if (event.isCancelled()) { plugin.send(player,"protected"); return; }
            if (block.getState() instanceof Chest chest && chest.getBlockInventory().getSize()>27
                    && plugin.getConfig().getBoolean("settings.deny-double-chests",true)) {
                plugin.send(player,"double-chest"); return;
            }
            event.setCancelled(true);
            manager.pickup(player,block);
        } else if (event.getAction()==Action.RIGHT_CLICK_BLOCK && manager.isCarrying(player)) {
            if (event.isCancelled()) { plugin.send(player,"place-protected"); return; }
            event.setCancelled(true);
            manager.place(player,event.getClickedBlock());
        }
    }

    private boolean isAllowed(Material material) {
        return (material==Material.CHEST && plugin.getConfig().getBoolean("settings.allow-chest",true))
                || (material==Material.TRAPPED_CHEST && plugin.getConfig().getBoolean("settings.allow-trapped-chest",true))
                || (material==Material.BARREL && plugin.getConfig().getBoolean("settings.allow-barrel",true));
    }

    @EventHandler public void onSprint(PlayerToggleSprintEvent event) {
        if (manager.isCarrying(event.getPlayer()) && plugin.getConfig().getBoolean("settings.prevent-sprinting",true))
            event.setCancelled(true);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) {
        if (plugin.getConfig().getBoolean("settings.recover-on-quit",true)) manager.recover(event.getPlayer(),false);
    }
    @EventHandler public void onDeath(PlayerDeathEvent event) {
        if (plugin.getConfig().getBoolean("settings.recover-on-death",true)) manager.recover(event.getEntity(),false);
    }
    @EventHandler public void onRespawn(PlayerRespawnEvent event) {
        Player player=event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin,()->{
            if (manager.isCarrying(player)) manager.recover(player,false);
        });
    }
}