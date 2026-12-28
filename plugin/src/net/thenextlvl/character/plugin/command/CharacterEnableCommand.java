package net.thenextlvl.character.plugin.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.thenextlvl.character.Character;
import net.thenextlvl.character.plugin.CharacterPlugin;
import net.thenextlvl.character.plugin.command.brigadier.SimpleCommand;
import org.jspecify.annotations.NullMarked;

import static net.thenextlvl.character.plugin.command.CharacterCommand.characterArgument;

@NullMarked
final class CharacterEnableCommand extends SimpleCommand {
    private final boolean enabled;

    private CharacterEnableCommand(final CharacterPlugin plugin, final String name, final boolean enabled) {
        super(plugin, name, "characters.command." + name);
        this.enabled = enabled;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> enable(final CharacterPlugin plugin) {
        return create(plugin, new CharacterEnableCommand(plugin, "enable", true));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> disable(final CharacterPlugin plugin) {
        return create(plugin, new CharacterEnableCommand(plugin, "disable", false));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> create(final CharacterPlugin plugin, final CharacterEnableCommand command) {
        return command.create().then(characterArgument(plugin).executes(command));
    }

    @Override
    public int run(final CommandContext<CommandSourceStack> context) {
        final var character = context.getArgument("character", Character.class);
        final var success = character.setEnabled(enabled);
        final var message = !success ? "nothing.changed" : enabled ? "character.enabled" : "character.disabled";
        plugin.bundle().sendMessage(context.getSource().getSender(), message,
                Placeholder.unparsed("character", character.getName()));
        return success ? SINGLE_SUCCESS : 0;
    }
}
