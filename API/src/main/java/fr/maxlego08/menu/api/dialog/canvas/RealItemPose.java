package fr.maxlego08.menu.api.dialog.canvas;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * How a real item is drawn: its size and the angle it is seen from.
 *
 * <pre>
 * type: item
 * render: item
 * height: 32                # the size on screen, from 8 to 64 (16, a slot, by default)
 * rotation: [ 0, 0, 0 ]     # optional, the gui rotation in degrees (x, y, z) instead of the model's own
 * </pre>
 * The item is scaled around its centre, so its top left corner stays at the element's x and y. A rotation of
 * {@code [0, 0, 0]} shows a player head, or the south side of a block, face on.
 *
 * @param size     The size on screen, in GUI pixels.
 * @param rotation The gui rotation in degrees (x, y, z), or null to keep the model's.
 * @since 1.2.0.0
 */
public record RealItemPose(int size, @Nullable List<Integer> rotation) {

    /**
     * The smallest size.
     */
    public static final int MIN_SIZE = 8;
    /**
     * The largest size.
     */
    public static final int MAX_SIZE = 64;
    /**
     * A slot: 16 px, the model's own rotation.
     */
    public static final RealItemPose DEFAULT = new RealItemPose(16, null);

    public RealItemPose {
        if (size < MIN_SIZE || size > MAX_SIZE) throw new IllegalArgumentException("size must be from " + MIN_SIZE + " to " + MAX_SIZE);
        if (rotation != null) {
            if (rotation.size() != 3) throw new IllegalArgumentException("rotation needs 3 angles");
            rotation = List.copyOf(rotation);
        }
    }

    /**
     * @return True for a 16 px item with the model's rotation.
     */
    public boolean isDefault() {
        return this.size == 16 && this.rotation == null;
    }

    /**
     * @return How the pose is written in the name of a generated item model: empty for the default, else such as
     * {@code _s32_r0_0_0}.
     */
    public @NotNull String suffix() {
        StringBuilder suffix = new StringBuilder();
        if (this.size != 16) suffix.append("_s").append(this.size);
        if (this.rotation != null) {
            suffix.append("_r");
            for (int axis = 0; axis < 3; axis++) {
                if (axis > 0) suffix.append('_');
                int angle = this.rotation.get(axis);
                suffix.append(angle < 0 ? "m" + -angle : String.valueOf(angle));
            }
        }
        return suffix.toString();
    }
}
