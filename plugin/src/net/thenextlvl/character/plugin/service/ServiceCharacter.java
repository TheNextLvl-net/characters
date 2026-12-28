package net.thenextlvl.character.plugin.service;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.thenextlvl.character.goal.Goal;
import net.thenextlvl.character.goal.LookAtGoal;
import net.thenextlvl.character.goal.Target;
import net.thenextlvl.character.plugin.character.PaperCharacter;
import net.thenextlvl.character.property.AttributesSnapshot;
import net.thenextlvl.character.property.EntityProperties;
import net.thenextlvl.character.property.EntityProperty;
import net.thenextlvl.character.property.EquipmentSnapshot;
import net.thenextlvl.effect.Effect;
import net.thenextlvl.effect.paper.PaperEffects;
import net.thenextlvl.service.Feature;
import net.thenextlvl.service.action.ClickAction;
import net.thenextlvl.service.action.ClickType;
import net.thenextlvl.service.character.Character;
import net.thenextlvl.service.character.Skin;
import net.thenextlvl.service.character.feature.ClickActions;
import net.thenextlvl.service.character.feature.Collision;
import net.thenextlvl.service.character.feature.Equipment;
import net.thenextlvl.service.character.feature.Glowing;
import net.thenextlvl.service.character.feature.Invulnerability;
import net.thenextlvl.service.character.feature.LookAtPlayers;
import net.thenextlvl.service.character.feature.Scale;
import net.thenextlvl.service.character.feature.Skinnable;
import net.thenextlvl.service.character.feature.ViewDistance;
import net.thenextlvl.service.feature.Persistence;
import net.thenextlvl.service.feature.ViewPermission;
import net.thenextlvl.service.feature.Viewers;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/**
 * A character as ServiceIO sees it. What single viewers see differently is left out.
 */
@NullMarked
record ServiceCharacter(
        net.thenextlvl.character.Character character) implements Character, Persistence, Viewers, ViewPermission,
        ViewDistance, Skinnable, Equipment, Glowing, LookAtPlayers, Scale, Collision, Invulnerability, ClickActions {
    @Override
    public <T extends Feature> Optional<T> getFeature(final Class<T> type) {
        if (type == Skinnable.class && getType() != EntityType.PLAYER) return Optional.empty();
        if ((type == Equipment.class || type == Scale.class || type == Collision.class) && !getType().isAlive())
            return Optional.empty();
        return Character.super.getFeature(type);
    }

    /**
     * {@inheritDoc}
     * <p>
     * There is no single entity, because every viewer has their own.
     */
    @Override
    public <T> Optional<T> unwrap(final Class<T> type) {
        return type.isInstance(character) ? Optional.of(type.cast(character)) : Optional.empty();
    }

    @Override
    public String getId() {
        return character.getName();
    }

    @Override
    public EntityType getType() {
        return character.getType() == EntityType.MANNEQUIN ? EntityType.PLAYER : character.getType();
    }

    @Override
    public Component getDisplayName() {
        if (!character.isDisplayNameVisible()) return Component.empty();
        return character.getDisplayName().map(name -> MiniMessage.miniMessage().deserialize(name,
                Placeholder.component("character", Component.text(character.getName())))).orElseGet(Component::empty);
    }

    @Override
    public Effect<Boolean> setDisplayName(final Component name) {
        return change(() -> {
            if (name.compact().equals(getDisplayName().compact())) return false;
            final var visible = !name.equals(Component.empty());
            character.setDisplayName(visible ? MiniMessage.miniMessage().serialize(name) : null);
            if (visible) character.setDisplayNameVisible(true);
            return true;
        });
    }

    @Override
    public Location getLocation() {
        return character.getLocation();
    }

    @Override
    public Effect<Boolean> teleport(final Location location) {
        final var target = location.clone();
        return Effect.defer(() -> Effect.on(PaperEffects.region(getLocation()), () -> character.teleportAsync(target.clone())))
                .flatMap(teleport -> Effect.fromFuture(() -> teleport));
    }

    /**
     * {@inheritDoc}
     * <p>
     * Entities only exist while players see them, so a character counts as spawned as long as it is enabled.
     */
    @Override
    public boolean isSpawned() {
        return character.isEnabled();
    }

    @Override
    public Effect<Boolean> setSpawned(final boolean spawned) {
        return change(() -> character.setEnabled(spawned));
    }

    @Override
    public boolean canSee(final Player player) {
        return (character.isVisibleByDefault() || character.isViewer(player.getUniqueId()))
                && getViewPermission().map(player::hasPermission).orElse(true);
    }

    @Override
    public boolean isPersistent() {
        return character.isPersistent();
    }

    @Override
    public Effect<Boolean> setPersistent(final boolean persistent) {
        return change(() -> {
            if (!character.setPersistent(persistent)) return false;
            if (persistent) {
                if (!character.persist()) throw new IOException("Failed to save character " + getId());
            } else {
                Files.deleteIfExists(character.getDataFile());
                Files.deleteIfExists(character.getBackupFile());
            }
            return true;
        });
    }

    @Override
    public boolean isVisibleByDefault() {
        return character.isVisibleByDefault();
    }

    @Override
    public Effect<Boolean> setVisibleByDefault(final boolean visible) {
        return change(() -> character.setVisibleByDefault(visible));
    }

    @Override
    public Set<Player> getViewers() {
        return character.getViewers().stream().map(Bukkit::getPlayer).filter(Objects::nonNull).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Effect<Boolean> addViewer(final Player player) {
        return change(() -> character.addViewer(player.getUniqueId()));
    }

    @Override
    public Effect<Boolean> removeViewer(final Player player) {
        return change(() -> character.removeViewer(player.getUniqueId()));
    }

    @Override
    public Optional<String> getViewPermission() {
        return character.getViewPermission();
    }

    @Override
    public Effect<Boolean> setViewPermission(@Nullable final String permission) {
        return change(() -> character.setViewPermission(permission));
    }

    @Override
    public Optional<Integer> getViewDistance() {
        return character.getViewDistance();
    }

    @Override
    public Effect<Boolean> setViewDistance(@Nullable final Integer distance) {
        return change(() -> character.setViewDistance(distance));
    }

    @Override
    public Optional<Skin> getSkin() {
        return character.getProperty(EntityProperties.MANNEQUIN_PROFILE).flatMap(profile -> profile.properties().stream()
                .filter(property -> property.getName().equals("textures") && property.getSignature() != null)
                .map(property -> new Skin(property.getValue(), property.getSignature())).findFirst());
    }

    @Override
    public Effect<Boolean> setSkin(@Nullable final Skin skin) {
        return change(() -> {
            if (skin != null && skin.equals(getSkin().orElse(null))) return false;
            final var standard = PaperCharacter.defaultProfile(getId());
            if (skin == null) return !getProperty(EntityProperties.MANNEQUIN_PROFILE, standard).equals(standard)
                    && character.setProperty(EntityProperties.MANNEQUIN_PROFILE, standard);
            final var profile = ResolvableProfile.resolvableProfile().name(standard.name())
                    .addProperty(new ProfileProperty("textures", skin.value(), skin.signature())).build();
            return character.setProperty(EntityProperties.MANNEQUIN_PROFILE, profile);
        });
    }

    @Override
    public ItemStack getItem(final EquipmentSlot slot) {
        return character.getProperty(EntityProperties.LIVING_ENTITY_EQUIPMENT).flatMap(equipment -> equipment.getItem(slot))
                .map(EquipmentSnapshot.Item::stack).orElseGet(ItemStack::empty);
    }

    @Override
    public Effect<Boolean> setItem(final EquipmentSlot slot, @Nullable final ItemStack item) {
        final var copy = item != null ? item.clone() : ItemStack.empty();
        return change(() -> {
            if (getType() == EntityType.PLAYER && (slot == EquipmentSlot.BODY || slot == EquipmentSlot.SADDLE))
                throw new UnsupportedOperationException("Players have no slot " + slot);
            if (copy.equals(getItem(slot))) return false;
            final var equipment = getProperty(EntityProperties.LIVING_ENTITY_EQUIPMENT, EquipmentSnapshot.empty());
            return character.setProperty(EntityProperties.LIVING_ENTITY_EQUIPMENT, equipment.with(slot, copy));
        });
    }

    @Override
    public Optional<NamedTextColor> getGlowColor() {
        if (!getProperty(EntityProperties.ENTITY_GLOWING, false)) return Optional.empty();
        return character.getTeamColor().or(() -> Optional.of(NamedTextColor.WHITE));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The color is the one of the team, which the name tag has as well unless the display name has its own.
     */
    @Override
    public Effect<Boolean> setGlowColor(@Nullable final NamedTextColor color) {
        return change(() -> {
            if (Objects.equals(color, getGlowColor().orElse(null))) return false;
            character.setTeamColor(color);
            character.setProperty(EntityProperties.ENTITY_GLOWING, color != null);
            return true;
        });
    }

    @Override
    public double getLookRange() {
        return character.getGoals().stream().filter(ServiceCharacter::looksAtPlayers).map(LookAtGoal.class::cast)
                .mapToDouble(LookAtGoal::range).findFirst().orElse(0);
    }

    @Override
    public Effect<Boolean> setLookRange(final double range) {
        return change(() -> {
            if (range == getLookRange()) return false;
            final var goals = character.getGoals();
            final var looking = goals.stream().filter(ServiceCharacter::looksAtPlayers).toList();
            final var index = looking.isEmpty() ? goals.size() : goals.indexOf(looking.getFirst());
            looking.forEach(character::removeGoal);
            if (range > 0) character.addGoal(index, new LookAtGoal(Target.viewer(), range));
            return true;
        });
    }

    private static boolean looksAtPlayers(final Goal goal) {
        return goal instanceof LookAtGoal(final var target, final var ignored)
                && (target instanceof Target.Viewer || target instanceof Target.NearestPlayer);
    }

    @Override
    public double getScale() {
        return character.getProperty(EntityProperties.ATTRIBUTABLE_ATTRIBUTES)
                .flatMap(attributes -> attributes.getEntry(Attribute.SCALE))
                .map(AttributesSnapshot.Entry::baseValue).orElse(1d);
    }

    @Override
    public Effect<Boolean> setScale(final double scale) {
        return change(() -> {
            if (scale == getScale()) return false;
            final var attributes = character.getProperty(EntityProperties.ATTRIBUTABLE_ATTRIBUTES);
            final var modifiers = attributes.flatMap(snapshot -> snapshot.getEntry(Attribute.SCALE))
                    .map(AttributesSnapshot.Entry::modifiers).orElseGet(Set::of);
            final var entries = new HashMap<>(attributes.map(AttributesSnapshot::attributes).orElseGet(Map::of));
            entries.put(Attribute.SCALE, new AttributesSnapshot.Entry(scale, modifiers));
            return character.setProperty(EntityProperties.ATTRIBUTABLE_ATTRIBUTES, new AttributesSnapshot(entries));
        });
    }

    @Override
    public boolean isCollidable() {
        return getProperty(EntityProperties.LIVING_ENTITY_COLLIDABLE, true);
    }

    @Override
    public Effect<Boolean> setCollidable(final boolean collidable) {
        return change(() -> collidable != isCollidable()
                && character.setProperty(EntityProperties.LIVING_ENTITY_COLLIDABLE, collidable));
    }

    @Override
    public boolean isInvulnerable() {
        return getProperty(EntityProperties.ENTITY_INVULNERABLE, true);
    }

    @Override
    public Effect<Boolean> setInvulnerable(final boolean invulnerable) {
        return change(() -> invulnerable != isInvulnerable()
                && character.setProperty(EntityProperties.ENTITY_INVULNERABLE, invulnerable));
    }

    @Override
    public Map<ClickType, List<ClickAction>> getClickActions() {
        return ServiceActions.read(character);
    }

    @Override
    public Effect<Boolean> setClickActions(final Map<ClickType, ? extends List<? extends ClickAction>> actions) {
        final var copy = ServiceActions.copy(actions);
        return change(() -> {
            if (copy.equals(getClickActions())) return false;
            ServiceActions.write(character, copy);
            return true;
        });
    }

    private <T> T getProperty(final EntityProperty<?, T> property, final T standard) {
        return character.getProperty(property).orElse(standard);
    }

    private Effect<Boolean> change(final Callable<Boolean> change) {
        return Effect.defer(() -> Effect.on(PaperEffects.region(getLocation()), change));
    }
}
