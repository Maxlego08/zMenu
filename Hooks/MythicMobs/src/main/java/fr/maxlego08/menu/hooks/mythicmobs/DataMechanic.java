package fr.maxlego08.menu.hooks.mythicmobs;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.data.ActionPlayerDataType;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableService;
import fr.maxlego08.menu.variables.ZVariableService;
import fr.maxlego08.menu.zcore.logger.Logger;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.placeholders.PlaceholderString;
import io.lumine.mythic.bukkit.BukkitAdapter;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Locale;

public class DataMechanic implements ITargetedEntitySkill {
    private final MenuPlugin plugin;
    private ActionPlayerDataType actionPlayerDataType;
    private final PlaceholderString key;
    private final PlaceholderString value;
    private final long seconds;
    private final boolean enableMathExpression;

    public DataMechanic(MythicLineConfig config, MenuPlugin plugin) {
        this.plugin = plugin;

        this.key = config.getPlaceholderString("key", "");
        this.value = config.getPlaceholderString("value", "");
        this.seconds = config.getLong(new String[]{"seconds"}, 0);
        this.enableMathExpression = config.getBoolean(new String[]{"math"}, false);
        String action = config.getString(new String[]{"action"}, "set").toUpperCase(Locale.ROOT);
        try{
            this.actionPlayerDataType = ActionPlayerDataType.valueOf(action);
        } catch (IllegalArgumentException e){
            Logger.info("Invalid action type: " + action + " for a mechanic in MythicMobs, defaulting to SET");
            this.actionPlayerDataType = ActionPlayerDataType.SET;
        }
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata skillMetadata, AbstractEntity abstractEntity) {
        Entity player = BukkitAdapter.adapt(abstractEntity);

        if (player instanceof Player) {
            VariableService variables = this.plugin.getVariableService();
            VariableRef ref = VariableRef.player(player.getUniqueId(), this.key.get(abstractEntity));
            switch (this.actionPlayerDataType){
                case REMOVE -> variables.delete(ref);
                case TOGGLE -> ((ZMenuPlugin) this.plugin).getDataManager().toggle(ref, this.seconds);
                case ADD, SUBTRACT -> {
                    BigDecimal amount = this.number(this.value.get(abstractEntity));
                    if (amount == null) return SkillResult.ERROR;
                    variables.increment(ref, this.actionPlayerDataType == ActionPlayerDataType.ADD ? amount : amount.negate(),
                            this.seconds <= 0 ? null : Duration.ofSeconds(this.seconds));
                }
                case SET -> {
                    String result = this.value.get(abstractEntity);
                    String dataValue = result;
                    if (this.enableMathExpression) {
                        BigDecimal evaluated = this.number(result);
                        if (evaluated == null) return SkillResult.ERROR;
                        dataValue = Variable.format(evaluated);
                    }
                    variables.set(ref, dataValue, ZVariableService.expiresAfterSeconds(this.seconds));
                }
            }


            return SkillResult.SUCCESS;
        }
        return SkillResult.ERROR;
    }

    /**
     * @return the value as a number, through the math engine when {@code math} is on, or null with
     * an error logged when it is not one
     */
    private BigDecimal number(String value) {
        try {
            if (!this.enableMathExpression) {
                BigDecimal number = Variable.parseNumber(value);
                if (number == null) throw new NumberFormatException("not a number");
                return number;
            }
            double evaluated = new ExpressionBuilder(value).build().evaluate();
            if (Double.isNaN(evaluated) || Double.isInfinite(evaluated)) throw new ArithmeticException("not a finite number");
            return evaluated == Math.rint(evaluated) ? BigDecimal.valueOf((long) evaluated) : BigDecimal.valueOf(evaluated);
        } catch (RuntimeException exception) {
            Logger.error("Unable to use " + value + " as a number for the MythicMobs zmenu data mechanic: " + exception.getMessage());
            return null;
        }
    }
}
