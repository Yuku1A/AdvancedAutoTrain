package io.github.yuku1a.advancedautotrain.arrivallist;

import io.github.yuku1a.advancedautotrain.schedaction.ScheduledAction;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.HashMap;
import java.util.Map;

/**
 * 看板に表示される発車予定を表します。
 */
public class ScheduledSign extends ScheduledAction implements ConfigurationSerializable {
    /**
     * 削除用。通常のScheduledSignとして利用しないでください
     * @param scheduletime アクションの予定時刻
     */
    ScheduledSign(long scheduletime) {
        this(scheduletime, null);
    }

    /**
     * @param scheduletime アクションの予定時刻
     * @param trainName 列車の名前
     */
    public ScheduledSign(long scheduletime, String trainName) {
        this(scheduletime, trainName, null);
    }

    /**
     * @param scheduletime アクションの予定時刻
     * @param trainName 列車の名前
     * @param trainDescription 列車の説明
     */
    public ScheduledSign(long scheduletime, String trainName, String trainDescription) {
        this(scheduletime, trainName, trainDescription, null, -1);
    }

    /**
     * @param scheduletime アクションの予定時刻
     * @param trainName 列車の名前
     * @param trainDescription 列車の説明
     * @param trainInternalName 列車のAATの他の機能(TrainPresetなど)での設定名
     * @param trainRecordIndex TrainRecordでのインデックス
     */
    public ScheduledSign(long scheduletime, String trainName, String trainDescription, String trainInternalName, int trainRecordIndex) {
        this(scheduletime, trainName, trainDescription, trainInternalName, trainRecordIndex, 0);
    }

    /**
     * @param scheduletime アクションの予定時刻
     * @param trainName 列車の名前
     * @param trainDescription 列車の説明
     * @param trainInternalName 列車のAATの他の機能(TrainPresetなど)での設定名
     * @param trainRecordIndex TrainRecordでのインデックス
     * @param secondsOffset TrainRecordに対する記録のオフセット
     */
    public ScheduledSign(long scheduletime, String trainName, String trainDescription, String trainInternalName, int trainRecordIndex, long secondsOffset) {
        super(scheduletime);
        this.trainName = trainName;
        this.trainDescription = trainDescription;
        this.trainInternalName = trainInternalName;
        this.trainRecordIndex = trainRecordIndex;
        this.secondsOffset = secondsOffset;
    }

    /**
     * 内部で保持する実際の列車の名前
     * @return 内部で保持する実際の列車の名前、ない場合null
     */
    public String getTrainInternalName() { return trainInternalName; }
    private final String trainInternalName;

    /**
     * 表示される列車の名前
     * @return 表示される列車の名前
     */
    public String getTrainName() { return trainName; }
    private final String trainName;

    /**
     * 列車の詳細な説明
     * @return 列車の詳細な説明、ない場合null
     */
    public String getTrainDescription() { return trainDescription; }
    private final String trainDescription;

    /**
     * TrainInternalNameが指すTrainRecordのIndex。-1は無効
     * @return TrainInternalNameが指すTrainRecordのIndex。-1は無効
     */
    public int getTrainRecordIndex() { return trainRecordIndex; }
    private final int trainRecordIndex;

    /**
     * TrainRecordに対するオフセット(整数秒単位)
     * @return TrainRecordに対するオフセット
     */
    public long getSecondsOffset() { return secondsOffset; }
    private final long secondsOffset;

    public static ScheduledSign deserialize(Map<String, Object> map) {
        var time = Long.parseLong((String) map.get("time"));
        var name = (String) map.get("name");
        var desc = (String) map.get("desc");
        var internalname = (String) map.get("internalname");
        final var trainRecordIndexObj = map.get("trainRecordIndex");
        final var trainRecordIndex = (trainRecordIndexObj != null) ? (int) trainRecordIndexObj : -1;
        final var secondsOffsetObj = map.get("secondsOffset");
        final var secondsOffset = (secondsOffsetObj != null) ? Long.parseLong((String) secondsOffsetObj) : 0;
        return new ScheduledSign(time, name, desc, internalname, trainRecordIndex, secondsOffset);
    }

    @Override
    public Map<String, Object> serialize() {
        var map = new HashMap<String, Object>();
        map.put("name", trainName);
        map.put("desc", trainDescription);
        map.put("time", String.valueOf(getScheduletime()));
        map.put("internalname", trainInternalName);
        map.put("trainRecordIndex", trainRecordIndex);
        map.put("secondsOffset", String.valueOf(secondsOffset));
        return map;
    }
}
