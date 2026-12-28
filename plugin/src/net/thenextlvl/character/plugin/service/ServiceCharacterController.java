package net.thenextlvl.character.plugin.service;

import net.thenextlvl.character.CharacterProvider;
import net.thenextlvl.character.plugin.CharacterPlugin;
import net.thenextlvl.effect.Effect;
import net.thenextlvl.effect.paper.PaperEffects;
import net.thenextlvl.service.character.Character;
import net.thenextlvl.service.character.CharacterController;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Provides characters to plugins that use ServiceIO. A character that looks like a player is a mannequin here.
 */
@NullMarked
public final class ServiceCharacterController implements CharacterController {
    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9_.+-]+");

    private final CharacterProvider provider;
    private final CharacterPlugin plugin;

    public ServiceCharacterController(final CharacterPlugin plugin) {
        this.provider = plugin.characterProvider();
        this.plugin = plugin;
    }

    @Override
    public Optional<Character> getCharacter(final String id) {
        return provider.getCharacter(id).map(ServiceCharacter::new);
    }

    @Override
    public Optional<Character> getCharacter(final Entity entity) {
        return provider.getCharacter(entity).map(ServiceCharacter::new);
    }

    @Override
    public List<Character> getCharacters() {
        return provider.getCharacters().<Character>map(ServiceCharacter::new).toList();
    }

    @Override
    public boolean canCreate(final EntityType type) {
        return type == EntityType.PLAYER || type.isSpawnable() && type.getEntityClass() != null;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The name has to be one that commands accept.
     */
    @Override
    public Effect<Character> createCharacter(final String name, final Location location, final EntityType type) {
        final var position = location.clone();
        return Effect.on(PaperEffects.region(position), () -> {
            if (!canCreate(type)) throw new UnsupportedOperationException("Characters cannot have the type " + type);
            if (!NAME.matcher(name).matches())
                throw new IllegalArgumentException("Not a valid name for a character: " + name);
            if (provider.hasCharacter(name))
                throw new IllegalArgumentException("There already is a character with the name " + name);
            final var character = provider.createCharacter(name, position,
                    type == EntityType.PLAYER ? EntityType.MANNEQUIN : type);
            character.setPersistent(false);
            return new ServiceCharacter(character);
        });
    }

    @Override
    public Effect<Boolean> deleteCharacter(final Character character) {
        if (!(character instanceof ServiceCharacter(final var service))) return Effect.succeed(false);
        return Effect.defer(() -> Effect.on(PaperEffects.region(service.getLocation()),
                () -> provider.hasCharacter(service) && provider.deleteCharacter(service)));
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    @Override
    public String getName() {
        return "Characters";
    }

    @Override
    public <T> Optional<T> unwrap(final Class<T> type) {
        return type.isInstance(provider) ? Optional.of(type.cast(provider)) : Optional.empty();
    }
}
