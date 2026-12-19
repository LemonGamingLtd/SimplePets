package simplepets.brainsynder.listeners;

import io.papermc.lib.PaperLib;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import simplepets.brainsynder.api.event.entity.movment.PetRideEvent;
import simplepets.brainsynder.api.plugin.config.ConfigOption;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A ridden pet is moved by the server, so the rider never sends a move packet and the server never fires a
 * {@link PlayerMoveEvent} (or a VehicleMoveEvent, pets are not vehicles) for them. Protection plugins that keep
 * players out of an area by listening to player movement (PlotSquared denied plots and world border, WorldGuard entry
 * flags, ...) therefore never saw a player who rode a pet in.
 * <p>
 * This fires the missing PlayerMoveEvent for the rider each tick the pet carried them somewhere. If a plugin cancels
 * it, changes the destination or teleports the rider away, the rider is taken off the pet and put back.
 */
public class RideMoveListener implements Listener {
    /** A ride step is only compared with the step of the tick before; anything older is a new ride. */
    private static final long MAX_STEP_GAP_NANOS = 500_000_000L;

    private final Map<UUID, Step> lastStep = new ConcurrentHashMap<>();

    private record Step(Location location, long time) {}

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRide(PetRideEvent event) {
        if (!ConfigOption.PET_TOGGLES_RIDE_PLAYER_MOVE_EVENTS.get()) return;

        Player player = event.getEntity().getPetUser().getPlayer();
        if (player == null) return;

        UUID uuid = player.getUniqueId();
        long now = System.nanoTime();
        Location to = player.getLocation();
        Step previous = lastStep.put(uuid, new Step(to, now));

        if (previous == null || (now - previous.time()) > MAX_STEP_GAP_NANOS) return;
        Location from = previous.location();
        if (from.getWorld() != to.getWorld()) return;
        if (samePosition(from, to)) return;

        PlayerMoveEvent move = new PlayerMoveEvent(player, from.clone(), to.clone());
        Bukkit.getPluginManager().callEvent(move);

        // A plugin already moved the rider somewhere else (teleporting takes them off the pet)
        if (!player.isInsideVehicle()) {
            lastStep.remove(uuid);
            event.setCancelled(true);
            return;
        }

        Location target = move.getTo();
        if (!move.isCancelled() && (target != null) && samePosition(target, to)) return;

        // The move was refused but the rider is still on the pet: take them off and put them back
        Location back = (move.isCancelled() || (target == null)) ? from : target;
        lastStep.remove(uuid);
        event.setCancelled(true);
        player.leaveVehicle();
        PaperLib.teleportAsync(player, back);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastStep.remove(event.getPlayer().getUniqueId());
    }

    private static boolean samePosition(Location a, Location b) {
        return (a.getWorld() == b.getWorld()) && (a.getX() == b.getX()) && (a.getY() == b.getY()) && (a.getZ() == b.getZ());
    }
}
