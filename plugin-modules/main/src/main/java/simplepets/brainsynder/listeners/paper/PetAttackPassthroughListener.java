package simplepets.brainsynder.listeners.paper;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.util.RayTraceResult;
import simplepets.brainsynder.api.plugin.SimplePets;

/**
 * Pets can never be damaged, but their (often large) hitboxes still catch melee swings. A player standing
 * inside a big pet could not be hit in PvP because every swing landed on the pet. When a player swings at
 * a pet, cancel that swing before vanilla spends the attack cooldown on it and re-aim it at whatever the
 * player was looking at behind the pet(s), so the hit goes through as a normal vanilla attack (PvP flags,
 * knockback, crits and enchants all still apply via the usual events).
 *
 * Paper-only (PrePlayerAttackEntityEvent); only registered when that event exists.
 */
public class PetAttackPassthroughListener implements Listener {
    // Server-side positions lag the client a little; vanilla is similarly lenient on attack range.
    private static final double RANGE_TOLERANCE = 1.0;

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAttackPet(PrePlayerAttackEntityEvent event) {
        Entity attacked = event.getAttacked();
        if (!SimplePets.isPetEntity(attacked)) return;

        Player player = event.getPlayer();
        // The pet can't take damage anyway; don't let the swing reset the cooldown on it.
        event.setCancelled(true);

        Entity target = findTargetBehindPets(player);
        if (target == null) return;
        player.attack(target);
    }

    private Entity findTargetBehindPets(Player player) {
        Location eye = player.getEyeLocation();
        double range = RANGE_TOLERANCE;
        AttributeInstance reach = player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        range += (reach != null) ? reach.getValue() : 3.0;

        RayTraceResult result = player.getWorld().rayTraceEntities(eye, eye.getDirection(), range, 0.0,
                entity -> isValidTarget(player, entity));
        return (result == null) ? null : result.getHitEntity();
    }

    private boolean isValidTarget(Player attacker, Entity entity) {
        if (entity == attacker) return false;
        if (!(entity instanceof LivingEntity living) || living.isDead()) return false;
        if (SimplePets.isPetEntity(entity)) return false;
        if (entity instanceof Player target && target.getGameMode() == GameMode.SPECTATOR) return false;
        // Pet name tags and other plugin holograms are invisible/marker armor stands.
        if (entity instanceof ArmorStand stand && (stand.isMarker() || stand.isInvisible())) return false;
        return attacker.getPassengers().stream().noneMatch(entity::equals)
                && !entity.equals(attacker.getVehicle());
    }
}
