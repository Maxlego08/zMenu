package fr.maxlego08.menu.pattern;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;

import java.util.List;

public record ZActionsPattern(String name, List<Action> actions, List<Action> denyActions) implements ActionPattern {
}
