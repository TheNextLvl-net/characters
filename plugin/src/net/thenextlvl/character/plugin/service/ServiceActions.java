package net.thenextlvl.character.plugin.service;

import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.thenextlvl.character.Character;
import net.thenextlvl.character.action.ActionType;
import net.thenextlvl.character.action.ActionTypes;
import net.thenextlvl.service.action.ClickAction;
import net.thenextlvl.service.action.ClickType;
import org.bukkit.Location;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Converts between the actions of characters and those of ServiceIO, which has another placeholder for the player.
 */
@NullMarked
final class ServiceActions {
    private static final String PLAYER = "{player}";
    private static final String PLAYER_TAG = "<player>";

    private ServiceActions() {
    }

    static Map<ClickType, List<ClickAction>> copy(final Map<ClickType, ? extends List<? extends ClickAction>> actions) {
        final var copy = new EnumMap<ClickType, List<ClickAction>>(ClickType.class);
        actions.forEach((type, list) -> {
            if (!list.isEmpty()) copy.put(type, List.copyOf(list));
        });
        return copy;
    }

    static Map<ClickType, List<ClickAction>> read(final Character character) {
        final var actions = new EnumMap<ClickType, List<ClickAction>>(ClickType.class);
        character.forEachAction((name, action) -> read(action).ifPresent(converted -> {
            for (final var type : ClickType.values())
                if (action.isSupportedClickType(convert(type)))
                    actions.computeIfAbsent(type, ignored -> new ArrayList<>()).add(converted);
        }));
        actions.replaceAll((type, list) -> List.copyOf(list));
        return Map.copyOf(actions);
    }

    /**
     * Replaces all actions, or none if one of them is not supported.
     */
    static void write(final Character character, final Map<ClickType, List<ClickAction>> actions) {
        final var converted = new LinkedHashMap<String, net.thenextlvl.character.action.ClickAction<?>>();
        actions.forEach((type, list) -> {
            for (var index = 0; index < list.size(); index++)
                converted.put("%s-%02d".formatted(type.name().toLowerCase(Locale.ROOT), index + 1), write(type, list.get(index)));
        });
        character.getActions().keySet().forEach(character::removeAction);
        converted.forEach(character::addAction);
    }

    private static Optional<ClickAction> read(final net.thenextlvl.character.action.ClickAction<?> action) {
        final var types = ActionTypes.types();
        final var type = action.getActionType();
        return Optional.ofNullable(switch (action.getInput()) {
            case final String text when type.equals(types.sendMessage()) ->
                    new ClickAction.Message(MiniMessage.miniMessage().deserialize(text.replace(PLAYER_TAG, PLAYER).replace('§', '&')));
            case final String command when type.equals(types.runCommand()) ->
                    new ClickAction.PlayerCommand(command.replace(PLAYER_TAG, PLAYER));
            case final String command when type.equals(types.runConsoleCommand()) ->
                    new ClickAction.ConsoleCommand(command.replace(PLAYER_TAG, PLAYER));
            case final String server when type.equals(types.connect()) -> new ClickAction.Connect(server);
            case final Location location when type.equals(types.teleport()) && location.isWorldLoaded() ->
                    new ClickAction.Teleport(location);
            case final Sound sound when type.equals(types.playSound()) -> new ClickAction.PlaySound(sound);
            default -> null;
        });
    }

    private static net.thenextlvl.character.action.ClickAction<?> write(final ClickType type, final ClickAction action) {
        final var types = ActionTypes.types();
        return switch (action) {
            case ClickAction.Message(final var text) ->
                    create(types.sendMessage(), type, MiniMessage.miniMessage().serialize(text).replace(PLAYER, PLAYER_TAG));
            case ClickAction.PlayerCommand(final var command) ->
                    create(types.runCommand(), type, command.replace(PLAYER, PLAYER_TAG));
            case ClickAction.ConsoleCommand(final var command) ->
                    create(types.runConsoleCommand(), type, command.replace(PLAYER, PLAYER_TAG));
            case ClickAction.Connect(final var server) -> create(types.connect(), type, server);
            case ClickAction.Teleport(final var location) -> create(types.teleport(), type, location);
            case ClickAction.PlaySound(final var sound) -> create(types.playSound(), type, sound);
            case final ClickAction.NextPage ignored -> throw withoutPages();
            case final ClickAction.PreviousPage ignored -> throw withoutPages();
            case final ClickAction.ShowPage ignored -> throw withoutPages();
        };
    }

    private static UnsupportedOperationException withoutPages() {
        return new UnsupportedOperationException("Characters have no pages");
    }

    private static <T> net.thenextlvl.character.action.ClickAction<T> create(final ActionType<T> action, final ClickType type, final T input) {
        return net.thenextlvl.character.action.ClickAction.factory().create(action, EnumSet.of(convert(type)), input);
    }

    private static net.thenextlvl.character.action.ClickType convert(final ClickType type) {
        return net.thenextlvl.character.action.ClickType.valueOf(type.name());
    }
}
