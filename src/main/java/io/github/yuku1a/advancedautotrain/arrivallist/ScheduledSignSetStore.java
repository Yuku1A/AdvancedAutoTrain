package io.github.yuku1a.advancedautotrain.arrivallist;

import com.bergerkiller.bukkit.common.Task;
import io.github.yuku1a.advancedautotrain.Advancedautotrain;
import io.github.yuku1a.advancedautotrain.SaveDataStore;

import static io.github.yuku1a.advancedautotrain.arrivallist.ArrivalListUpdater.updateArrivalSign;

/**
 * 看板に表示される発車予定を保存します。
 */
public class ScheduledSignSetStore extends SaveDataStore<ScheduledSignSet> {
    private final Advancedautotrain plugin;
    private final Task task;

    public ScheduledSignSetStore(Advancedautotrain plugin) {
        super(plugin, "ArrivalSignList.yml");
        this.plugin = plugin;
        task = new Task(plugin) {
            @Override
            public void run() {
                resolveAndRefreshAll();
            }
        };
    }

    public void resolveAndRefreshAll() {
        final var arrivalListStateResolver = plugin.getArrivalListStateResolver();
        for (var entry : this.entryList()) {
            updateArrivalSign(entry.getKey(), entry.getValue(), arrivalListStateResolver);
        }
    }

    public void enable() {
        getStore().forEach((k, v) -> v.enable(plugin));
        task.start(20);
    }
}
