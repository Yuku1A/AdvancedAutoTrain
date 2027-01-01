package io.github.yuku1a.advancedautotrain.lspawn;

import com.bergerkiller.bukkit.common.utils.BlockUtil;
import com.bergerkiller.bukkit.tc.offline.sign.OfflineSign;
import com.bergerkiller.bukkit.tc.rails.RailLookup;
import com.bergerkiller.bukkit.tc.signactions.SignActionType;
import com.bergerkiller.bukkit.tc.signactions.spawner.SpawnSignManager;
import io.github.yuku1a.advancedautotrain.Advancedautotrain;
import io.github.yuku1a.advancedautotrain.TrackedFakeSignimpl;
import io.github.yuku1a.advancedautotrain.namedtrain.NamedTrainSpawnEvent;

public class LSpawnSign {
    private final Advancedautotrain plugin;
    private OfflineSign offlineSign;
    private String firstLine;
    private String secondLineOptions;
    private String spawnListName;
    private ScheduledSpawnSet spawnList;
    private ChunkHolderFromOffilineSign chunkHolder = null;

    public LSpawnSign(Advancedautotrain plugin, OfflineSign offlineSign) {
        this.plugin = plugin;
        this.offlineSign = offlineSign;
        this.selfParse();
    }

    /**
     * 現在実行すべき動作があるかチェックします。
     */
    public void checkTime() {
        if (spawnList == null) {
            // 看板の設置時に登録されていなくてもこれで復帰できる
            // たぶん多少重い
            spawnList = plugin.getSpawnListStore().get(this.spawnListName);
            return;
        }

        var remaining = spawnList.remaining();

        // 正常に動作していない
        if (remaining == Long.MAX_VALUE)
            return;

        // SpawnSignManager.UpdateTask.run()と同じような挙動にしたい
        if (remaining > SpawnSignManager.SPAWN_LOAD_DEBOUNCE)
            unloadChunk();
        else if (remaining == 0)
            spawn();
        else if (remaining < SpawnSignManager.SPAWN_WARMUP_TIME)
            warmUp();
    }

    /**
     * OfflineSignから情報をアップデートします。
     */
    public void updateState(OfflineSign offlineSign) {
        this.offlineSign = offlineSign;
        this.selfParse();
    }

    private void spawn() {
        // warmUp()でチャンクがロードされていない場合諦める
        if (chunkHolder == null)
            return;

        if (!chunkHolder.isLoaded())
            return;

        // 各種情報の取得のためにnextActionを取得
        final var nextSpawn = spawnList.getNextAction();
        final var spawnTrainName = nextSpawn.getSpawnTrainName();

        // 使用するsavedTrainの名前を取得する
        String savedTrainName;
        final var trainPreset = plugin.getTrainPresetStore().get(spawnTrainName);
        if (trainPreset == null) {
            savedTrainName = spawnTrainName;
        } else {
            final var origSavedTrainName = trainPreset.getSavedTrainName();
            savedTrainName = origSavedTrainName != null ? origSavedTrainName : spawnTrainName;
        }

        // ロードされているのでここでFakeSignを作る
        var signBlock = offlineSign.getLoadedBlock();
        var rail = RailLookup.discoverRailPieceFromSign(signBlock);
        var fakesign = new TrackedFakeSignimpl(rail, BlockUtil.getFacing(signBlock));
        fakesign.setLine(0, firstLine);
        fakesign.setLine(1, "spawn" + secondLineOptions);
        fakesign.setLine(2, savedTrainName);

        // 実行
        var event = fakesign.createEvent(SignActionType.REDSTONE_ON);
        var spawnSign = plugin.getTrainCarts().getSpawnSignManager().create(event);
        final var spawnedTrain = plugin.getLSpawnSignManager().captureSpawn(() -> spawnSign.spawn(event));
        if (spawnedTrain == null) {
            plugin.getLogger().warning("LSpawn did not capture a spawned train for " + spawnTrainName);
        } else {
            plugin.getServer().getPluginManager().callEvent(
                new NamedTrainSpawnEvent(spawnTrainName, spawnedTrain)
            );
        }
        spawnList.forward();
    }

    /**
     * 保持しているチャンクがあった場合アンロードします。
     */
    public void unloadChunk() {
        if (chunkHolder != null)
            chunkHolder.unloadChunk();
    }

    private void warmUp() {
        if (chunkHolder == null) {
            chunkHolder = new ChunkHolderFromOffilineSign(offlineSign);
        }

        chunkHolder.loadChunk();
    }

    private void selfParse() {
        firstLine = offlineSign.getLine(0);
        var secondLine = offlineSign.getLine(1);
        var index = secondLine.indexOf(" ");
        if (index == -1)
            secondLineOptions = "";
        else
            secondLineOptions = secondLine.substring(index);
        spawnListName = offlineSign.getLine(2);
        this.spawnList = plugin.getSpawnListStore().get(this.spawnListName);
    }

}
