package io.github.yuku1a.advancedautotrain.schedaction;

import io.github.yuku1a.advancedautotrain.Advancedautotrain;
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
 * 予定された複数のアクションを表現します。<br>
 * このクラスは実際にはConfigurationSerializableとしては機能しません。<br>
 * deserialize()などを実装してください。
 */
public abstract class ScheduledActionSet<T extends ScheduledAction> implements TimerListener, ConfigurationSerializable {

    /**
     * 次のタスクの予定時刻までの時間を計算します。
     * @return 次のタスクまでの時間、異常であったり停止されていればMAX_VALUE
     */
    public long remaining() {
        // immediateは計算せずに実行できるので0で返す
        if (immediate){
            long immremain = immediateTime - System.currentTimeMillis();
            if (immremain < 0)
                return 0;
            else
                return immremain;
        }

        // ちゃんと有効化されていないなら異常値を返す
        if (!isValid())
            return Long.MAX_VALUE;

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
        // immediateが設定してあったら、
        // 時間に合わない可能性が高いので
        // 再計算する(再計算の過程でimmediateが解除される)
        if (immediate)
            reCalculate();

        // pause時は再計算もされずnextActionがnullなのでやらない
        if (!isValid())
            return;

        nextAction = as(findNextActionAfter(set, nextAction));
    }

    /**
     * nextActionを再計算します。
     */
    public void reCalculate() {
        // immediateが設定してあったら元に戻す
        if (immediate)
            resetImmediate();

        // 正常じゃなければ蹴る
        if (!isValid())
            return;

        nextAction = as(findNextActionForCurrentTime(set, timer));
    }

    /**
     * 任意のアクションをこのクラスから<br>
     * 即座に実行するように設定します。
     * @param action アクション
     */
    public void setImmediate(T action) {
        immediate = true;
        immediateTime = System.currentTimeMillis() + 10000;
        nextAction = action;
    }

    private void resetImmediate() {
        immediate = false;
        immediateTime = Long.MAX_VALUE;
        nextAction = null;
    }

    private boolean immediate = false;
    private long immediateTime = Long.MAX_VALUE;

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
    @SuppressWarnings("unchecked")
    public List<T> asList() {
        return (List<T>) List.copyOf(set);
    }

    /**
     * アクションの予定を削除します。
     * @param actionTime アクションが予定されている時刻
     */
    public void remove(long actionTime) {
        set.remove(new ScheduledAction(actionTime));
        reCalculate();
    }

    /**
     * アクションの予定を追加します。
     * @param action アクション
     */
    public void add(T action) {
        set.add(action);
        reCalculate();
    }
    private final NavigableSet<ScheduledAction> set;
    /**
     * 次のアクションを取得します。
     * @return 次のアクション。クラス生成時に空のコレクションが登録されていればnull
     */
    public T getNextAction() {
        return nextAction;
    }
    private T nextAction = null;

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
    public ScheduledActionSet(Collection<T> collection, String operationTimer) {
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
    public ScheduledActionSet(String operationTimer) {
        this(Collections.emptySet(), operationTimer);
    }

    @Override
    public void onTimerModify() {
        reCalculate();
    }

    @SuppressWarnings("unchecked")
    private T as(ScheduledAction o) {
        return (T) o;
    }

    @Override
    public Map<String, Object> serialize() {
        var map = new HashMap<String, Object>();
        map.put("list", asList());
        map.put("timer", getTimerkey());
        return map;
    }
}
