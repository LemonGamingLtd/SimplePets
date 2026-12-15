package simplepets.brainsynder.nms;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.bukkit.NamespacedKey;
import simplepets.brainsynder.nms.helper.VersionTranslator;

public class NMSVersionTranslator implements VersionTranslator {
    @Override
    public String getVersionIdentifier() {
        return "1.21.7";
    }

    @Override
    public <T> T getRegistryValue (Registry<T> registry, NamespacedKey key) {
        return registry.getValue(ResourceLocation.fromNamespaceAndPath(key.getNamespace(), key.getKey()));
    }

    @Override
    public void setLookAt (Mob mob, double x, double y, double z) {
        mob.getLookControl().setLookAt(x, y, z);
    }
}
