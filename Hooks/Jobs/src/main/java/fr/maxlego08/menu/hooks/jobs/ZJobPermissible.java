package fr.maxlego08.menu.hooks.jobs;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.container.Job;
import com.gamingmesh.jobs.container.JobsPlayer;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.type.JobPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class ZJobPermissible extends JobPermissible {

    private final TextTemplate jobName;

    public ZJobPermissible(List<Action> denyActions, List<Action> successActions, String jobName) {
        super(denyActions, successActions);
        this.jobName = TextService.text(jobName);
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        Job job = Jobs.getJob(TextService.render(this.jobName, placeholders, player));
        if (job == null) {
            Logger.info("Job " + TextService.source(this.jobName) + " was not found, the requirement denies", Logger.LogType.ERROR);
            return false;
        }
        JobsPlayer jobsPlayer = Jobs.getPlayerManager().getJobsPlayer(player.getUniqueId());
        return jobsPlayer != null && jobsPlayer.isInJob(job);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "job");
        if (this.jobName != null) map.put("job", TextService.source(this.jobName));
    }

    @Override
    public boolean isValid() {
        return this.jobName != null;
    }

    @Override
    public @Nullable String getJobName() {
        return TextService.source(this.jobName);
    }
}
