package net.thenextlvl.character.plugin.service;

import net.thenextlvl.character.plugin.CharacterPlugin;
import net.thenextlvl.service.character.CharacterController;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServiceHook {
    private ServiceHook() {
    }

    public static void register(final CharacterPlugin plugin, final Plugin serviceIO) {
        if (!isSupported(serviceIO)) {
            plugin.getComponentLogger().warn("ServiceIO version {} is not supported (requires 3.0.0-rc.0 or newer)",
                    serviceIO.getPluginMeta().getVersion());
            return;
        }
        final var controller = new ServiceCharacterController(plugin);
        plugin.getServer().getServicesManager().register(CharacterController.class, controller, plugin, ServicePriority.Highest);
        plugin.getServer().getPluginManager().registerEvents(new ServiceListener(controller), plugin);
        plugin.getComponentLogger().info("ServiceIO detected, providing characters");
    }

    /**
     * Checks for the character API of version 3, which older versions and the snapshots of version 3 do not have.
     */
    private static boolean isSupported(final Plugin serviceIO) {
        try {
            Class.forName("net.thenextlvl.service.character.feature.Skinnable", false, serviceIO.getClass().getClassLoader());
            return true;
        } catch (final ClassNotFoundException e) {
            return false;
        }
    }
}
