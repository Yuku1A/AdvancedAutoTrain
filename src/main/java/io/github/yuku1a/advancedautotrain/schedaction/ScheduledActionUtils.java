package io.github.yuku1a.advancedautotrain.schedaction;

import java.util.NavigableSet;

public class ScheduledActionUtils {

    /**
     * pendingActionまでの残り時間を計算します。
     * @param actions ScheduledActionのSet
     * @param pendingAction 実行する予定のScheduledAction
     * @param timer OPTimer
     * @return pendingActionまでの残り時間。ミリ秒単位で、マイナスの場合はすでに過ぎている
     */
    public static <T extends ScheduledAction> long calculaateRemaining(NavigableSet<T> actions, T pendingAction, OperationTimer timer) {
        // 要素が0の場合計算をしない
        if (actions.isEmpty())
            return Long.MAX_VALUE;

        // 時刻と周期の取得
        var currentTime = timer.currentTime();
        var interval = timer.getInterval();

        if (actions.first().equals(pendingAction)) {
            // 最初のタスクが選択されている
            // つまり最後のタスクを通過している状態
            if (actions.size() == 1) {
                // 1個だと猶予がないとスキップされてしまう
                if (actions.last().getScheduletime() < currentTime - 1500) {
                    // タスクが実行されてから終わりまでの間
                    return passedTime(interval, currentTime, pendingAction.getScheduletime());
                } else {
                    // 0からタスクまでの間
                    return normalTime(currentTime, pendingAction.getScheduletime());
                }
            } else {
                // 2個以上あってここに来た場合適切にforwardされているので
                // 普通に判定できる
                if (actions.last().getScheduletime() < currentTime) {
                    // 最後のタスクから終わりまでの間
                    return passedTime(interval, currentTime, pendingAction.getScheduletime());
                } else {
                    // 0から最初のタスクまでの間
                    return normalTime(currentTime, pendingAction.getScheduletime());
                }
            }
        } else {
            // 普通の状態
            // 普通に計算する
            // 周期の予定時刻との差を計算
            return normalTime(currentTime, pendingAction.getScheduletime());
        }
    }

    // 最後のタスクを通過した場合
    // 周期の残り時間+最初のタスクの予定時刻
    private static long passedTime(long interval, long currentTime, long scheduleTime) {
        return (interval - currentTime) + scheduleTime;
    }

    // 普通に計算する
    // 周期の予定時刻との差を計算
    private static long normalTime(long currentTime, long scheduleTime) {
        return scheduleTime - currentTime;
    }

    /**
     * 現在の状態から次のScheduledActionを計算します。
     * @param actions ScheduledActionのSet
     * @param timer OperationTimer
     * @return 次のScheduledAction、空だったらnull
     */
    public static <T extends ScheduledAction> T findNextActionForCurrentTime(NavigableSet<T> actions, OperationTimer timer) {
        final var set = asSet(actions);

        // 中身がなければ計算のしようがない
        if (set.isEmpty())
            return null;

        // currentTimeを取得
        var currentTime = timer.currentTime();

        // セットの最後の時間より後ろだったら最初のオブジェクトをセットする
        if (set.last().getScheduletime() <= currentTime) {
            return as(set.first());
        }

        // そうでないなら現在時刻の次にあるオブジェクトをセット
        return as(set.higher(new ScheduledAction(currentTime)));
    }

    /**
     * 指定されたcurrentActionの次のScheduledActionを検索します。
     * @param actions ScheduledActionのSet
     * @param currentAction 現在のScheduledAction
     * @return 次のScheduledAction、空だったらnull
     */
    public static <T extends ScheduledAction> T findNextActionAfter(NavigableSet<T> actions, T currentAction) {
        if (actions.isEmpty())
            return null;

        // nextActionがセットの最後だったら最初に戻る
        if (actions.last().getScheduletime() == currentAction.getScheduletime()) {
            return actions.first();
        }

        // そうでないなら今のnextActionの一つ次をnextActionへ
        return actions.higher(currentAction);
    }

    @SuppressWarnings("unchecked")
    private static <T extends  ScheduledAction> NavigableSet<ScheduledAction> asSet(NavigableSet<T> actions) {
        return (NavigableSet<ScheduledAction>) actions;
    }

    @SuppressWarnings("unchecked")
    private static <T extends ScheduledAction> T as(ScheduledAction o) {
        return (T) o;
    }
}
