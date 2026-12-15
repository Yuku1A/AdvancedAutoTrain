package io.github.yuku1a.advancedautotrain.arrivallist;

import io.github.yuku1a.advancedautotrain.Advancedautotrain;
import io.github.yuku1a.advancedautotrain.CStationLeaveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import static io.github.yuku1a.advancedautotrain.arrivallist.ArrivalListUpdater.updateArrivalSign;

public class ArrivalListExecutor implements Listener {
    private final Advancedautotrain plugin;
    private final ScheduledSignSetStore store;
    private final ArrivalListStateResolver stateResolver;

    public ArrivalListExecutor(Advancedautotrain plugin) {
        this.plugin = plugin;
        this.store = plugin.getSignListStore();
        this.stateResolver = plugin.getArrivalListStateResolver();
    }

    @EventHandler
    public void onCStationLeave(CStationLeaveEvent event) {
        // CStationを通過している場合蹴る
        if (!event.isActed())
            return;

        // イベントの情報を出す
        var name = event.getCStationName();

        // リストあるかどうかチェック、なければ蹴る
        var set = store.get(name);

        if (set == null)
            return;

        // レコードモードだったら全く別種の処理を実行する
        if (set.isRecording()) {
            record(set, event);
            return;
        }

        updateArrivalSign(name, set, stateResolver);
    }

    private void record(ScheduledSignSet set, CStationLeaveEvent event) {
        // 時間を割り出す
        var rawcurrenttime = set.getTimer().currentTime();

        // 時間を1秒ごとに合わせてOffsetの分ずらす(ミリ秒分は切り捨てられる、時間が合わないことがあるのでいじる)
        var currenttime = ((rawcurrenttime / 1000) + set.getRecordOffset()) * 1000;

        // 時間がマイナスになることがあるのでチェックして修正
        if (currenttime < 0) {
            currenttime = set.getTimer().getInterval() + currenttime;
        }

        // この時間で生成
        var action = new ScheduledSign(currenttime, event.getTrain().getProperties().getTrainName());

        // そして登録
        set.add(action);
    }
}
