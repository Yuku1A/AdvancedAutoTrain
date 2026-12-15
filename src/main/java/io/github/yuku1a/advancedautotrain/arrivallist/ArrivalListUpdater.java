package io.github.yuku1a.advancedautotrain.arrivallist;

import com.bergerkiller.bukkit.sl.API.Variables;
import com.bergerkiller.bukkit.tc.ArrivalSigns;

public class ArrivalListUpdater {
    /**
     * 指定されたCStation名とScheduledSignSetによるArrivalListの表示の計算と更新の両方を行います。
     * @param cStationName CStationの名前
     * @param set ScheduledSignSet
     * @param resolver 計算用オブジェクト
     */
    public static void updateArrivalSign(String cStationName, ScheduledSignSet set, ArrivalListStateResolver resolver) {
        // サーバー再起動や時刻変更後も、起動前にスポーン済みの便を表示しない。
        final var resolved = resolver.resolve(cStationName, set);

        // 専用の再計算を行ったあとは触ってはいけないが、
        // resolvedがfalseであるということは再計算を行っていないので
        // 従前の動作を引き継ぐためここで汎用の再計算をする
        if (!resolved) {
            set.reCalculate();
        }

        // 空じゃないかどうか確認
        if (set.getNextAction() == null)
            return;

        // remaining()は通常の場合ではnextActionについて副作用がある。
        final var remain = set.remaining();
        // MAX_VALUEの場合はなにかがおかしいので処理しない
        if (remain == Long.MAX_VALUE)
            return;
        // actionとして次のScheduledSignを取得
        final var nextArrival =  set.getNextAction();

        refreshDisplay(cStationName, nextArrival, remain);
    }

    /**
     * ArrivalSignの表示の更新を行います。
     * @param cStationName 更新を行うCStationの名前
     * @param nextArrival 次に表示する列車のScheduledSign
     * @param remaining 到着までの残り時間
     */
    public static void refreshDisplay(String cStationName, ScheduledSign nextArrival, long remaining) {
        if (nextArrival == null)
            return;

        // こいつがあれば動かせるらしい
        var timesign = ArrivalSigns.getTimer(cStationName);
        if (timesign == null)
            return;

        timesign.duration = remaining;
        timesign.trigger();
        timesign.update();

        // Variableを取る
        var variablename = Variables.get(cStationName + "N");
        if (variablename == null)
            return;

        var variabledesc = Variables.get(cStationName + "D");
        if (variabledesc == null)
            return;

        // 設定
        variablename.set(nextArrival.getTrainName());
        variabledesc.set(nextArrival.getTrainDescription());

        // おわり
    }
}
