package net.thenextlvl.character.plugin.service;

import net.thenextlvl.character.event.PlayerCharacterInteractEvent;
import net.thenextlvl.service.action.ClickType;
import net.thenextlvl.service.character.event.CharacterDamageEvent;
import net.thenextlvl.service.character.event.EntityDamageCharacterEvent;
import net.thenextlvl.service.character.event.PlayerInteractCharacterEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jspecify.annotations.NullMarked;

/**
 * Calls the events of ServiceIO, whose listeners can cancel clicks and damage as well.
 */
@NullMarked
final class ServiceListener implements Listener {
    private final ServiceCharacterController controller;

    ServiceListener(final ServiceCharacterController controller) {
        this.controller = controller;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCharacterInteract(final PlayerCharacterInteractEvent event) {
        event.setCancelled(!new PlayerInteractCharacterEvent(controller, new ServiceCharacter(event.getCharacter()),
                event.getPlayer(), ClickType.valueOf(event.getClickType().name())).callEvent());
    }

    /**
     * Runs after the character itself decided whether it takes damage and how much.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityDamage(final EntityDamageEvent event) {
        controller.getCharacter(event.getEntity()).ifPresent(character -> {
            final var damageEvent = event instanceof final EntityDamageByEntityEvent attack
                    ? new EntityDamageCharacterEvent(controller, character, attack.getDamager(), event.getCause(), event.getDamage(), attack.isCritical())
                    : new CharacterDamageEvent(controller, character, event.getCause(), event.getDamage());
            if (damageEvent.callEvent()) event.setDamage(damageEvent.getDamage());
            else event.setCancelled(true);
        });
    }
}
