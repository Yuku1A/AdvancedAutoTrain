package io.github.yuku1a.advancedautotrain.arrivallist;

import io.github.yuku1a.advancedautotrain.Advancedautotrain;
import io.github.yuku1a.advancedautotrain.schedaction.OperationTimer;
import io.github.yuku1a.advancedautotrain.schedaction.ScheduledAction;
import io.github.yuku1a.advancedautotrain.schedaction.TimerListener;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

import static io.github.yuku1a.advancedautotrain.schedaction.ScheduledActionUtils.*;

/**
 * 看板に表示される発車予定の集まりです。
 */
public class ScheduledSignSet implements TimerListener, ConfigurationSerializable {

    private boolean recording = false;
    private long recordOffset = -2;

    @SuppressWarnings("unchecked")
    public static ScheduledSignSet deserialize(Map<String, Object> map) {
        var list = (List<ScheduledSign>)map.get("list");
        var timer = (String) map.get("timer");
        return new ScheduledSignSet(list, timer);
    }

    /**
     * 時刻の記録を実行しているかどうか
     * @return 時刻の記録を実行しているかどうか
     */
    public boolean isRecording() {
        return recording;
    }

    /**
     * 記録の時間のオフセット
     * @return 記録の時間のオフセット
     */
    public long getRecordOffset() {
        return recordOffset;
    }

    /**
     * 時刻の記録をするかどうかを切り替えます
     */
    public void toggleRecord() {
        toggleRecord(recordOffset);
    }

    /**
     * 時刻の記録をするかどうかを切り替えます
     * @param recordOffset 記録の時間のオフセット
     */
    public void toggleRecord(long recordOffset) {
        this.recordOffset = recordOffset;
        recording = !recording;
    }

    /**
     * 次のタスクの予定時刻までの時間を計算します。
     * @return 次のタスクまでの時間、異常であったり停止されていればMAX_VALUE
     */
    public long remaining() {
        // ちゃんと有効化されていないなら異常値を返す
        if (!isValid())
            return Long.MAX_VALUE;

        if (nextAction == null)
            return Long.MAX_VALUE;

        if (resolvedNextActionTime != Long.MAX_VALUE)
            return Math.max(0, resolvedNextActionTime - System.currentTimeMillis());

        final long remain = calculaateRemaining(set, nextAction, timer);

        // 猶予があるならそのまま返す
        if (remain > 0)
            return remain;
        // 遅れている場合は1.5秒以内なら0で返す
        if (remain > -1500)
            return 0;
        // 1.5秒以上遅れている場合はなかったことにして次のアクションのremainingを返す
        forward();
        return remaining();
    }

    /**
     * nextActionを一つ進めます。
     */
    public void forward() {
        // pause時は再計算もされずnextActionがnullなのでやらない
        if (!isValid())
            return;

        resolvedNextActionTime = Long.MAX_VALUE;
        nextAction = as(findNextActionAfter(set, nextAction));
    }

    /**
     * nextActionを再計算します。
     */
    public void reCalculate() {
        // 正常じゃなければ蹴る
        if (!isValid())
            return;

        resolvedNextActionTime = Long.MAX_VALUE;
        nextAction = as(findNextActionForCurrentTime(set, timer));
    }


    /**
     * このクラスが正常かどうか
     * @return このクラスが正常かどうか
     */
    public boolean isValid() {
        if (paused)
            return false;
        return timer != null;
    }

    /**
     * このセットからアクションが取得されるのを一時停止します。
     */
    public void pause() {
        if (paused)
            return;

        paused = true;
        resolvedNextActionTime = Long.MAX_VALUE;
        nextAction = null;
    }

    /**
     * このセットからアクションが取得されるのが一時停止されている場合、再開します。
     */
    public void resume() {
        if (!paused)
            return;

        paused = false;
        reCalculate();
    }
    private boolean paused = false;

    /**
     * このセットを有効化します。<br>
     * OperationTimerの読み込みが完了して以降いつでも実行できます。
     * @param plugin このクラスを実装するプラグイン
     * @return 有効化が成功したかどうか
     */
    public boolean enable(Advancedautotrain plugin) {
        this.timer = plugin.getOperationTimerStore().get(timerkey);
        if (isValid()) {
            timer.registerActionSet(this);
            reCalculate();
        }
        return isValid();
    }

    /**
     * このセットに格納されている要素の一覧をリストとして取得します。
     * @return 変更不可能なリスト
     */
    public List<ScheduledSign> asList() {
        return List.copyOf(set);
    }

    /**
     * アクションの予定を削除します。
     * @param actionTime アクションが予定されている時刻
     */
    public void remove(long actionTime) {
        set.remove(new ScheduledSign(actionTime));
        reCalculate();
    }

    /**
     * アクションの予定を追加します。
     * @param action アクション
     */
    public void add(ScheduledSign action) {
        set.add(action);
        reCalculate();
    }
    private final NavigableSet<ScheduledSign> set;
    /**
     * 次のアクションを取得します。
     * @return 次のアクション。クラス生成時に空のコレクションが登録されていればnull
     */
    public ScheduledSign getNextAction() {
        return nextAction;
    }
    private ScheduledSign nextAction = null;

    /**
     * Resolverが周期をまたいだ次の発生回を設定します。
     * @param nextAction 次のScheduledSign
     * @param occurrenceTime 次の発生時刻(エポックミリ秒)
     */
    public void setResolvedNextAction(ScheduledSign nextAction, long occurrenceTime) {
        this.nextAction = nextAction;
        this.resolvedNextActionTime = nextAction == null ? Long.MAX_VALUE : occurrenceTime;
    }
    private long resolvedNextActionTime = Long.MAX_VALUE;

    /**
     * このセットが基準としているタイマーを取得します。
     * @return このセットが基準としているタイマー
     */
    public OperationTimer getTimer() {
        return timer;
    }
    private OperationTimer timer = null;

    /**
     * このセットが基準とするタイマーの名前を取得します。
     * @return このセットが基準とするタイマーの名前
     */
    public String getTimerkey() {
        return timerkey;
    }
    private final String timerkey;

    /**
     * 既存のScheduledActionのリストからScheduledActionSetを生成します。
     * @param operationTimer 基準とするタイマー
     * @param collection 既存のScheduledActionのコレクション
     */
    public ScheduledSignSet(Collection<ScheduledSign> collection, String operationTimer) {
        // 渡されたCollectionから生成する
        set = new TreeSet<>(collection);

        // 仕方なくkeyのみ
        timerkey = operationTimer;

        // 何もないとバグるので入れる
        // できればコンストラクタに例外をつけたいが呼び出し側がめんどいのでやめ
        if (!set.isEmpty())
            nextAction = as(set.first());
    }

    /**
     * 新規にScheduledActionSetを生成します。
     * @param operationTimer 基準とするタイマー
     */
    public ScheduledSignSet(String operationTimer) {
        this(Collections.emptySet(), operationTimer);
    }

    @Override
    public void onTimerModify() {
        reCalculate();
    }

    private ScheduledSign as(ScheduledAction o) {
        return (ScheduledSign) o;
    }

    @Override
    public Map<String, Object> serialize() {
        var map = new HashMap<String, Object>();
        map.put("list", asList());
        map.put("timer", getTimerkey());
        return map;
    }
}
