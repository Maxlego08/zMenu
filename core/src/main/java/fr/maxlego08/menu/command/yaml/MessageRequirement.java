package fr.maxlego08.menu.command.yaml;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.robie.paperdispatch.requirement.CommandRequirement;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * A requirement that keeps the command visible and sends a zMenu message to a sender failing it.
 */
final class MessageRequirement implements CommandRequirement<ZMenuPlugin> {

    private final Predicate<CommandSourceStack> predicate;
    private final String message;

    MessageRequirement(@NotNull Predicate<CommandSourceStack> predicate, @NotNull String message) {
        this.predicate = predicate;
        this.message = message;
    }

    @Override
    public boolean isMet(@NotNull ZMenuPlugin plugin, @NotNull CommandSourceStack source) {
        return this.predicate.test(source);
    }

    @Override
    public boolean hidesCommand() {
        return false;
    }

    @Override
    public @Nullable Component getDenyMessage(@NotNull ZMenuPlugin plugin, @NotNull CommandSourceStack source) {
        return MessageUtils.format(source.getSender(), this.message);
    }
}
