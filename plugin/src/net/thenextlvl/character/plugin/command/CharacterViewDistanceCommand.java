package net.thenextlvl.character.plugin.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.thenextlvl.character.Character;
import net.thenextlvl.character.plugin.CharacterPlugin;
import net.thenextlvl.character.plugin.command.brigadier.SimpleCommand;
import org.jspecify.annotations.NullMarked;

import static net.thenextlvl.character.plugin.command.CharacterCommand.characterArgument;

@NullMarked
final class CharacterViewDistanceCommand extends SimpleCommand {
    private CharacterViewDistanceCommand(final CharacterPlugin plugin) {
        super(plugin, "view-distance", "characters.command.view-distance");
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create(final CharacterPlugin plugin) {
        final var command = new CharacterViewDistanceCommand(plugin);
        return command.create().then(characterArgument(plugin)
                .then(Commands.literal("remove").executes(command::set))
                .then(Commands.argument("distance", IntegerArgumentType.integer(1)).executes(command::set))
                .executes(command));
    }

    private int set(final CommandContext<CommandSourceStack> context) {
        final var character = context.getArgument("character", Character.class);
        final var distance = tryGetArgument(context, "distance", int.class).orElse(null);
        final var success = character.setViewDistance(distance);
        final var message = !success ? "nothing.changed" : distance != null
                ? "character.view-distance.set" : "character.view-distance.removed";
        plugin.bundle().sendMessage(context.getSource().getSender(), message,
                Placeholder.unparsed("character", character.getName()),
                Formatter.number("distance", distance != null ? distance : 0));
        return success ? SINGLE_SUCCESS : 0;
    }

    @Override
    public int run(final CommandContext<CommandSourceStack> context) {
        final var character = context.getArgument("character", Character.class);
        final var distance = character.getViewDistance();
        final var message = distance.isPresent() ? "character.view-distance" : "character.view-distance.none";
        plugin.bundle().sendMessage(context.getSource().getSender(), message,
                Placeholder.unparsed("character", character.getName()),
                Formatter.number("distance", distance.orElse(0)));
        return SINGLE_SUCCESS;
    }
}
