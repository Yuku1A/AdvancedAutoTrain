package io.github.yuku1a.advancedautotrain.arrivallist;

import io.github.yuku1a.advancedautotrain.Advancedautotrain;
import io.github.yuku1a.advancedautotrain.trainrecord.TrainRecordStore;

public class ArrivalListStateResolver {
    private static final long ARRIVAL_TIME_PRECISION_MILLIS = 1000;

    private final Advancedautotrain plugin;
    private final TrainRecordStore trainRecordStore;
    private final long serverStartTime;

    public ArrivalListStateResolver(Advancedautotrain plugin) {
        this.plugin = plugin;
        this.trainRecordStore = plugin.getTrainRecordStore();
        // サーバー稼働中は起動時刻を固定し、再起動ごとに新しい値を保持する。
        this.serverStartTime = System.currentTimeMillis();
    }

    /**
     * サーバー起動前にスポーンした列車に対応する発生回を飛ばし、次の表示項目を設定します。
     * 逆算に必要な記録がない場合は、その項目を有効な候補として扱います。
     * @return 実際に次の表示項目を設定したかどうか
     */
    public boolean resolve(String cStationName, ScheduledSignSet set) {
        if (!set.isValid() || set.isRecording()) {
            return false;
        }

        final var timer = set.getTimer();
        final var interval = timer.getInterval();
        final var actions = set.asList();
        if (actions.isEmpty() || interval <= 0) {
            set.setResolvedNextAction(null, Long.MAX_VALUE);
            return false;
        }

        final var currentTime = timer.currentTime();
        final var currentCycleBaseTime = timer.recentBaseTime();
        ScheduledSign selectedAction = null;
        long selectedOccurrenceTime = Long.MAX_VALUE;
        var hasResolvedData = false;

        for (var action : actions) {
            var occurrenceTime = currentCycleBaseTime + action.getScheduletime();
            if (action.getScheduletime() <= currentTime) {
                occurrenceTime += interval;
            }

            final var spawnTimeBounds = getSpawnTimeBounds(cStationName, action, occurrenceTime);
            // spawnTimeBoundsの計算ができる場合はこれを使う価値があるので、
            // それを戻り値で示すために記録
            if (spawnTimeBounds != null)
                hasResolvedData = true;

            if (spawnTimeBounds != null && spawnTimeBounds.latestPossibleSpawnTime() < serverStartTime) {
                // この項目の発生回は起動前にスポーン済み。最初の発生回が起動後になるまで周期を進める。
                final var cyclesToAdvance = ceilDiv(
                    serverStartTime - spawnTimeBounds.latestPossibleSpawnTime(),
                    interval
                );
                occurrenceTime += cyclesToAdvance * interval;
            }

            if (occurrenceTime < selectedOccurrenceTime) {
                selectedAction = action;
                selectedOccurrenceTime = occurrenceTime;
            }
        }

        if (selectedOccurrenceTime != Long.MAX_VALUE && hasResolvedData) {
            // 実際に再計算した内容を設定してるのはここだけ
            set.setResolvedNextAction(selectedAction, selectedOccurrenceTime);
            return true;
        }
        return false;
    }

    /**
     * TrainRecordIndexが指す駅通過記録と駅オフセットから、対応するスポーン時刻の範囲を逆算します。
     * nullは必要な情報が不足しており、起動前スポーンと断定できないことを表します。
     */
    private SpawnTimeBounds getSpawnTimeBounds(
        String cStationName,
        ScheduledSign sign,
        long arrivalOccurrenceTime
    ) {
        final var internalName = sign.getTrainInternalName();
        final var trainRecordIndex = sign.getTrainRecordIndex();
        if (internalName == null || trainRecordIndex < 0) {
            return null;
        }

        final var trainRecord = trainRecordStore.get(internalName);
        if (trainRecord == null || trainRecordIndex >= trainRecord.asList().size()) {
            return null;
        }

        final var recordEntry = trainRecord.asList().get(trainRecordIndex);
        final var record = recordEntry.getTrainRecord();
        if (!"cstation_leave".equals(record.getActionType())
            || !record.isActed()
            || !cStationName.equals(record.getSignName())) {
            return null;
        }

        final var secondsOffset = sign.getSecondsOffset();

        final var offsetMillis = secondsOffset * 1000L;

        var rawArrivalTime = arrivalOccurrenceTime - offsetMillis;

        // 到着時刻は秒単位で切り捨てられるため、スポーン時刻には最大999msの幅がある。
        final var earliestSpawnTime = rawArrivalTime - recordEntry.getRecordedAt();
        final var latestSpawnTime = earliestSpawnTime + ARRIVAL_TIME_PRECISION_MILLIS - 1;
        return new SpawnTimeBounds(earliestSpawnTime, latestSpawnTime);
    }

    private long ceilDiv(long value, long divisor) {
        return Math.floorDiv(value - 1, divisor) + 1;
    }

    private record SpawnTimeBounds(long earliestPossibleSpawnTime, long latestPossibleSpawnTime) { }
}
