package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * What {@link SettingsSchema#read} found in a file.
 *
 * @param snapshot the values: the file's when they can be read, else the defaults
 * @param problems what is wrong in the file, in the order of the schema
 */
public record SettingsLoad(@NotNull SettingsSnapshot snapshot, @NotNull List<SettingProblem> problems) {

    /**
     * Creates a load result, copying the problems.
     *
     * @param snapshot the values
     * @param problems what is wrong in the file
     */
    public SettingsLoad {
        problems = List.copyOf(problems);
    }
}
