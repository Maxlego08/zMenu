package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Centers the lines of an item tooltip: a tooltip is as wide as its widest line, so each centered line gets the spaces
 * that put it in the middle of the widest line of the name and lore. Widths come from {@link DefaultFontInfo}, the
 * default font of the client; other fonts and resource packs can make the result approximate.
 */
public final class TooltipCentering {

    private static final int SPACE_WIDTH = DefaultFontInfo.SPACE.getLength() + 1;

    private TooltipCentering() {
    }

    /**
     * Centers the name and lore set on an item meta.
     *
     * @param itemMeta   the item meta, with its name and lore already rendered
     * @param centerName whether to center the name
     * @param centerLore whether to center every lore line
     */
    public static void apply(@NotNull ItemMeta itemMeta, boolean centerName, boolean centerLore) {
        if (!centerName && !centerLore) return;
        Result result = center(itemMeta.displayName(), itemMeta.lore(), centerName, centerLore);
        if (centerName && result.name() != null) itemMeta.displayName(result.name());
        if (centerLore && result.lore() != null) itemMeta.lore(result.lore());
    }

    /**
     * The centered name and lore.
     *
     * @param name       the name, may be null
     * @param lore       the lore, may be null
     * @param centerName whether to center the name
     * @param centerLore whether to center every lore line
     * @return the name and lore, centered as asked
     */
    public static @NotNull Result center(@Nullable Component name, @Nullable List<Component> lore, boolean centerName, boolean centerLore) {
        name = name == null ? null : unpad(name);
        if (lore != null) {
            List<Component> unpadded = new ArrayList<>(lore.size());
            for (Component line : lore) unpadded.add(unpad(line));
            lore = unpadded;
        }
        int widest = name == null ? 0 : width(name);
        if (lore != null) {
            for (Component line : lore) widest = Math.max(widest, width(line));
        }
        Component centeredName = name != null && centerName ? pad(name, widest) : name;
        List<Component> centeredLore = lore;
        if (lore != null && centerLore) {
            centeredLore = new ArrayList<>(lore.size());
            for (Component line : lore) centeredLore.add(pad(line, widest));
        }
        return new Result(centeredName, centeredLore);
    }

    /**
     * The width of a line in pixels, in the default font: each character and the pixel after it, one more when bold.
     *
     * @param line the line
     * @return its width
     */
    public static int width(@NotNull Component line) {
        return width(line, false);
    }

    private static int width(Component component, boolean parentBold) {
        TextDecoration.State state = component.decoration(TextDecoration.BOLD);
        boolean bold = state == TextDecoration.State.NOT_SET ? parentBold : state == TextDecoration.State.TRUE;
        String text = component instanceof TextComponent textComponent ? textComponent.content()
                : PlainTextComponentSerializer.plainText().serialize(component.children(List.of()));
        int width = 0;
        for (int index = 0; index < text.length(); index++) {
            DefaultFontInfo info = DefaultFontInfo.getDefaultFontInfo(text.charAt(index));
            width += (bold ? info.getBoldLength() : info.getLength()) + 1;
        }
        for (Component child : component.children()) {
            width += width(child, bold);
        }
        return width;
    }

    /**
     * The line without the spaces {@link #pad} put before it, so a line centered before (a refresh of the name only
     * leaves the lore as it was) is measured and centered again from its own text.
     */
    private static Component unpad(Component line) {
        if (!(line instanceof TextComponent root) || !root.content().isEmpty() || !root.style().isEmpty() || root.children().size() != 2) return line;
        if (!(root.children().getFirst() instanceof TextComponent spaces) || !spaces.style().isEmpty() || !spaces.children().isEmpty()
                || spaces.content().isEmpty() || !spaces.content().isBlank() || spaces.content().chars().anyMatch(c -> c != ' ')) return line;
        return root.children().get(1);
    }

    private static Component pad(Component line, int widest) {
        int spaces = (widest - width(line)) / 2 / SPACE_WIDTH;
        if (spaces <= 0) return line;
        return Component.text().append(Component.text(" ".repeat(spaces))).append(line).build();
    }

    /**
     * @param name the name, null when the item has none
     * @param lore the lore, null when the item has none
     */
    public record Result(@Nullable Component name, @Nullable List<Component> lore) {
    }
}
