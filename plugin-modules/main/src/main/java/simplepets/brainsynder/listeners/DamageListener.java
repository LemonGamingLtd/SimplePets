package simplepets.brainsynder.listeners;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import simplepets.brainsynder.PetCore;
import simplepets.brainsynder.api.entity.IEntityPet;
import simplepets.brainsynder.api.plugin.SimplePets;
import simplepets.brainsynder.api.plugin.config.ConfigOption;
import simplepets.brainsynder.files.ConfigFile;

public class DamageListener implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onPlayerFall(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!event.getCause().equals(EntityDamageEvent.DamageCause.FALL))
            return; // Only listen if the cause is Fall Damage

        Entity vehicle = player.getVehicle();
        if (vehicle == null) return;
        if (!SimplePets.isPetEntity(vehicle)) return; // The vehicle is not a Pet

        SimplePets.getSpawnUtil().getHandle(vehicle).ifPresent(obj -> {
            IEntityPet pet = (IEntityPet) obj;
            SimplePets.getPetConfigManager().getPetConfig(pet.getPetType()).ifPresent(config -> { // Fetch the pets config
                ConfigFile configuration = PetCore.getInstance().getConfiguration();

                if (config.canFly(player)) { // Checks if a pet is a flyable pet
                    if (!ConfigOption.PET_TOGGLES_FALL_DAMAGE_FLY.get()) return;
                    event.setCancelled(true);
                    return;
                }

                // Pet is not flyable...
                if (!ConfigOption.PET_TOGGLES_FALL_DAMAGE_NON_FLY.get()) return;
                event.setCancelled(true);
            });
        });
    }

    /**
     * Pets can't be damaged, so a projectile hitting one was simply wasted - and a big pet acted as a shield
     * for whoever stood inside it. Cancelling the hit lets the projectile carry on through the pet.
     */
    @EventHandler(ignoreCancelled = true)
    public void onProjectileHitPet(ProjectileHitEvent event) {
        Entity hit = event.getHitEntity();
        if (hit == null || !SimplePets.isPetEntity(hit)) return;

        event.setCancelled(true);
    }

    @EventHandler
    public void onCombust(EntityCombustEvent event) {
        if (!SimplePets.isPetEntity(event.getEntity())) return;

        event.setCancelled(true);
    }
}
