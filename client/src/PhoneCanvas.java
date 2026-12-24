import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;
import javax.microedition.rms.RecordStore;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * Native-resolution, low-memory MIDP renderer. All positions use a 320x240
 * layout.
 */
final class PhoneCanvas extends Canvas implements Runnable, Battle.SpawnGround {
    final GunnyMIDlet app;
    final boolean lite;
    final GameEntry entry = new GameEntry(this);
    CombatTracker offlineCombat;
    final GiftBag gifts = new GiftBag(this);
    final EconomyInventory economy = new EconomyInventory(this);
    final OfflineDungeon offlineDungeon = new OfflineDungeon(this);
    final QuestScreen quests = new QuestScreen(this);
    final HomeScreen home = new HomeScreen(this);
    final Ranking793 ranking = new Ranking793(this);
    final ArenaScreen arena=new ArenaScreen(this);
    final ForgeScreen forge = new ForgeScreen(this);
    final StoneShop stoneShop = new StoneShop(this);
    DungeonScreen dungeon;
    int economySequence;

    String nextEconomyKey() {
        return "g780-" + System.currentTimeMillis() + "-" + (++economySequence) + "-" + Math.abs(game.rand(1000000));
    }

    OnlineClient net;

    volatile boolean offlineTest;
    int testSavedMask, testSavedOwned, testSavedWeapon;
    boolean testSavedAim;

    void startOfflineTest() {
        if (onlineAccount() || net.inBattle || net.busy || net.pending.length() > 0 || net.operation.length() > 0
                || net.wake.waiting || resetPending)
            return;
        if (!offlineTest) {
            testSavedMask = wornMask;
            testSavedOwned = owned;
            testSavedWeapon = equipped;
            testSavedAim = game.cheatAim;
            offlineTest = true;
        }
        if (!enabledWeapon(equipped))
            equipped = 0;
        wornMask |= 1;
        for (int i = 0; i < ACTIVE_WEAPONS.length; i++)
            owned |= 1 << ACTIVE_WEAPONS[i];
        game.cheatAim = false;
        net.startupTried = true;
        net.auth.clearEditor();
        net.auth.releaseArt();
        training = false;
        offlineDungeon.active = false;
        twoPlayers = false;
        allyMode = 0;
        chosenAllyBot = -1;
        randomMap = false;
        selectedMap = 0;
        turnSeconds = 12;
        popup.opened = false;
        popup.resumeOffline();
        presentation.settings = false;
        presentation.showFps = true;
        held = fireKey = 0;
        game.charging = false;
        frameGap.reset();
        loadingRequested = true;
        resetPending = true;
    }

    void finishOfflineTest() {
        if (!offlineTest)
            return;
        offlineTest = false;
        wornMask = testSavedMask;
        owned = testSavedOwned;
        equipped = testSavedWeapon;
        game.cheatAim = testSavedAim;
        net.loginForm(false);
    }

    boolean onlineBattle() {
        return net != null && net.inBattle;
    }

    boolean onlineAccount() {
        return net != null && net.logged;
    }

    int experience, offlineExperience, serverRank;
    int shoppingMoney, wornMask = 3;
    int hiddenAccessories;
    int visualMask(){return AppearanceVisibility.visualMask(wornMask,hiddenAccessories);}
    final ShopInventory inventory = new ShopInventory(this);
    final ShopScreen shop = new ShopScreen(this);
    final BagScreen bag = new BagScreen(this);
    final PetBattleArt petBattle = new PetBattleArt(this);
    final PlayerHitPresentation hitReactions=new PlayerHitPresentation(this);
    final PetAccount pets = new PetAccount(this);
    final JewelryAccount jewels = new JewelryAccount(this);
    final RoomLoadout loadout = new RoomLoadout(this);
    final Battle game = new Battle(this);
    final MapPicker maps = new MapPicker(this);
    int turnSeconds = 12;
    Thread loop;
    volatile boolean running, alive = true;
    int s = 1, ox, oy, cameraX, cameraY, map, selectedMap, menuSelection, propSelection;
    boolean freeCamera, cameraReturning, cameraOnPlayer;
    int cameraHeld, cameraActor = -1;
    int cameraTurn = -1, impactCameraX, impactCameraY, shotCameraGap, shotCameraVX, shotCameraVY;
    boolean shotCameraHeld, shotCameraFlying, slowShotReturn;
    int mode = 0; // 0 lobby, 1 battle, 2 pause, 3 tools, 4 help, 5 result
    int muzzleTicks;
    volatile int loadTicks;
    int allyMode, chosenAllyBot = -1, botChoice, mapCursor;
    boolean loadingRequested, randomMap = true;
    static final String[] BOT_NAMES = BotRoster.NAMES;
    static final int[] BOT_SKINS = BotRoster.SKIN, BOT_WEAPONS = BotRoster.WEAPON;
    static final int[] LOOK_ORDER = { 0, 3, 2, 4, 1, 5 };
    // HF84: source body-space neck line, derived from the native face cells.
    static final int[] HAIR_NECK = { 29, 35, 35, 35, 35, 35, 35, 35, 35, 35, 27, 27, 27, 27, 27, 27, 27, 26, 26, 26, 27,
            27, 27, 27, 27, 29, 34 };

    int hairNeck(int anim) {
        return HAIR_NECK[Math.max(0, Math.min(HAIR_NECK.length - 1, anim))];
    }

    void hairPart(Image art, int cell, int x, int y, boolean flip, int neck, boolean back) {
        if (art == null)
            return;
        boolean wide = art.getHeight() == 48 * s;
        int w = wide ? 48 : 32, h = wide ? 48 : 40;
        int offset = wide ? 4 : 0, cut = Math.max(0, Math.min(h, neck + offset));
        int from = back ? cut : 0, to = back ? h : cut;
        if (to <= from)
            return;
        g.drawRegion(art, cell * w * s, from * s, w * s, (to - from) * s,
                flip ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE,
                ox + (x - (wide ? 8 : 0)) * s, oy + (y - offset + from) * s, Graphics.TOP | Graphics.LEFT);
    }

    void drawLookLayers(Image[] layers, int anim, int x, int y, boolean flip) {
        int cell = actorCell(anim, true), neck = hairNeck(anim);
        hairPart(layers[2], cell, x, y, flip, neck, true);
        for (int i = 0; i < LOOK_ORDER.length; i++) {
            int k = LOOK_ORDER[i];
            if (k == 2)
                hairPart(layers[k], cell, x, y, flip, neck, false);
            else
                part(layers[k], cell * 32, 0, 32, 40, x, y, flip);
        }
    }

    void standHair(Image art, int x, int y, boolean back) {
        if (art == null)
            return;
        int w = art.getWidth(), h = art.getHeight(), cut = h * 3 / 5, from = back ? cut : 0, to = back ? h : cut;
        if (to > from)
            g.drawRegion(art, 0, from, w, to - from, Sprite.TRANS_NONE, ox + x * s, oy + y * s + from,
                    Graphics.TOP | Graphics.LEFT);
    }

    void stampLookLayers(Image[] layers, int anim, boolean flip) {
        int cell = actorCell(anim, true), neck = hairNeck(anim);
        Image hair = layers[2];
        int cut = neck + (hair != null && hair.getHeight() == 48 * s ? 4 : 0);
        stampSlopeRows(hair, cell, flip, cut, 48);
        for (int i = 0; i < LOOK_ORDER.length; i++) {
            int k = LOOK_ORDER[i];
            if (k == 2)
                stampSlopeRows(hair, cell, flip, 0, cut);
            else
                stampSlopeLayer(layers[k], cell, flip);
        }
    }

    final OfflineLobby offlineLobby = new OfflineLobby(this);
    final int[] localBotIds = { -1, -1, -1, -1, -1, -1 };

    int botSex(int id) {
        return BotRoster.SEX[id];
    }

    int botSkin(int id) {
        return BotRoster.SKIN[id];
    }

    int botWeapon(int id) {
        return BotRoster.WEAPON[id];
    }

    void toggleRoomSlot() {
        allyMode = allyMode == 0 ? 2 : 0;
        chosenAllyBot = -1;
        roomMate = null;
    }

    void setRoomControl(int value) {
        if (allyMode != value) {
            allyMode = value;
            chosenAllyBot = -1;
            roomMate = null;
        }
    }

    void toggleRoomControl() {
        setRoomControl(allyMode == 1 ? 2 : 1);
    }

    void inviteBot() {
        botChoice = chosenAllyBot < 0 ? 0 : chosenAllyBot;
        net.social.openOffline();
        mode = 15;
    }

    void chooseRoomBot() {
        chosenAllyBot = botChoice;
        if (allyMode == 0)
            allyMode = 1;
        roomMate = null;
        mode = 10;
    }

    void confirmRoomMap() {
        randomMap = mapCursor == 0;
        if (!randomMap)
            selectedMap = MapCatalog.fromChoice(mapCursor);
        mode = 10;
    }

    final Image[] actors = new Image[6], actorStand = new Image[6];
    final int[] actorSex = new int[6], actorSkin = new int[6];
    Image versusBg, versusLogo, versusOK, versusMode, versusTime, versusDigits, pcFont, roomHost, roomReady, roomSelf,
            roomMate;
    final Image[] versusPortrait = new Image[6];

    boolean isLocalTurn() {
        if (quests.lab.active)
            return true;
        if (onlineBattle())
            return net.localTurn();
        return game.teams ? game.humanTurn() : game.active == 0;
    }

    // Presentation only: show firing controls while the local actor can aim.
    boolean battleControlsVisible() {
        if ((mode != 1 && mode != 3) || !isLocalTurn() || !game.input() || powShotPending || powCutinTicks > 0)
            return false;
        return !onlineBattle() || net.phase == 1 && !net.sequenceResync && !net.repairGround && !net.groundAwaiting
                && !net.departure.paused && !net.chunks.recovering && net.chunks.frames == null
                && !net.chunks.ownPending && !net.chunks.waitingForNext && (!net.replay.playing || net.replay.own);
    }

    int playerActor() {
        if (onlineBattle())
            return net.localTurn() ? game.active : net.myActor;
        return game.teams && isLocalTurn() ? game.active : 0;
    }

    String actorName(int i) {
        if (i < 0 || i >= game.unitCount)
            return "";
        if (game.units[i].npc > 0
                && (game.dungeonStage > 0 || offlineDungeon.active || onlineBattle() && net.roomKind == 3))
            return TribalRules.active(game) ? TribalRules.name(game.units[i].npc)
                    : AntCaveRules.name(game.units[i].npc, map == 7);
        if (onlineBattle())
            return i < net.names.length && net.names[i] != null ? net.names[i] : "";
        if (offlineDungeon.active && i > 0 && i % 2 == 0)
            return offlineDungeon.allyAt(i) >= 0 ? BOT_NAMES[offlineDungeon.allyAt(i)] : "";
        if (i > 0 && localBotIds[i] >= 0)
            return BOT_NAMES[localBotIds[i]];
        return i == 0 ? playerName
                : game.teams
                        ? (i == 2 && allyMode == 2 ? "Người 2"
                                : i == 2 && chosenAllyBot >= 0 ? BOT_NAMES[chosenAllyBot]
                                        : BOT_NAMES[(Math.max(0, game.units[i].botStyle) + (i % 2) * 4) % 8])
                        : training ? "Bia tập"
                                : BOT_NAMES[(Math.max(0, game.units[i].botStyle)
                                        + (i < actorSex.length ? actorSex[i] * 4 : 0)) % 8];
    }

    void actorAppearance(int i, int anim, int x, int y, boolean flip) {
        if (onlineBattle()) {
            net.actor(i, anim, x, y, flip);
            return;
        }
        if (i > 0 && actors[i] != null)
            part(actors[i], actorCell(anim, false) * 32, 0, 32, 40, x, y, flip);
        else
            appearance(i == 0 ? gender : 1 - gender, anim, x, y, flip);
    }

    final Image[] loadingHeroes = new Image[6];
    final int[] loadingWidths = new int[6];

    boolean loadingParticipant(int index) {
        return index >= 0 && index < 6 && index < game.unitCount
                && (onlineBattle() && net.roomKind == 3 ? index % 2 == 0 && net.present[index]
                        : game.units[index].npc == 0 && game.units[index].hp > 0);
    }

    int loadingTeam(int index) {
        int side = onlineBattle() && net.roomKind == 3 ? index % 2 : game.teams ? game.units[index].team : index;
        return !onlineBattle() && offlineLobby.match && offlineLobby.kind == 1 ? side ^ offlineLobby.localSide : side;
    }

    int[] loadingSlot(int actor) {
        int team = loadingTeam(actor), count = 0, leader = -1, rank = 0;
        for (int i = 0; i < game.unitCount && i < 6; i++)
            if (loadingParticipant(i) && loadingTeam(i) == team) {
                if (leader < 0)
                    leader = i;
                count++;
            }
        if (onlineBattle() && net.hostActor >= 0 && loadingParticipant(net.hostActor)
                && loadingTeam(net.hostActor) == team)
            leader = net.hostActor;
        if (!onlineBattle() && offlineLobby.match && !offlineLobby.own && team == loadingTeam(0)
                && loadingParticipant(2))
            leader = 2;
        if (onlineBattle())
            for (int i = 0; i < 6; i++)
                if (loadingParticipant(i) && loadingTeam(i) == team && (net.loadingLeaders & (1 << i)) != 0) {
                    leader = i;
                    break;
                }
        int center = team == 0 ? 75 : 244;
        if (count <= 1)
            return new int[] { center, 76, 92 };
        if (count == 2)
            return actor == leader ? new int[] { center - 24, 58, 80 } : new int[] { center + 30, 36, 52 };
        if (actor == leader)
            return new int[] { center, 50, 72 };
        for (int i = 0; i < actor; i++)
            if (i != leader && loadingParticipant(i) && loadingTeam(i) == team)
                rank++;
        return new int[] { center + (rank == 0 ? -48 : 48), 32, 48 };
    }

    boolean loadingReady(int actor) {
        if (!onlineBattle())
            return actor != 0 || localLoadingReady();
        if (net.controls[actor])
            return localLoadingReady();
        if (net.bots[actor])
            return true;
        return net.playerUiCap ? (net.loadingMask & (1 << actor)) != 0 : net.phase == 1;
    }

    boolean allLoadingReady() {
        for (int i = 0; i < game.unitCount && i < 6; i++)
            if (loadingParticipant(i) && !loadingReady(i))
                return false;
        return true;
    }

    boolean localLoadingReady() {
        return loadTicks >= 60 && vip.battleReady && (mode != 14 || presentation.battleAudioReady());
    }

    int loadingPercent() {
        return Math.min(localLoadingReady() ? 100 : 99, loadTicks * 100 / 60);
    }

    boolean canFinishLoading() {
        return localLoadingReady() && (!onlineBattle() || net.phase == 1);
    }

    void tickLoading() {
        if (mode == 14) {
            presentation.prepareMap(map);
            if (!onlineBattle() && popup.pausedOffline)
                return;
            // Never report ready to the server until local assets have been prepared.
            if (loadTicks == 59 && !vip.battleReady) {
                if (!onlineBattle() && !onlineAccount() && !offlineTest && !quests.practice.active) {
                    try {
                        prepareBattleAssets();
                    } catch (RuntimeException error) {
                        returnOfflineEncounter(false);
                        message("Không tải được tài nguyên trận.");
                        return;
                    } catch (OutOfMemoryError low) {
                        returnOfflineEncounter(false);
                        message("Không đủ bộ nhớ để tải trận.");
                        return;
                    }
                } else
                    prepareBattleAssets();
            }
            if (loadTicks < 60)
                loadTicks++;
            if (canFinishLoading()) {
                mode = 1;
                releaseLoadingArt();
                vip.retryPackedWingsAfterLoading();
                if (game.dungeonStage > 0) {
                    Battle.Unit player = game.units[0];
                    cameraX = Battle.clamp(player.x - 160, 0, Battle.W - 320);
                    cameraY = Battle.clamp(player.y - (wideLayout != null ? 100 : 135), 0, Battle.H - viewHeight());
                }
                lastTurn = -1;
                feedbackTurn=-1;sfxInit=false;
                soundBattleEvents();
                syncTurnNotice();
            }
        }
    }

    final ArmyFont army = new ArmyFont(this);

    int pcWidth(String value) {
        return army.width(value, ArmyFont.SMALL);
    }

    void pcText(String value, int x, int y) {
        if (pcFont == null)
            pcFont = army.image(ArmyFont.SMALL, ArmyFont.WHITE);
        army.draw(value, x, y, ArmyFont.SMALL, pcFont);
    }

    void pcCenter(String value, int x, int y) {
        pcText(value, x - pcWidth(value) / 2, y);
    }

    String pcShort(String name, int width) {
        if (name == null)
            return "";
        int measured = pcWidth(name);
        if (measured <= width)
            return name;
        int end = name.length(), dots = pcWidth("...");
        while (end > 1 && measured + dots > width) {
            measured -= army.advance(name.charAt(--end), ArmyFont.SMALL);
        }
        return name.substring(0, end) + "...";
    }

    String layerName(int sex, int k, int item, int mask, String prefix) {
        return layerName(sex, k, item, mask, prefix, 0);
    }

    String layerName(int sex, int k, int item, int mask, String prefix, int hat) {
        if (k == 5 && item == 0)
            return null;
        if ((mask & (1 << (k + 2))) != 0)
            return prefix + sex + "_" + (k + 1) + "_" + item
                    + (k == 2 && HairArt.trimmed(sex, mask, hat) ? "-hat" : "");
        if (k == 0 || k == 3)
            return (prefix.equals("look") ? "base" : prefix.equals("stand") ? "base-stand" : "base-cutin") + sex + "-"
                    + (k == 0 ? "cloth" : "face");
        return null;
    }

    Image equipmentPreview(int sex, int costume, boolean custom, int[] parts, int mask, int w, int h)
            throws IOException {
        if(parts==look&&mode!=6)mask=AppearanceVisibility.visualMask(mask,hiddenAccessories);
        int[] source = new int[80 * 100 * s * s];
        if (custom) {
            blendOutfit(source, sex, parts, mask, new int[source.length]);
        } else
            blendCutin(source, load("cutin" + sex + "_0_" + costume));
        int width = w * s, height = h * s;
        int[] target = new int[width * height];
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                target[y * width + x] = source[y * 100 * s / height * 80 * s + x * 80 * s / width];
        return Image.createRGBImage(target, width, height, true);
    }

    Image botStandingPreview(int id, int w, int h) throws IOException {
        if (id == 21)
            return NativeUi.fit(load("bot-stand-21"), w * s, h * s, 0);
        return equipmentPreview(botSex(id), botSkin(id), BotRoster.custom(id),
                BotRoster.look(id), BotRoster.mask(id), w, h);
    }

    Image standingPreview(int sex, int costume, boolean local, int w, int h) throws IOException {
        return equipmentPreview(sex, costume, local && customLook, look, local ? wornMask : 3, w, h);
    }

    WideModalArt loading360Art;
    void drawVersus() {
        boolean wide=wideLayout!=null, old=wide&&wideLayout.direct;if(wide){wideLayout.direct=true;if(loading360Art==null)loading360Art=new WideModalArt(this);}
        try{drawVersusBody(wide);}finally{if(wide)wideLayout.direct=old;}
    }
    void drawVersusBody(boolean wide) {
        all();
        if (versusBg == null || versusLogo == null || versusOK == null || versusMode == null || versusTime == null
                || versusDigits == null) {
            versusBg = combatRoomArt("room-loading-bg");
            versusLogo = combatRoomArt("room-loading-vs");
            versusOK = combatRoomArt("room-loading-ok");
            versusMode = combatRoomArt("room-loading-mode");
            versusTime = combatRoomArt("room-loading-time");
            versusDigits = combatRoomArt("room-loading-digits");
        }
        if(wide){loading360Art.img(versusBg,0,0,320,180);loading360Art.img(versusLogo,132,7,56,42);}else{img(versusBg,0,0);img(versusLogo,124,15);}
        if (TribalRules.active(game)) {
            pcCenter("Your Team", 72, 8);
            pcCenter("Enemy Team", 264, 8);
        }
        img(versusTime, 137, wide?57:110);
        int seconds = Math.max(0, 60 - loadTicks / 30);
        presentation.ui.countdown(1,seconds);
        part(versusDigits, seconds / 10 * 17, 0, 17, 21, 143, wide?67:120, false);
        part(versusDigits, seconds % 10 * 17, 0, 17, 21, 160, wide?67:120, false);
        int dungeonStage = offlineDungeon.active ? offlineDungeon.stage
                : onlineBattle() && net.roomKind == 3 ? net.dungeonStage : 0;
        if (dungeonStage > 0)
            pcCenter("Ải Viễn Chinh", 160, wide?46:74);
        else
            img(versusMode, 139, wide?44:73);
        if (dungeonStage >= 3){if(wide)loading360Art.img(tribalArt.cover(dungeonStage-2),235,27,65,83);else img(tribalArt.cover(dungeonStage - 2),224,48);}
        else if (dungeonStage > 0) {
            int stageIndex = dungeonStage == 2 ? 1 : 0;
            if (dungeonLoadingCovers[stageIndex] == null)
                dungeonLoadingCovers[stageIndex] = combatRoomArt("dungeon-loading-stage-" + (stageIndex + 1));
            if(wide)loading360Art.img(dungeonLoadingCovers[stageIndex],235,27,65,83);else img(dungeonLoadingCovers[stageIndex],220,48);
        }
        for (int i = 0; i < game.unitCount && i < 6; i++) {
            if (!loadingParticipant(i))
                continue;
            int[] slot = loadingSlot(i);
            int center = slot[0], width = slot[1], height = slot[2];int feet=wide?101:145;if(wide){width=width*4/5;height=height*4/5;}
            if (loadingWidths[i] != width) {
                try {
                    loadingHeroes[i] = onlineBattle() ? net.buildStanding(i, width, height)
                            : localBotIds[i] >= 0
                                    ? botStandingPreview(localBotIds[i], width, height)
                                    : standingPreview(i == 0 ? gender : actorSex[i], i == 0 ? skin : actorSkin[i],
                                            i == 0, width, height);
                    loadingWidths[i] = width;
                } catch (IOException ignored) {
                    loadingWidths[i] = width;
                } catch (OutOfMemoryError low) {
                    loadingWidths[i] = width;
                }
            }
            vip.backStatic(vip.actorExp(i), vip.actorWing(i), center, feet, width >= (wide ? 46 : 52) ? 0 : 1);
            if (loadingHeroes[i] != null)
                img(loadingHeroes[i], center - width / 2, feet - height);
            else if (actorStand[i] != null)
                img(actorStand[i], center - actorStand[i].getWidth() / (2 * s), feet - actorStand[i].getHeight() / s);
            img(weapons[game.units[i].weapon], center - width / 2 - 8, feet-18);
            petBattle.badge(i,center+width/2+2,feet-20,false);
            if (loadingReady(i)) {
                if (versusOK != null)
                    img(versusOK, center - versusOK.getWidth() / (2 * s), feet+2);
                else
                    pcCenter("OK", center, feet+2);
            } else
                pcCenter((onlineBattle() && net.clock793 ? net.loadingPercent[i] + "%" : loadingPercent() + "%"),
                        center, feet+4);
            pcCenter(pcShort(actorName(i), width + 8), center, feet+18);
        }
        String matchLabel=offlineDungeon.active
                ? (offlineDungeon.stage >= 3
                        ? "Bộ Lạc Tà Thần • Ải " + DungeonRewards.tribalNumber(offlineDungeon.stage)
                        : "Huyệt Ma Kiến • Ải " + offlineDungeon.stage)
                : onlineBattle() && net.roomKind == 3
                        ? (net.dungeonStage >= 3
                                ? "Bộ Lạc Tà Thần • Ải " + DungeonRewards.tribalNumber(net.dungeonStage)
                                : "Huyệt Ma Kiến • Ải " + net.dungeonStage)
                        : game.unitCount == 6 ? "Tổ đội • 3 đấu 3"
                                : game.teams ? "Phòng riêng • 2 đấu 2"
                                        : (onlineBattle() && net.roomKind == 1
                                                || !onlineBattle() && offlineLobby.match && offlineLobby.quickMatch)
                                                        ? "Đấu đơn • 1 đấu 1"
                                                        : "Phòng riêng • 1 đấu 1";
        pcText(wide?pcShort(matchLabel,140):matchLabel,8,wide?135:179);
        pcText(wide?pcShort("Chuẩn bị nhân vật và vũ khí",140):"Chuẩn bị nhân vật và vũ khí",8,wide?146:190);
        String status=!localLoadingReady() ? "Đang tải tài nguyên..."
                : allLoadingReady() ? "Tất cả đã OK. Chuẩn bị vào trận..." : "Chờ người chơi khác tải xong...";
        pcText(wide?pcShort(status,140):status,8,wide?157:201);
        if (roomMaps[map] == null) {
            Image original = combatRoomArt("room-map" + map);

            // Phong to kin chieu ngang, chua dai duoi cho ten map.
            int targetW = 94 * s;
            int targetH = 39 * s;

            if(original!=null){
            if (original.getWidth() != targetW ||
                    original.getHeight() != targetH) {
                roomMaps[map] = NativeUi.fit(
                        original, targetW, targetH, 0);
            } else {
                roomMaps[map] = original;
            }
            }
        }

        // Phóng ảnh bản đồ vừa khung Đấu trường (tọa độ logic 320x240)
        if (wide) {
            // Original loading background contains a lower-right arena frame.
            // Keep the preview and its caption inside that frame, below its title.
            loading360Art.img("room-map"+map,157,141,94,30);
            pcCenter(pcShort(MAPS[map],90),204,160);
        } else {
            img(roomMaps[map], 157, 189);
            pcCenter(pcShort(MAPS[map], 90), 204, 217);
        }

    }

    final Image[] dungeonLoadActors = new Image[3], dungeonLoadCompact = new Image[3];
    final Image[] dungeonLoadingCovers = new Image[2];
    Image roomLayout, roomWaiting, roomClosed, roomCheckOn, roomCheckOff, roomRandom, botListFrame;
    final VipSystem vip = new VipSystem(this);
    final Image[] roomControl = new Image[3], botPortrait = new Image[BotRoster.COUNT];
    final Image[] roomMaps = new Image[MapCatalog.COUNT];
    int roomSelection = 5, infoReturnMode, bagReturnMode, shopReturnMode;
    static final int[][] ROOM_BOX = { { 16, 29, 105, 103 }, { 125, 29, 105, 103 }, { 263, 30, 44, 43 },
            { 263, 80, 44, 43 }, { 141, 145, 117, 56 }, { 263, 143, 44, 43 }, { 16, 7, 104, 18 },
            { 284, 208, 24, 28 } };

    void roomMove(int dir) {
        int[] from = ROOM_BOX[roomSelection];
        int fx = from[0] * 2 + from[2], fy = from[1] * 2 + from[3], best = -1;
        long score = Long.MAX_VALUE;
        for (int i = 0; i < ROOM_BOX.length; i++) {
            if (i == roomSelection)
                continue;
            int[] r = ROOM_BOX[i];
            int dx = r[0] * 2 + r[2] - fx, dy = r[1] * 2 + r[3] - fy,
                    along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                    across = dir == 1 || dir == 2 ? dy : dx;
            if (along <= 8)
                continue;
            long value = (long) along * along + 4L * across * across;
            if (value < score) {
                score = value;
                best = i;
            }
        }
        if (best >= 0)
            roomSelection = best;
    }

    int roomHit(int x, int y) {
        for (int i = 0; i < ROOM_BOX.length; i++) {
            int[] r = ROOM_BOX[i];
            if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3])
                return i;
        }
        return -1;
    }

    void roomActivate() {
        if (loadout.activate(false))
            return;
        if (roomSelection == 0) {
            presentation.settings = true;
        } else if (roomSelection == 1 || roomSelection == 6)
            toggleRoomSlot();
        else if (roomSelection == 2)
            inviteBot();
        else if (roomSelection == 3) {
            roomSelection = RoomLoadout.AVAILABLE;
        } else if (roomSelection == 4) {
            maps.open(false);
        } else if (roomSelection == 5) {
            if (!onlineAccount()) {
                presentation.toggleSearch();
                return;
            }
            if (onlineAccount()) {
                net.createRoom(allyMode > 0);
                return;
            }
            training = false;
            loadingRequested = true;
            resetPending = true;
        } else if (roomSelection == 7) {
            if (onlineAccount())
                net.open();
            else
                openLobby();
        }
    }

    Image lobbyBag, lobbyShop, lobbyFight, lobbyHallLabel;
    int lobbySelection = -1;
    final Image[] lobbyMenu = new Image[10];
    static final int[] LOBBY_X = { 64, 22, 163, 108, 300 };
    static final String[] LOBBY_LABELS = { "Túi", "Shop", "Sảnh", "Thiết lập", "Thoát" };
    Image fxBuff, fxLanding, fxPowRing, fxRadial, fxDamage, fxDamageBackground, fxDamageSpecial;

    Image combatEffect(String name) {
        try {
            return load("fx-" + name);
        } catch (IOException e) {
            return null;
        }
    }

    static final int POW_CUTIN_TIME = 150;
    int powCutinTicks, powCutinActor;
    boolean powCutinLeft, powShotPending;
    Image powCutin, powWorld;
    int[] powWorldPixels, powZoomPixels, powSampleX, powDistanceX, powShade;
    int powLightX = 160, powLightY = 120;
    int powFocusX, powFocusY, powZoomPhase = -1, powZoomDark = -1;

    boolean showingPowCutin() {
        return powCutinTicks > 0 && powCutin != null && game.active == powCutinActor && game.pow && !game.over;
    }

    void blendCutin(int[] pixels, Image layer) {
        blendCutin(pixels, layer, new int[pixels.length]);
    }

    void blendCutin(int[] pixels, Image layer, int[] data) {
        blendCutinRows(pixels, layer, data, 0, 100);
    }

    void blendCutinRows(int[] pixels, Image layer, int[] data, int from, int to) {
        if (layer == null || to <= from)
            return;
        int width = 80 * s, start = from * s * width, end = to * s * width;
        layer.getRGB(data, start, width, 0, from * s, width, (to - from) * s);
        for (int i = start; i < end; i++) {
            int fg = data[i], a = fg >>> 24, bg = pixels[i], b = (bg >>> 24) * (255 - a) / 255, out = a + b;
            if (out == 0)
                continue;
            int r = (((fg >> 16) & 255) * a + ((bg >> 16) & 255) * b) / out,
                    green = (((fg >> 8) & 255) * a + ((bg >> 8) & 255) * b) / out,
                    blue = ((fg & 255) * a + (bg & 255) * b) / out;
            pixels[i] = (out << 24) | (r << 16) | (green << 8) | blue;
        }
    }

    void blendOutfit(int[] pixels, int sex, int[] parts, int mask, int[] data) throws IOException {
        String hairName = layerName(sex, 2, parts[2], mask, "cutin", parts[1]);
        Image hair = hairName == null ? null : load(hairName);
        blendCutinRows(pixels, hair, data, 60, 100);
        for (int i = 0; i < LOOK_ORDER.length; i++) {
            int k = LOOK_ORDER[i];
            if (k == 2) {
                blendCutinRows(pixels, hair, data, 0, 60);
                continue;
            }
            String name = layerName(sex, k, k < parts.length ? parts[k] : 0, mask, "cutin", parts[1]);
            if (name != null)
                blendCutin(pixels, load(name), data);
        }
    }

    final PowPortraitCache powPortraits = new PowPortraitCache(this);

    void startPowCutin() {
        resetPowWorld();
        powCutinActor = game.active;
        vip.preparePowBack(powCutinActor);
        powCutinLeft = game.units[powCutinActor].x - cameraX < 160;
        if (wideLayout != null) {
            powLightX = powCutinLeft ? 100 : 220;
            powLightY = viewHeight() / 2;
        }

        if (!lite && fxRadial == null)
            fxRadial = combatEffect("pow-radial");
        try {
            powCutin = powPortraits.get(powCutinActor);
            powCutinTicks = POW_CUTIN_TIME;
        } catch (IOException ignored) {
            powCutin = null;
            powCutinTicks = 0;
        }
    }

    Image createPowPortrait(int actor) throws IOException {
            int[] pixels = new int[80 * 100 * s * s], blend = new int[pixels.length];
            if (onlineBattle()) {
                int sex = net.sex[actor], mask = net.visualMask(actor);
                if (!net.custom[actor])
                    blendCutin(pixels, load("cutin" + sex + "_0_" + net.skin[actor]), blend);
                else {
                    blendOutfit(pixels, sex, net.look[actor], mask, blend);
                }
            } else if (actor == 0) {
                if (!customLook)
                    blendCutin(pixels, load("cutin" + gender + "_0_" + skin), blend);
                else {
                    blendOutfit(pixels, gender, look, visualMask(), blend);
                }
            } else if (actor < 6 && localBotIds[actor] >= 0) {
                int id = localBotIds[actor];
                int[] l = BotRoster.look(id);
                if (BotRoster.custom(id))
                    blendOutfit(pixels, botSex(id), l, BotRoster.mask(id), blend);
                else
                    blendCutin(pixels, load("cutin" + botSex(id) + "_0_" + botSkin(id)), blend);
            } else if (actor < 6)
                blendCutin(pixels, load("cutin" + actorSex[actor] + "_0_" + actorSkin[actor]), blend);
            return Image.createRGBImage(pixels, 80 * s, 100 * s, true);
    }

    int powCutinX() {
        int age = POW_CUTIN_TIME - powCutinTicks,
                offset = age < 12 ? (12 - age) * 10 : powCutinTicks < 12 ? (12 - powCutinTicks) * 10 : 0;
        return powCutinLeft ? 20 - offset : 220 + offset;
    }

    int turnNoticeX() {
        int age = Battle.clamp(55 - toastTicks, 0, 6), remaining = 6 - age;
        return 77 + 243 * remaining * remaining / 36;
    }

    void drawPowCutin() {
        if (presentation.effectsLevel < 25 || !showingPowCutin())
            return;
        if (wideLayout != null) {
            int age = POW_CUTIN_TIME - powCutinTicks;
            if (!lite && age < 30) return;
            // A single anchor for the bright region, 144px VIP ring, wings and portrait.
            // The capture/crop keeps this anchor inside the 320x180 viewport.
            int x = powLightX, y = powLightY;
            vip.back(vip.actorExp(powCutinActor), vip.actorWing(powCutinActor), x, y + 72, 3, true);
            if (lite || age >= 42 && powCutinTicks > 7) img(powCutin, x - 40, y - 50);
            return;
        }
        if (lite) {
            int x = powCutinLeft ? 20 : 220;
            vip.back(vip.actorExp(powCutinActor), vip.actorWing(powCutinActor), x + 40, 170, 3, true);
            img(powCutin, x, 70);
            return;
        }
        int age = POW_CUTIN_TIME - powCutinTicks;
        if (age < 30)
            return;
        int x = Battle.clamp(powLightX, 72, 248) - 40,
                effectFrame = Math.min(19, (age - 30) * 20 / Math.max(1, POW_CUTIN_TIME - 42));
        vip.back(vip.actorExp(powCutinActor), vip.actorWing(powCutinActor), x + 40, Battle.clamp(powLightY, 72, 168) + 72, 3, true);
        if (age >= 42 && powCutinTicks > 7)
            img(powCutin, x, Battle.clamp(powLightY, 72, 168) - 50);
    }

    void resetPowWorld() {
        vip.releaseLargeEffects();
        powWorld = null;
        powWorldPixels = powZoomPixels = powSampleX = powDistanceX = powShade = null;
        powZoomPhase = powZoomDark = -1;
    }

    // Crop in actual image pixels. Interpolate the focus from the unzoomed
    // position to its cinematic anchor, retaining the exact projected position.
    static int powWideCrop(int focus, int extent, int target, int phase, int zoom) {
        int anchor = focus + (target - focus) * phase / 12;
        int max = extent - 1 - (extent - 1) * 1024 / zoom;
        return Battle.clamp(focus - anchor * 1024 / zoom, 0, max);
    }

    void drawPowWorldZoom(Graphics screen, int oldX, int oldY) {
        int width = 320 * s, height = viewHeight() * s;
        if (powWorldPixels == null) {
            powWorldPixels = new int[width * height];
            powZoomPixels = new int[width * height];
            powSampleX = new int[width];
            powDistanceX = new int[width];
            powShade = new int[256];
            powWorld.getRGB(powWorldPixels, 0, width, 0, 0, width, height);
            powWorld = null;
            powFocusX = Battle.clamp((game.units[powCutinActor].x - cameraX) * s, 0, width - 1);
            powFocusY = Battle.clamp((game.units[powCutinActor].y - cameraY - 18) * s, 0, height - 1);
        }
        int age = POW_CUTIN_TIME - powCutinTicks, phase = Math.min(12, Math.min(age, Math.max(0, powCutinTicks - 1))),
                dark = Math.min(205, age * 205 / 21);
        if (powCutinTicks < 12)
            dark = dark * Math.max(0, powCutinTicks - 1) / 12;
        if (phase != powZoomPhase || dark != powZoomDark) {
            int zoom = 1024 + phase * 1024 / 12, focusX = powFocusX, focusY = powFocusY,
                    left = Battle.clamp(focusX - (powCutinLeft ? 100 : 220) * s * 1024 / zoom, 0,
                            width - width * 1024 / zoom),
                    top = Battle.clamp(focusY - 133 * s * 1024 / zoom, 0, height - height * 1024 / zoom),
                    base = 255 - dark;
            if (wideLayout != null) {
                left = powWideCrop(focusX, width, (powCutinLeft ? 100 : 220) * s, phase, zoom);
                top = powWideCrop(focusY, height, viewHeight() * s / 2, phase, zoom);
            }
            powLightX = (powFocusX - left) * zoom / 1024 / s;
            powLightY = (powFocusY - top) * zoom / 1024 / s;
            for (int x = 0; x < width; x++) {
                int sx = left + x * 1024 / zoom, dx = (sx - focusX) / s;
                powSampleX[x] = sx;
                powDistanceX[x] = dx * dx;
            }
            if (dark != powZoomDark)
                for (int i = 0; i < 256; i++)
                    powShade[i] = i * base / 255;
            for (int y = 0; y < height; y++) {
                int sy = top + y * 1024 / zoom, row = sy * width, dy = (sy - focusY) / s, dy2 = dy * dy,
                        out = y * width;
                for (int x = 0; x < width; x++) {
                    int distance = powDistanceX[x] + dy2, color = powWorldPixels[row + powSampleX[x]];
                    if (distance >= 1600) {
                        powZoomPixels[out + x] = 0xff000000 | (powShade[(color >> 16) & 255] << 16)
                                | (powShade[(color >> 8) & 255] << 8) | powShade[color & 255];
                    } else {
                        int factor = base + dark * (1600 - Math.max(400, distance)) / 1200;
                        powZoomPixels[out + x] = 0xff000000 | ((((color >> 16) & 255) * factor / 255) << 16)
                                | ((((color >> 8) & 255) * factor / 255) << 8) | ((color & 255) * factor / 255);
                    }
                }
            }
            powZoomPhase = phase;
            powZoomDark = dark;
        }
        g = screen;
        ox = oldX;
        oy = oldY;
        all();
        g.drawRGB(powZoomPixels, 0, width, ox, oy, width, height, false);
        if (age < 42 && presentation.effectsLevel >= 50)
            part(fxRadial, age % 4 * 320, 0, 320, 190,
                    wideLayout != null ? powLightX - 160 : 0,
                    wideLayout != null ? powLightY - 95 : 0, false);
    }

    Image iceDirections;
    byte[] hardTerrain;

    boolean diggable(int x, int y) {
        int i = y * Battle.W + x;
        return hardTerrain == null || (hardTerrain[i >> 3] & (1 << (i & 7))) == 0;
    }

    Image flightProjectile, hudPowerTicks;
    Image hudHealthFrame, hudHealthFill, hudEnergyFill, hudPowerFrame, hudPowerFill, hudAngle, hudTomb, hudPowRing,
            hudPowReady, hudPowLabel, hudPropSlot, hudPowerLast, hudPowAura, hudAngleJoin;
    Image hudActiveBuffs;
    Image hudWindTitle, hudWindLast, hudWindArrow, hudPass, hudCountDown, hudMapFrame, hudMapTitle, hudMapGrid,
            hudMapSettings, hudMapClose, hudPortraitHP, miniTerrain;
    boolean miniDirty = true;
    Image hudYourTurn, hudSelectGlow, hudResultWin, hudResultLose, hudResultTie, standingSuit;
    final Image[] standingLayers = new Image[6];
    final Image[] slopeBody = new Image[Battle.MAX_UNITS];
    final int[] slopeKeys = new int[Battle.MAX_UNITS];
    int[] slopePixels, slopeRotated, slopeLayer;
    Image dialFace;
    int dialSlope = 999;
    int[] dialPixels, dialRotated;
    Image aimSector;
    int aimSectorMin = -1, aimSectorMax = -1;
    int held, fireKey, pressTouch = -1, frame, shootSound, hitSound, oldWin;
    final AimKeyRepeat aimKeys = new AimKeyRepeat();
    int aimTurn = -1, aimActor = -1;
    int miniDragTurn = -1, miniDragActor = -1;
    boolean miniDragWasFree, miniMapReturning;
    boolean started, twoPlayers, resetPending;
    String toast = "";
    int toastTicks, wins, buffFlash;
    Image background, font, title, fireImage, powImage, stickImage;
    final Image[] hero = new Image[2], portrait = new Image[2], thumbs = new Image[12],
            weapons = new Image[WeaponCatalog.COUNT];
    final Image[] tiles = new Image[Battle.W / 60];
    final boolean[] dirty = new boolean[Battle.W / 60];
    int coins = 800, owned = 1, equipped, shopSelection;
    final BagLayout bagLayout = new BagLayout(this);
    final NativeUi ui = new NativeUi(this);
    final InlineText typing = new InlineText(this);
    final ItemTooltip tooltip = new ItemTooltip(this);
    final GameNotices notices = new GameNotices(this);
    final NativePopup popup = new NativePopup(this);
    final ExchangePanel exchangePanel = new ExchangePanel(this);
    final GamePresentation presentation = new GamePresentation(this);
    final KeyBindings keyBindings = new KeyBindings(this);
    final BattleEmotes emotions = new BattleEmotes(this);
    int bagTab, bagItem, skin, cheatSelection, returnMode;
    boolean customLook;
    final int[] look = { 0, 0, 0, 0, 0, 0 };
    final Image[] lookLayers = new Image[6], bagIcons = new Image[10];
    static final String[] BAG_TABS = { "Vũ khí", "Set", "Quần áo", "Mũ", "Tóc", "Mắt", "Kính", "Mặt" };
    int gender, createFocus, lastTurn;
    boolean hasProfile, training, tutorialDone;
    String playerName = "Gunner";
    Image creation, creationCard, creationChoiceButton, creationEnterButton, creationNameInput;
    final Image[] chooseArt = new Image[2];

    Image onlineHover, onlineLabel;
    Image lobbyBackground, smallTitle;
    final Image[] carry = new Image[WeaponCatalog.COUNT], backCarry = new Image[WeaponCatalog.COUNT],
            bullets = new Image[WeaponCatalog.COUNT], trailArt = new Image[WeaponCatalog.COUNT],
            shopArt = new Image[WeaponCatalog.COUNT], propArt = new Image[6];
    final Image[] impactArt = new Image[WeaponCatalog.COUNT];
    final WeaponCombatArt combatWeapons = new WeaponCombatArt(this);
    final AngelInventory angels = new AngelInventory(this);
    final PropCombatArt propEffects = new PropCombatArt(this);
    final CombatTitles combatTitles = new CombatTitles(this);
    final BattleAchievements battleAchievements = new BattleAchievements(this);
    static final int[] ACTIVE_WEAPONS = WeaponCatalog.ACTIVE;
    static final String[] WEAPON_NAMES = WeaponCatalog.NAMES;
    static final String[] WEAPON_DESC = { "Lựu đạn: nổ và đào đất", "Pháo: ném ống pháo, nổ tập trung",
            "Tủ thuốc: ném viên thuốc, nhạy gió", "Lu gạch: ném viên gạch", "Tủ lạnh: đạn nặng, đào đất rộng",
            "Phi tiêu: đạn phi tiêu", "Cung: bắn mũi tên", "Giỏ đồ: ném cà chua xoay",
            "VIP Thương Cổ: nhiệm vụ Tà Thần Siêu khó",
            "Sấm sét: luồng điện", "Búa phá đá: ném búa", "Tên nỏ: mũi tên", "AK-48: đạn xuyên gió",
            "Túi vũ khí: ném dụng cụ", "Túc cầu: bóng và khung thành", "Boomerang: thưởng bắn ngược",
            "Kiếm Thánh: thưởng kỹ thuật", "Bazooka: thưởng BPOW", "Ná Thần: thưởng diệt địch",
            "Búa Minotaure: thưởng hạt nhân" };
    static final int[] PRICES = WeaponCatalog.PRICES;
    int[] pixels, scratch;
    int terrainWidth, terrainHeight;
    char[] glyphs;
    byte[] widths;
    Graphics g;
    static final int PVP_MAP_COUNT = MapCatalog.PVP_COUNT;
    static final String[] MAPS = MapCatalog.NAMES;
    static final String[] PROPS = { "+2 đợt bắn", "Đạn 3 tia", "Sát thương +50%", "Hồi 10% HP", "Bay đến điểm đáp",
            "POW đặc biệt" };
    static final String[] PROP_KEYS = { "Q", "W", "E", "R", "T", "B" };
    static final int[] HUD_PROPS = { 0, 1, 2, 3, 4 };

    PhoneCanvas(GunnyMIDlet app) throws IOException {
        this.app = app;
        lite = app.lite();
        game.deferBotPow = true;
        setFullScreenMode(true);
        DataInputStream input = new DataInputStream(getClass().getResourceAsStream("/screen.dat"));
        s = input.readUnsignedByte();
        if (s == 3) { s = 2; wideLayout = new Native360Layout(this); }
        input.close();
        input = new DataInputStream(getClass().getResourceAsStream("/font.dat"));
        int count = input.readUnsignedShort();
        glyphs = new char[count];
        widths = new byte[count];
        for (int i = 0; i < count; i++) {
            glyphs[i] = input.readChar();
            widths[i] = input.readByte();
        }
        input.close();
        glyphLow = new int[512];
        glyphVietnamese = new int[128];
        for (int i = 0; i < glyphLow.length; i++)
            glyphLow[i] = 31;
        for (int i = 0; i < glyphVietnamese.length; i++)
            glyphVietnamese[i] = 31;
        for (int i = glyphs.length - 1; i >= 0; i--) {
            int code = glyphs[i];
            if (code < 512)
                glyphLow[code] = i;
            else if (code >= 0x1e80 && code < 0x1f00)
                glyphVietnamese[code - 0x1e80] = i;
        }
        army.load();
        for (int i = 0; i < WeaponCatalog.COUNT; i++)
            if (enabledWeapon(i))
                weapons[i] = load("weapon" + i);
        for (int i = 0; i < 6; i++)
            propArt[i] = load("prop" + i);
        loadPortraits();
        GiftBoxLocal.recover();
        ForgeLocal.recover();
        PetLocal.recover();
        JewelryLocal.recover();
        loadSettings();
        loadExperience();
        loadProfile();
        loadBag();
        owned |= quests.local.book.unlockedWeapons();
        if (!hasProfile) mode = 7;
        net = new OnlineClient(this);
        dungeon = new DungeonScreen(this);
        if (!quests.gifts.payout.recover())
            throw new IOException("Chưa khôi phục được phần thưởng Offline. Hãy mở lại game.");
        inventory.load();
        economy.load();
        economy.supplies.load();
        offlineVip.load();
        gifts.load();
        loadLook();
    }

    // Decode battle-only images during Loading, not at MIDlet construction.
    void loadBattleBase() throws IOException {
        if (flightProjectile == null) flightProjectile = load("flight-projectile");
        if (hudPowerTicks == null) hudPowerTicks = load("hud-power-ticks");
        if (fxDamage == null) fxDamage = load("fx-damage-digits");
        if (fxDamageBackground == null) fxDamageBackground = load("fx-damage-background");
        try {
            if (fxDamageSpecial == null) fxDamageSpecial = load("hf42-damage-red");
        } catch (IOException missing) {
            fxDamageSpecial = fxDamage;
        }
        if (hudHealthFrame == null) hudHealthFrame = load("hud-health-frame");
        if (hudHealthFill == null) hudHealthFill = load("hud-health-fill");
        if (hudEnergyFill == null) hudEnergyFill = load("hud-energy-fill");
        if (hudPowerFrame == null) hudPowerFrame = load("hud-power-frame");
        if (hudPowerFill == null) hudPowerFill = load("hud-power-fill");
        if (hudAngle == null) hudAngle = load("hud-angle");
        if (hudTomb == null) hudTomb = load("hud-tomb");
        if (hudPowRing == null) hudPowRing = load("hud-pow-ring");
        if (hudPowReady == null) hudPowReady = load("hud-pow-ready");
        if (hudPowLabel == null) hudPowLabel = load("hud-pow-label");
        if (hudPropSlot == null) hudPropSlot = load("hud-prop-slot");
        if(hudActiveBuffs==null) hudActiveBuffs = load("hud-active-buffs");
        if (hudPowerLast == null) hudPowerLast = load("hud-power-last");
        if (hudPowAura == null) hudPowAura = load("hud-pow-aura");
        if (hudAngleJoin == null) hudAngleJoin = load("hud-angle-join");
        if (hudWindTitle == null) hudWindTitle = load("hud-wind-title");
        if (hudWindLast == null) hudWindLast = load("hud-wind-last");
        if (hudWindArrow == null) hudWindArrow = load("hud-wind-arrow");
        if (hudPass == null) hudPass = load("hud-pass");
        if (hudCountDown == null) hudCountDown = load("hud-countdown");
        if (hudMapFrame == null) hudMapFrame = load("hud-map-frame");
        if (hudMapTitle == null) hudMapTitle = load("hud-map-title");
        if (hudMapGrid == null) hudMapGrid = load("hud-map-grid");
        if (hudMapSettings == null) hudMapSettings = load("hud-map-settings");
        if (hudMapClose == null) hudMapClose = load("hud-map-close");
        if (hudPortraitHP == null) hudPortraitHP = load("hud-portrait-hp");
        if (hudYourTurn == null) hudYourTurn = load("hud-your-turn");
        if (hudSelectGlow == null) hudSelectGlow = load("hud-select-glow");
        if (hudResultWin == null) hudResultWin = load("hud-result-win");
        if (hudResultLose == null) hudResultLose = load("hud-result-lose");
        if (hudResultTie == null) hudResultTie = load("hud-result-tie");
    }

    void releaseBattleBase() {
        flightProjectile = hudPowerTicks = fxDamage = fxDamageBackground = fxDamageSpecial = hudHealthFrame = hudHealthFill = hudEnergyFill = hudPowerFrame = hudPowerFill = hudAngle = hudTomb = hudPowRing = hudPowReady = hudPowLabel = hudPropSlot = hudActiveBuffs = hudPowerLast = hudPowAura = hudAngleJoin = hudWindTitle = hudWindLast = hudWindArrow = hudPass = hudCountDown = hudMapFrame = hudMapTitle = hudMapGrid = hudMapSettings = hudMapClose = hudPortraitHP = hudYourTurn = hudSelectGlow = hudResultWin = hudResultLose = hudResultTie = null;
        for (int i=0;i<bullets.length;i++) bullets[i]=trailArt[i]=null;
    }

    void loadHomeBase() {
        if (lobbyHallLabel != null && lobbyMenu[9] != null) return;
        try {
            if(lobbyHallLabel==null) lobbyHallLabel = load("lobby-hall-label");
            for (int i = 0; i < 5; i++)
                for (int state = 0; state < 2; state++)
                    if(lobbyMenu[i*2+state]==null) lobbyMenu[i * 2 + state] = load("lobby-menu" + i + "-" + state);
        } catch (IOException failure) { throw new RuntimeException(failure.getMessage()); }
    }

    void loadLegacyLobbyArt() {
        if(lobbyBackground==null) lobbyBackground=combatRoomArt("lobby");
    }

    Image load(String name) throws IOException {
        // Phu Le wears no hair. The old baked PNGs include a shaved-hair layer.
        if ("bot-look-21".equals(name) || "bot-look-21-compact".equals(name))
            return phuLeArt(false);
        if ("bot-stand-21".equals(name))
            return phuLeArt(true);
        Image image = Image.createImage("/" + MaleSuitCatalog.resource(BotRoster.resource(name)) + ".png");
        if (wideLayout != null) wideLayout.register(name, image);
        return image;
    }

    // Compose once when loading the bot, using the same equipment as online.
    // Compact 32x40 cells match actorAppearance and the slope/aim renderers.
    Image phuLeArt(boolean standing) throws IOException {
        int id = 21, sex = botSex(id), mask = BotRoster.mask(id) & ~16;
        int[] parts = BotRoster.look(id);
        int w = (standing ? 40 : 32) * s, h = (standing ? 50 : 40) * s;
        int frames = standing ? 1 : 27, stride = frames * w;
        int[] pixels = new int[stride * h], data = new int[w * h];
        for (int k = 0; k < LOOK_ORDER.length; k++) {
            int layer = LOOK_ORDER[k];
            if (layer == 2) continue; // no hair layer, including the shaved-head item
            String resource = layerName(sex, layer, parts[layer], mask,
                    standing ? "stand" : "look", parts[1]);
            if (resource == null) continue;
            Image art = load(resource);
            for (int anim = 0; anim < frames; anim++) {
                int cell = standing ? 0 : actorCell(anim, true);
                art.getRGB(data, 0, w, cell * w, 0, w, h);
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    int fg = data[y * w + x], a = fg >>> 24;
                    if (a == 0) continue;
                    int at = y * stride + anim * w + x;
                    if (a == 255) { pixels[at] = fg; continue; }
                    int bg = pixels[at], b = (bg >>> 24) * (255 - a) / 255, out = a + b;
                    int r = ((fg >> 16 & 255) * a + (bg >> 16 & 255) * b) / out;
                    int g = ((fg >> 8 & 255) * a + (bg >> 8 & 255) * b) / out;
                    int blue = ((fg & 255) * a + (bg & 255) * b) / out;
                    pixels[at] = (out << 24) | (r << 16) | (g << 8) | blue;
                }
            }
        }
        return Image.createRGBImage(pixels, stride, h, true);
    }

    void loadLocalBotArt(int actor, int id) throws IOException {
        actors[actor] = load("bot-look-" + id);
        actorStand[actor] = load("bot-stand-" + id);
    }

    void applyLocalBot(int actor, int id) throws IOException {
        localBotIds[actor] = id;
        actorSex[actor] = botSex(id);
        actorSkin[actor] = botSkin(id);
        game.units[actor].botStyle = BotRoster.style(id);
        game.units[actor].weapon = botWeapon(id);
        Battle.botKit(game.units[actor], id);
        loadLocalBotArt(actor, id);
    }

    int randomLocalBot() {
        int first = game.rand(BotRoster.COUNT);
        for (int n = 0; n < BotRoster.COUNT; n++) {
            int id = (first + n) % BotRoster.COUNT;
            boolean used = allyMode > 0 && id == chosenAllyBot;
            for (int i = 1; i < localBotIds.length; i++)
                if (localBotIds[i] == id)
                    used = true;
            if (!used)
                return id;
        }
        return first;
    }

    void loadPortraits() {
        try {
            for (int i = 0; i < 2; i++)
                if (portrait[i] == null)
                    portrait[i] = load("portrait" + i);
        } catch (IOException ignored) {
        }
    }

    void loadExperience() {
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-exp757", true);
            if (rs.getNumRecords() > 0) {
                byte[] old = rs.getRecord(1);
                byte[] data = ExperienceRecord.migrate(old);
                experience = ExperienceRecord.get(data, 0);
                wins = ExperienceRecord.get(data, 4);
                if (data != old)
                    rs.setRecord(1, data, 0, data.length);
            }
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    void saveExperience() {
        if (offlineTest)
            return;
        if (onlineAccount())
            return;
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-exp757", true);
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(b);
            out.writeInt(experience);
            out.writeInt(wins);
            out.writeInt(ExperienceRecord.CURVE);
            byte[] data = b.toByteArray();
            if (rs.getNumRecords() == 0)
                rs.addRecord(data, 0, data.length);
            else
                rs.setRecord(1, data, 0, data.length);
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    int actorExp(int i) {
        return onlineBattle() ? net.actorExperience[i] : game.units[i].experience;
    }

    final Image[] levelIcons = new Image[8];
    final int[] levelIds = new int[8];
    int levelCache;

    Image levelIcon(int exp) {
        int lv = Progression.level(exp);
        for (int i = 0; i < 8; i++)
            if (levelIds[i] == lv)
                return levelIcons[i];
        int slot = levelCache++ % 8;
        levelIcons[slot] = combatRoomArt("level758-" + lv);
        levelIds[slot] = lv;
        return levelIcons[slot];
    }

    void drawLevel(int exp, int x, int y) {
        img(levelIcon(exp), x, y);
    }

    String expProgress() {
        return Progression.level(experience) == 70 ? "MAX"
                : Progression.within(experience) + "/" + Progression.limit(experience);
    }

    void loadSettings() {
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-v2", true);
            if (rs.getNumRecords() > 0) {
                byte[] b = rs.getRecord(1);
                wins = ((b[2] & 255) << 8) | (b[3] & 255);
                if (b.length >= 10) {
                    coins = ((b[4] & 255) << 24) | ((b[5] & 255) << 16) | ((b[6] & 255) << 8) | (b[7] & 255);
                    owned = (b[8] & 255) | ((b[0] & 255) << 8) | ((b[1] & 255) << 16) | 1;
                    owned |= quests.local.book.unlockedWeapons();
                    equipped = b[9] & 255;
                    if (!enabledWeapon(equipped) || (owned & (1 << equipped)) == 0)
                        equipped = 0;
                }
            }
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
        owned |= quests.local.book.unlockedWeapons();
        loadBag();
        owned |= quests.local.book.unlockedWeapons();
    }

    void saveSettings() {
        if (offlineTest)
            return;
        if (onlineAccount())
            return;
        saveBag();
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-v2", true);
            byte[] b = { (byte) (owned >> 8), (byte) (owned >> 16), (byte) (wins >> 8), (byte) wins,
                    (byte) (coins >> 24),
                    (byte) (coins >> 16), (byte) (coins >> 8), (byte) coins, (byte) owned, (byte) equipped };
            if (rs.getNumRecords() == 0)
                rs.addRecord(b, 0, b.length);
            else
                rs.setRecord(1, b, 0, b.length);
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    static boolean enabledWeapon(int id) {
        return ShopCatalog.weapon(id);
    }

    static int nextWeapon(int id, int direction) {
        for (int i = 0; i < ACTIVE_WEAPONS.length; i++)
            if (ACTIVE_WEAPONS[i] == id)
                return ACTIVE_WEAPONS[(i + direction + ACTIVE_WEAPONS.length) % ACTIVE_WEAPONS.length];
        return 0;
    }

    void loadBag() {
        hiddenAccessories=0;
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-bag", true);
            if (rs.getNumRecords() > 0) {
                DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(rs.getRecord(1)));
                owned = in.readUnsignedShort() | 1;
                equipped = in.readUnsignedByte();
                skin = in.readUnsignedByte();
                customLook = in.readBoolean();
                for (int i = 0; i < 5; i++)
                    look[i] = in.readUnsignedByte();
                if (in.available() >= 4)
                    owned = in.readInt() | 1;
                look[5] = in.available() > 0 ? in.readUnsignedByte() : 0;
                hiddenAccessories=in.available()>0?in.readUnsignedByte()&3:0;
                in.close();
            }
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
        if (!enabledWeapon(equipped))
            equipped = 0;
    }

    void saveBag() {
        if (onlineAccount()) {
            net.request("appearance");
            return;
        }
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(bytes);
            out.writeShort(owned);
            out.writeByte(equipped);
            out.writeByte(skin);
            out.writeBoolean(customLook);
            for (int i = 0; i < 5; i++)
                out.writeByte(look[i]);
            out.writeInt(owned);
            out.writeByte(look[5]);
            out.writeByte(hiddenAccessories);
            out.close();
            RecordStore rs = RecordStore.openRecordStore("gunny-bag", true);
            byte[] data = bytes.toByteArray();
            if (rs.getNumRecords() == 0)
                rs.addRecord(data, 0, data.length);
            else
                rs.setRecord(1, data, 0, data.length);
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    void loadLook() {
        for (int i = 0; i < slopeBody.length; i++)
            slopeBody[i] = null;
        roomSelf = roomMate = null;
        try {
            if (hero[1 - gender] == null)
                hero[1 - gender] = load("hero" + (1 - gender));
            for (int i = 0; i < 6; i++) {
                lookLayers[i] = null;
                standingLayers[i] = null;
            }
            standingSuit = null;
            hero[gender] = null;
            System.gc();
            if (customLook) {
                for (int i = 0; i < 6; i++) {
                    String name = layerName(gender, i, look[i], visualMask(), "look", look[1]),
                            stand = layerName(gender, i, look[i], visualMask(), "stand", look[1]);
                    if (name != null)
                        lookLayers[i] = load(name);
                    if (stand != null)
                        standingLayers[i] = load(stand);
                }
            } else {
                hero[gender] = load("look" + gender + "_0_" + skin);
                standingSuit = load("stand" + gender + "_0_" + skin);
            }
        } catch (IOException e) {
            message("Không đọc được trang phục");
        }
    }

    int actorCell(int anim, boolean layered) {
        return layered && s == 1
                ? (anim >= 16 ? 8 + anim - 16 : anim == 0 ? 0 : anim < 10 ? 1 + (anim - 1) % 5 : 6 + anim % 2)
                : anim;
    }

    void appearance(int sex, int anim, int x, int y, boolean flip) {
        if (sex == gender && customLook) {
            drawLookLayers(lookLayers, anim, x, y, flip);
        } else
            part(hero[sex], actorCell(anim, false) * 32, 0, 32, 40, x, y, flip);
    }

    void standingAppearance(int x, int y) {
        if (customLook) {
            standHair(standingLayers[2], x, y, true);
            for (int i = 0; i < LOOK_ORDER.length; i++) {
                int k = LOOK_ORDER[i];
                if (k == 2)
                    standHair(standingLayers[k], x, y, false);
                else
                    img(standingLayers[k], x, y);
            }
        } else
            img(standingSuit, x, y);
    }

    Image heldArt(int id) {
        try {
            if (carry[id] == null)
                carry[id] = load("carry" + id);
        } catch (IOException ignored) {
        }
        return carry[id];
    }

    Image impactArt(int weapon) {
        try {
            if (impactArt[weapon] == null)
                impactArt[weapon] = load("impact" + weapon);
        } catch (IOException ignored) {
        }
        return impactArt[weapon];
    }

    Image backArt(int id) {
        try {
            if (backCarry[id] == null)
                backCarry[id] = load("back" + id);
        } catch (IOException ignored) {
        }
        return backCarry[id];
    }

    void openBag() {
        bagReturnMode = mode == 16 || mode == 10 || mode == 19 ? mode : 0;
        mode = 8;
        held = 0;
        fireKey = 0;
        game.charging = false;
        bagItem = 0;
        bag.open();
    }

    void refreshBag() {
        if (bagTab == 0 && !enabledWeapon(bagItem))
            bagItem = 0;
        try {
            for (int i = 0; i < 10; i++) {
                bagIcons[i] = null;
                bagIcons[i] = bagTab == 0 ? weapons[i] : load("item" + gender + "_" + (bagTab - 1) + "_" + i);
            }
        } catch (IOException ignored) {
            message("Thiếu ảnh vật phẩm");
        }
    }

    void equipBag() {
        bag.change(bagTab, bagItem, false);
    }

    void setEquipment(int kind, int item, boolean remove) {
        wornMask = ItemRules.maskAfter(wornMask, kind, remove);
        if (!remove) {
            if (kind == 0)
                equipped = item;
            else if (kind == 1)
                skin = item;
            else
                look[kind - 2] = item;
        }
        customLook = ItemRules.customAfter(wornMask, customLook, kind, remove);
        loadLook();
        inventory.save();
        saveBag();
        saveSettings();
    }

    Image walletCoin, walletMoney;

    void wallet(int x, int y) {
        if (walletCoin == null) {
            walletCoin = combatRoomArt("wallet-coin");
            walletMoney = combatRoomArt("wallet-money");
        }
        img(walletCoin, x, y);
        pcText("" + coins, x + 14, y + 1);
        img(walletMoney, x + 103, y);
        pcText("" + shoppingMoney, x + 117, y + 1);
    }

    void drawBag() {
        bag.draw();
    }

    // Offline test switches never use the server's account flags.
    boolean offlineGod;
    final OfflineVip offlineVip = new OfflineVip();
    static final int CHEAT_TOP = 44, CHEAT_STEP = 19, CHEAT_HEIGHT = 17;

    boolean cheatAllowed() {
        return !offlineTest && !quests.practice.active
                && (onlineAccount() ? economy.testCheats : entry.offline && hasProfile);
    }

    void openCheats() {
        if (!cheatAllowed()) {
            message(onlineAccount() ? "Admin chưa bật cheat hoặc đang luyện tập"
                    : "Vào nhân vật Offline trước khi dùng cheat");
            return;
        }
        if (mode == 7 || mode == 9 || mode == 14 || mode == 5)
            return;
        if (mode == 1 && !onlineBattle() && !game.input() && !offlineDungeon.active) {
            message("Chờ đến lượt để dùng cheat");
            return;
        }
        returnMode = mode;
        mode = 9;
        held = cameraHeld = fireKey = 0;
        if (!onlineBattle())
            game.charging = false;
        cheatSelection = 0;fragmentCheats.opened=false;
    }

    void applyOfflineGod() {
        if (!onlineAccount() && !offlineTest && !quests.practice.active) {
            Battle.Unit u = game.units[0];
            u.god = offlineGod;
            if (offlineGod && u.hp > 0)
                u.hp = u.maxHp;
        }
    }

    void cheat() {
        if (!cheatAllowed()) return;
        if(cheatSelection==(onlineAccount()?8:5)){if(returnMode!=0){message("Về sảnh để nhận mảnh Pet.");return;}fragmentCheats.opened=true;return;}
        if (onlineAccount()) {
            if (cheatSelection == 5) {
                if (returnMode != 0 || net.inBattle || net.roomId != 0 || net.busy || net.pending.length() > 0) {
                    message("Về sảnh để test hội thoại NPC"); return;
                }
                mode = 0; quests.opened = false; quests.guide.startPreview(); return;
            }
            net.requestCheat(cheatSelection); return;
        }
        switch (cheatSelection) {
            case 0:
                coins = (int)Math.min(999999L,(long)coins+100000L);
                shoppingMoney = (int)Math.min(999999L,(long)shoppingMoney+100000L);
                inventory.save(); saveSettings();
                message("Đã cộng xu và tiền mua sắm (tối đa 999999)"); return;
            case 1:
                offlineGod = !offlineGod;
                if (returnMode == 1) applyOfflineGod();
                message(offlineGod ? "Đã bật bất tử" : "Đã tắt bất tử"); return;
            case 2:
                for (int i = 0; i < WeaponCatalog.COUNT; i++)
                    if (WeaponCatalog.valid(i)) owned |= 1 << i;
                saveSettings(); bag.list();
                message("Đã mở khóa vũ khí"); return;
            case 3:
                int old = offlineVip.cards[0];
                offlineVip.cards[0] = Math.min(999999, old+10);
                if (!offlineVip.save()) { offlineVip.cards[0]=old; message("Chưa lưu được thẻ VIP"); return; }
                bag.list(); message("Đã thêm thẻ VIP 1"); return;
            case 4:
                cheatOfflineLevel(); return;
            default: return;
        }
    }

    // Offline character testing only; do not change a live battle or an online profile.
    void cheatOfflineLevel() {
        if (!cheatAllowed() || onlineAccount()) return;
        if (returnMode != 0) { message("Về đại sảnh để tăng cấp"); return; }
        if (quests.local.book.payoutId != 0) {
            message("Chưa lưu xong phần thưởng trước"); return;
        }
        int next = OfflineLevelCheat.nextExperience(experience);
        if (next == experience) { message("Đã đạt cấp 70"); return; }
        try {
            byte[] previous = QuestLocalPayout.read("gunny-exp757");
            byte[] data = OfflineLevelCheat.updatedRecord(previous, next, wins);
            QuestLocalPayout.write("gunny-exp757", data);
        } catch (Exception e) {
            message("Chưa lưu được cấp nhân vật"); return;
        }
        experience = next;
        message("Đã tăng lên cấp " + Progression.level(experience));
    }

    final PetFragmentCheats fragmentCheats=new PetFragmentCheats(this);
    int cheatOptions() { return onlineAccount()?9:6; }
    int cheatTop() { return onlineAccount()?47:76; }
    int cheatCloseY() { return onlineAccount()?229:194; }

    void drawCheats() {
        if(fragmentCheats.opened){fragmentCheats.draw();return;}
        boolean online=onlineAccount();
        panel(30, online?24:55, 260, online?211:155);
        center(online ? "CHEAT ONLINE • ADMIN" : "CHEAT OFFLINE", 160, online?32:63);
        String[] names = online ? new String[]{ "FULL ĐÁ + BÙA + TIỀN + VIP", "FULL LV70 + CƯỜNG HÓA +15",
                "BẤT TỬ: " + (economy.testGod ? "BẬT" : "TẮT"), "QUA ẢI PHÓ BẢN",
                "FULL BPOW", "TEST NPC • BỎ QUA TIẾN TRÌNH", "MỞ KHÓA TOÀN BỘ VŨ KHÍ", "MỞ KHÓA TẤT CẢ ĐẠO CỤ", "MẢNH PET • CHỌN ICON" }
                : new String[]{ "+100000 xu & +100000 tiền", "Bất tử: " + (offlineGod?"BẬT":"TẮT"), "Mở khóa tất cả vũ khí", "+10 thẻ VIP Lv1", "+1 cấp nhân vật (Lv" + Progression.level(experience) + ")", "Mảnh Pet • Chọn icon" };
        for (int i = 0; i < names.length; i++)
            button(names[i], 40, cheatTop() + i * CHEAT_STEP, 240, CHEAT_HEIGHT, cheatSelection == i);
        pcCenter("OK: áp dụng • Phím phải: đóng", 160, cheatCloseY()+3);
    }

    void loadProfile() {
        try {
            RecordStore rs = RecordStore.openRecordStore("gunny-profile", true);
            if (rs.getNumRecords() > 0) {
                DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(rs.getRecord(1)));
                gender = in.readUnsignedByte();
                playerName = in.readUTF();
                tutorialDone = in.readBoolean();
                hasProfile = true;
                in.close();
            }
            rs.closeRecordStore();
        } catch (Exception ignored) {
        }
    }

    void saveProfile() {
        if (offlineTest)
            return;
        if (onlineAccount()) {
            net.request("appearance");
            return;
        }
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(bytes);
            out.writeByte(gender);
            out.writeUTF(playerName);
            out.writeBoolean(tutorialDone);
            out.close();
            RecordStore rs = RecordStore.openRecordStore("gunny-profile", true);
            byte[] data = bytes.toByteArray();
            if (rs.getNumRecords() == 0)
                rs.addRecord(data, 0, data.length);
            else
                rs.setRecord(1, data, 0, data.length);
            rs.closeRecordStore();
            hasProfile = true;
        } catch (Exception ignored) {
        }
    }

    void loadCreation() {
        try {
            creation = load("bg3");
            try {
                chooseArt[0] = load("creation-hf47-hero0");
                chooseArt[1] = load("creation-hf47-hero1");
                creationCard = load("creation-hf47-card");
            } catch (IOException missingNewArt) {
                chooseArt[0] = load("choose0");
                chooseArt[1] = load("choose1");
            }
        } catch (IOException ignored) {
        }
        Image gold = combatRoomArt("auth714-button");
        if (gold != null) {
            creationChoiceButton = NativeUi.fit(gold, 72 * s, 18 * s, 5 * s);
            creationEnterButton = NativeUi.fit(gold, 116 * s, 25 * s, 5 * s);
        }
        Image input = combatRoomArt("auth714-input");
        if (input != null)
            creationNameInput = NativeUi.fit(input, 193 * s, 22 * s, 4 * s);
    }

    void editName() {
        if (onlineAccount() && net.choosingCharacter)
            return;
        typing.field("Tên nhân vật", playerName, 13, false, false, 87, 187, 185, new InlineText.Done() {
            public void accept(String text) {
                String value = text.trim();
                if (value.length() == 0)
                    return;
                playerName = value;
                if (onlineAccount() && !net.choosingCharacter && !net.busy && net.pending.length() == 0)
                    net.request("appearance");
                createFocus = 2;
            }
        });
    }

    void enterCharacter() {
        if (onlineAccount()) {
            if (net.busy || net.pending.length() > 0)
                return;
            net.request("appearance");
            return;
        }
        if (playerName.trim().length() == 0) {
            message("Hãy nhập tên nhân vật");
            return;
        }
        saveProfile();
        loadLook();
        creation = creationCard = creationChoiceButton = creationEnterButton = creationNameInput = null;
        chooseArt[0] = chooseArt[1] = null;
        training = false;
        openLobby();
    }

    // First-entry screen: existing Gunny artwork, native 320x240 layout.
    // Both portraits are the same size and all controls share the touch bounds
    // below.
    void creationFrame(int x, int y, int w, int h, boolean selected) {
        rect(x, y, w, h, 0x35271d);
        rect(x + 1, y + 1, w - 2, h - 2, selected ? 0xffd575 : 0x94714c);
        rect(x + 2, y + 2, w - 4, h - 4, 0x815539);
        rect(x + 3, y + 3, w - 6, h - 6, 0x203a49);
        line(x + 3, y + 3, x + w - 4, y + 3, selected ? 0xffe9ab : 0xb99b73);
    }

    void creationGoldButton(Image art, String label, int x, int y, int w, int h, boolean focused) {
        if (art != null)
            img(art, x, y);
        else {
            rect(x, y, w, h, 0x6a4019);
            rect(x + 1, y + 1, w - 2, h - 2, 0xffd66a);
            rect(x + 2, y + 2, w - 4, h - 4, 0xd78c25);
        }
        pcCenter(label, x + w / 2, y + (h - 10) / 2);
        if (focused)
            drawSelectionGlowPhase(x, y, w, h, 0);
    }

    void drawCreation() {
        if (wideLayout != null) { wideLayout.creation(); return; }
        all();
        rect(0, 0, 320, 240, 0x203a49);
        img(creation, 0, 0);
        // Native parchment card, pre-sized assets and matched foot baseline.
        creationFrame(57, 4, 206, 23, true);
        center("CHỌN NHÂN VẬT", 160, 9);
        for (int i = 0; i < 2; i++) {
            int x = 15 + i * 160;
            boolean selected = gender == i;
            if (creationCard != null)
                img(creationCard, x, 30);
            else
                creationFrame(x, 30, 130, 150, selected);
            pcCenter(i == 0 ? "NAM" : "NỮ", x + 65, 35);
            Image art = chooseArt[i];
            clip(x + 3, 44, 124, 114);
            if (art != null)
                img(art, x + (130 - art.getWidth() / s) / 2, creationCard != null ? 47 : 27);
            else if (portrait[i] != null)
                img(portrait[i], x + (130 - portrait[i].getWidth() / s) / 2, 55);
            all();
            if (selected)
                drawSelectionGlowPhase(x, 30, 130, 150, 0);
            creationGoldButton(creationChoiceButton, selected ? "ĐÃ CHỌN" : "CHỌN", x + 29, 159, 72, 18,
                    selected && createFocus == 0);
        }
        creationFrame(40, 182, 240, 26, false);
        pcText("Tên:", 49, 190);
        if (creationNameInput != null)
            img(creationNameInput, 84, 184);
        else {
            rect(84, 184, 193, 22, 0x6a4019);
            rect(86, 186, 189, 18, 0x785a36);
        }
        pcText(pcShort(playerName, 175), 91, 190);
        if (!onlineAccount() && createFocus == 1) {
            line(85, 185, 275, 185, 0xffdc76);
            line(85, 204, 275, 204, 0xffdc76);
            line(85, 185, 85, 204, 0xffdc76);
            line(275, 185, 275, 204, 0xffdc76);
        }
        creationGoldButton(creationEnterButton, "VÀO GAME", 102, 211, 116, 25, createFocus == 2);
        if (!onlineAccount())
            pcText("N: nhập tên", 8, 219);
        else
            pcText("OK: chọn", 8, 219);
    }

    synchronized void start() {
        running = true;
        if (loop == null) {
            loop = new Thread(this);
            loop.start();
        }
    }

    synchronized void suspend() {
        stopSliderHold();
        presentation.silence();
        presentation.cancelVibration();
        running = false;
        endMiniMap(false);
        miniMapReturning = false;
        clearAimInput();
        cameraHeld = held = 0;
        if (onlineBattle()) {
            if (fireKey != 0 && game.charging)
                net.command(2, 0);
            if (mode == 2)
                mode = 1;
        } else if (mode == 1 && !popup.opened && !typing.nativeActive())
            popup.pause();
        fireKey = 0;
        game.charging = false;
    }

    void stop() {
        quests.guide.tour.skipOnExit();
        presentation.shutdown();
        if (net != null)
            net.stop();
        alive = running = false;
        saveSettings();
    }

    protected void hideNotify() {
        suspend();
    }

    protected synchronized void showNotify() {
        if (mode == 2)
            mode = 1;
        running = true;
    }

    // Slow presentation time, never the collision-checked physics substeps.
    boolean projectilePacing() {
        return mode == 1 && !game.over && BattlePlaybackPacer.projectile(game.ballCount, game.bursts)
                && (onlineBattle() || !popup.pausedOffline);
    }

    final BattlePlaybackPacer pacer = new BattlePlaybackPacer();

    // Called under the canvas lock: no asset reload, HP/terrain/physics mutation or
    // ACK.
    void hf39ResetPlayback() {
        clearAimInput();
        pacer.reset();
        tribalArt.resetVisualClock();
    }

    public void run() {
        long previousLoop = 0, nextRender = 0;
        boolean loopClockReady = false;
        while (alive) {
            long began = System.currentTimeMillis();
            int tickPeriod = BattlePlaybackPacer.NORMAL_MS;
            if (running) {
                synchronized (this) {
                    if (loopClockReady && BattlePlaybackPacer.discontinuity(began, previousLoop)) {
                        hf39ResetPlayback();
                        nextRender = 0;
                    }
                    previousLoop = began;
                    loopClockReady = true;
                    frame++;
                    presentation.tick();
                    tickSliderHold(began);
                    // Do not update the lobby or quests behind the startup popup.
                    if (presentation.boot == 2) {
                        quests.tick();
                        angels.tick();
                        if(mode==8&&!net.busy)pets.refresh();
                        offlineLobby.tick();
                        forge.tick();
                        shop.tickPurchases();
                        if (mode == 5 && !presentation.resultPrelude() && !offlineTest && !quests.practice.active && net != null)
                            net.results.tick();
                        tickLoading();
                        syncAimInput();
                        if (muzzleTicks > 0)
                            muzzleTicks--;
                        if (resetPending) {
                            resetPending = false;
                            try {
                                beginMatch();
                                if (loadingRequested) {
                                    loadingRequested = false;
                                    loadTicks = 0;
                                    mode = 14;
                                }
                            } catch (Throwable e) {
                                message("Không đủ bộ nhớ. Hãy khởi động lại game.");
                                if (!onlineBattle() && !onlineAccount() && !quests.practice.active && !offlineTest) {
                                    returnOfflineEncounter(false);
                                    message("Không tải được trận. Đã trở về phòng hoặc sảnh.");
                                } else {
                                    if (lite)
                                        releaseBattleArt();
                                    mode = 0;
                                    if (offlineTest) {
                                        releaseBattleArt();
                                        finishOfflineTest();
                                    }
                                }
                            }
                        }
                        if (mode == 1 && !vip.battleReady)
                            prepareBattleAssets();
                        if (presentation.showFps && mode == 1 && !popup.pausedOffline)
                            frameGap.sample(began, projectilePacing());
                        else
                            frameGap.idle();
                        if (mode != 1 || !onlineBattle())
                            pacer.reset();
                        if ((mode==1||mode==3)&&!sfxInit)soundBattleEvents();
                        if (mode == 1 && onlineBattle()) {
                            boolean scene = SulanRules.cinematic(game) || net.chunks.scenePlayback()
                                    || AntCaveRules.dying(game) || queenDeathPending();
                            int steps = scene ? 1 : pacer.steps(System.currentTimeMillis(), projectilePacing());
                            if (scene)
                                pacer.reset();
                            for (int step = 0; step < steps && mode == 1 && onlineBattle(); step++) {
                                net.animate();
                                battleFeedback(); // observe each playback step, not just the final frame
                                // A catch-up tick may launch or reveal a projectile. Never
                                // consume another frame in the same render after that.
                                if (projectilePacing() || SulanRules.cinematic(game) || net.chunks.scenePlayback()
                                        || AntCaveRules.dying(game) || queenDeathPending()) {
                                    pacer.reset();
                                    break;
                                }
                            }
                            if (net.resultReady()) {
                                mode = 5;
                                held = fireKey = 0;
                            }
                            followCamera();
                            if (game.shotSerial != shootSound) {
                                shootSound = game.shotSerial;
                            }
                            battleFeedback();
                        } else if (mode == 1 && !popup.pausedOffline && powShotPending) {
                            tickPowSequence();
                            battleFeedback();
                        } else if (mode == 1 && !popup.pausedOffline) {
                            applyWaitingAim();
                            if (game.input() && isLocalTurn()) {
                                if ((held & 1) != 0)
                                    game.move(-1);
                                if ((held & 2) != 0)
                                    game.move(1);
                                long aimNow = System.currentTimeMillis();
                                int aim = aimFrameMask(aimNow) & 12;
                                if (aim != 0) {
                                    game.adjustAngle(aim == 4 ? 1 : -1);
                                    aimKeys.consume(aim, aimNow);
                                }
                            }
                            game.tick();
                            quests.lab.tick();
                            offlineLobby.battleTick();
                            if (offlineDungeon.active)
                                offlineDungeon.progress();
                            if (training && !game.over && game.active == 1 && !game.busy())
                                game.next();
                            followCamera();
                            syncBotPow();
                            syncTurnNotice();
                            if (game.shotSerial != shootSound) {
                                shootSound = game.shotSerial;
                                muzzleTicks = 5;
                            }
                            battleFeedback();
                            if (game.over && mode == 1) {
                                if(!training&&!offlineTest&&!offlineDungeon.active&&!quests.practice.active&&!quests.lab.active)new OfflineRankStats().record(this);
                                mode = 5;
                                arena.finishOffline();
                                held = 0;
                                if (quests.practice.active) {
                                    quests.practice.finish();
                                } else if (offlineTest) {
                                    /* diagnostic match: no rewards or profile writes */ } else if (offlineDungeon.active) {
                                    offlineDungeon.finish();
                                } else if (training) {
                                    if (game.winner == 0) {
                                        tutorialDone = true;
                                        saveProfile();
                                    }
                                } else {
                                    if (offlineCombat != null){
                                        int box=-1;
                                        if(game.winner==0&&!offlineGod){int kind=net.results.pvpKind();int candidate=DailyRewards.pvp(kind,(int)System.currentTimeMillis()^game.seed);try{if(candidate>=0){quests.gifts.payout.prepare(new int[12],candidate);box=candidate;}}catch(Exception ignored){}}
                                        quests.local.finishPvp(game, offlineCombat, map,box);
                                        if(box>=0&&quests.gifts.payout.recover())message("Nhận "+GiftBoxRules.NAMES[box]);
                                    }
                                    if (game.winner == 0)
                                        wins++;
                                    experience = (int) Math.min(2147483647L,
                                            experience + (game.winner == 0 ? 300L : 100L));
                                    saveExperience();
                                    saveSettings();
                                }
                            }
                        }
                        if(mode==3)battleFeedback(); // accepted props while the item panel is open
                        if (toastTicks > 0)
                            toastTicks--;
                        if (buffFlash > 0)
                            buffFlash--;
                        tickPeriod = BattlePlaybackPacer.period(projectilePacing());
                    }
                }
                if (presentation.showFps)
                    updateMs = (updateMs * 3
                            + (int) Math.min(1000L, BattlePlaybackPacer.elapsed(System.currentTimeMillis(), began)) + 2)
                            / 4;
                long renderNow = System.currentTimeMillis();
                // Keep original update/flight periods. Legacy low-power branch disabled in
                // E72/E6 releases.
                if (!lite || nextRender == 0 || renderNow >= nextRender
                        || BattlePlaybackPacer.discontinuity(renderNow, previousLoop)) {
                    if (lite) {
                        if (nextRender == 0 || renderNow - nextRender > 100 || renderNow < nextRender - 100)
                            nextRender = renderNow;
                        nextRender += 50;
                    }
                    repaint();
                    serviceRepaints();
                }
            }
            // Clamp sleep even if a speed tool moved currentTimeMillis backwards.
            if (!running) {
                synchronized (this) {
                    pacer.reset();
                }
                loopClockReady = false;
                nextRender = 0;
            }
            long wait = BattlePlaybackPacer.sleepDelay(tickPeriod, System.currentTimeMillis(), began);
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ignored) {
            }
        }
    }

    boolean requireWeapon() {
        if ((wornMask & 1) == 0 || (owned & (1 << equipped)) == 0) {
            popup.open("Gợi ý", "Không có trang bị vũ khí không thể bắt đầu", new String[] { "Đồng ý", "Hủy" }, 0);
            return true;
        }
        return false;
    }

    final java.util.Random mapRandom=new java.util.Random(System.currentTimeMillis());
    int lastRandomMap=-1;
    int randomPvpMap(){
        int index=mapRandom.nextInt(PVP_MAP_COUNT);
        if(PVP_MAP_COUNT>1&&MapCatalog.pvpId(index)==lastRandomMap)
            index=(index+1+mapRandom.nextInt(PVP_MAP_COUNT-1))%PVP_MAP_COUNT;
        return lastRandomMap=MapCatalog.pvpId(index);
    }
    void beginMatch() throws IOException {
        preparedActor=-1;
        beginMatch(training || !randomMap ? pvpMap() : randomPvpMap());
    }

    int pvpMap() {
        return MapCatalog.pvp(selectedMap) ? selectedMap : 0;
    }

    void releaseNpcArt() {
        queenCall = queenBow = queenDeath = queenArrow = queenIdle = queenShade = queenHit = queenTitle = speechFont = null;
        queenDeathStarted = 0;
        for (int i = 0; i < 2; i++) {
            antIdle[i] = antWalk[i] = antBeat[i] = null;
            for (int j = 0; j < antPoses[i].length; j++)
                antPoses[i][j] = null;
        }
        for (int i = 0; i < queenArrowRotations.length; i++)
            queenArrowRotations[i] = null;
        for (int i = 0; i < npc780.length; i++)
            npc780[i] = npcHud780[i] = npcHeader780[i] = null;
        bossFrame = bossHp = bossPortrait = null;
        for (int i = 0; i < antWasDead.length; i++) {
            antWasDead[i] = false;
            antDeathFrame[i] = antLastWalk[i] = antLastMoveFrame[i] = 0;
        }
        tribalArt.release();
        conditions.reset();
    }

    // Local JAR resources only. Called while Loading, never from paint.
    void prepareBattleAssets() {
        if (vip.battleReady)
            return;
        System.gc();
        try {
            loadBattleBase();
            combatTitles.prepare();
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        }
        if ((offlineLobby.match || quests.practice.active && quests.practice.lesson) && speechFont == null)
            try {
                speechFont = army.image(ArmyFont.SMALL, ArmyFont.INK);
            } catch (OutOfMemoryError low) {
            }
        // Current weapons, common item effects, HUD and projectiles already in base
        // cache.
        int mask = 0;
        for (int i = 0; i < game.unitCount; i++) {
            Battle.Unit u = game.units[i];
            int weapon = u.weapon;
            if (onlineBattle() && i < net.count && net.present[i] && u.npc == 0)
                weapon = net.weapon[i];
            if (WeaponCatalog.valid(weapon))
                mask |= 1 << weapon;
            if (i < 6 && u.npc == 0)
                try {
                    levelIcon(actorExp(i));
                } catch (OutOfMemoryError low) {
                }
        }
        try {
            combatWeapons.prepare(mask);
            propEffects.prepare();
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        }
        if ((mask & (1 << 8)) != 0)
            try {
                tribalArt.preloadPlayerSpear();
            } catch (OutOfMemoryError low) {
                /* keep original projectile fallback */ }
        // Prepare present NPCs through the shared Tribal cache before optional wings.
        if (game.dungeonStage == 6)
            tribalArt.preloadBattle();
        vip.prepareBattle();
        petBattle.prepare();
        hitReactions.prepare();
        powPortraits.prepare();
        if (game.dungeonStage >= 3)
            mask |= (1 << 0) | (1 << 5) | (1 << 8);
        try {
            for (int w=0;w<WeaponCatalog.COUNT;w++) if((mask&(1<<w))!=0 && (!combatWeapons.ready(w)||game.dungeonStage>=3&&(w==0||w==5||w==8))) {
                if(bullets[w]==null) bullets[w]=load("bullet"+w);
                if(trailArt[w]==null) trailArt[w]=load("trail"+w);
            }
        } catch (IOException failure) { throw new RuntimeException(failure.getMessage()); }
        for (int w = 0; w < 10; w++)
            if ((mask & (1 << w)) != 0) {
                if (Runtime.getRuntime().freeMemory() < (s == 1 ? 1024 : 3072) * 1024)
                    break;
                try {
                    heldArt(w);
                    backArt(w);
                    if ((!lite || presentation.effects)
                            && (!combatWeapons.ready(w) || game.dungeonStage >= 3 && (w == 0 || w == 5)))
                        impactArt(w);
                } catch (OutOfMemoryError low) {
                    break;
                }
            }
        try {
            if (Runtime.getRuntime().freeMemory() < (s == 1 ? 1024 : 3072) * 1024)
                return;
            if (fxLanding == null)
                fxLanding = combatEffect("flight-landing");
            if (fxBuff == null)
                fxBuff = combatEffect("buff-flash");
            if (iceDirections == null)
                iceDirections = combatRoomArt("ice762-directions");
            for (int i = 0; i < Battle.ITEM_COST.length; i++)
                if (BattleProps.valid(i)) {
                    loadout.icon(i);
                    loadout.grayIcon(i);
                }
            for (int i = 0; i < grayProps.length; i++)
                grayProp(i);
            if (loadout.frost == null)
                loadout.frost = loadout.effect("frost");
            if (loadout.freezeImpact == null)
                loadout.freezeImpact = loadout.effect("freeze-impact");
            loadout.ice();
            if (game.dungeonStage > 0 && game.dungeonStage < 3) {
                if (speechFont == null)
                    speechFont = army.image(ArmyFont.SMALL, ArmyFont.INK);
                for (int type = 1; type <= 2; type++) {
                    npc780[type] = combatRoomArt("npc780-" + type);
                    antIdle[type - 1] = combatRoomArt("npc780-idle-" + type);
                    antWalk[type - 1] = combatRoomArt("npc780-walk-" + type);
                    antBeat[type - 1] = combatRoomArt("npc780-beat-" + type);
                }
                if (game.dungeonStage == 2) {
                    npc780[3] = combatRoomArt("npc780-3");
                    queenArrow = combatRoomArt("npc780-queen-arrow");
                    queenIdle = combatRoomArt("npc780-queen-idle");
                    queenBow = combatRoomArt("npc780-queen-bow");
                    queenCall = combatRoomArt("npc780-queen-call");
                    queenHit = combatRoomArt("npc780-queen-hit");
                    queenDeath = combatRoomArt("npc780-queen-death");
                }
            }
            if (game.dungeonStage >= 3)
                tribalArt.preloadBattle();
        } catch (OutOfMemoryError low) {
            /* optional art may retain its original lazy fallback */ }
    }

    void releaseLoadingArt() {
        loading360Art=null;
        versusBg = versusLogo = versusOK = versusMode = versusTime = versusDigits = null;
        for (int i = 0; i < loadingHeroes.length; i++) {
            loadingHeroes[i] = versusPortrait[i] = null;
            loadingWidths[i] = 0;
        }
        for (int i = 0; i < dungeonLoadingCovers.length; i++)
            dungeonLoadingCovers[i] = null;
        vip.releaseLoadingArt();
    }

    // Only call when leaving the encounter, never when opening a pause/menu
    // overlay.
    void releaseBattleArt() {
        hitReactions.release();
        petBattle.release();
        pets.releaseHud();pets.skillKeys=false;
        powPortraits.release();
        releaseBattleBase();
        if (wideLayout != null) wideLayout.releaseArt();
        resetShotCamera();
        hudParticipantMask = 0;
        defeatedPortraitShade = null;
        releaseNpcArt();
        releaseLoadingArt();
        vip.release();
        combatWeapons.release();
        propEffects.release();
        studioArm.release();
        combatTitles.release();
        background = miniTerrain = opponentStanding = powCutin = aimSector = dialFace = fadeBuffer = null;
        aimPoseBody = aimPoseRear = aimPoseFront = null;
        aimPoseActor = -1;
        aimPoseLowMemory = false;
        pixels = scratch = slopePixels = slopeRotated = slopeLayer = fadePixels = dialPixels = dialRotated = miniSample = null;
        onlineGround = hardTerrain = null;
        mapSpawnPoints = null;
        powShotPending = false;
        powCutinTicks = 0;
        resetPowWorld();
        aimSectorMin = aimSectorMax = -1;
        miniDirty = true;
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = null;
            dirty[i] = true;
        }
        for (int i = 0; i < fadedUnits.length; i++) {
            fadedUnits[i] = null;
            slopeBody[i] = null;
        }
        for (int i = 0; i < actors.length; i++)
            actors[i] = actorStand[i] = null;
        for (int i = 0; i < impactArt.length; i++)
            impactArt[i] = null;
        if (net != null) {
            for (int i = 0; i < net.layers.length; i++)
                for (int j = 0; j < 6; j++)
                    net.layers[i][j] = null;
        }
        if (lite) {
            for (int i = 0; i < carry.length; i++)
                carry[i] = backCarry[i] = null;
            for (int i = 0; i < grayProps.length; i++)
                grayProps[i] = null;
            fxLanding = fxBuff = iceDirections = null;
        }
    }

    void beginMatch(int battleMap) throws IOException {
        preparedActor=-1;
        for (int i = 0; i < 6; i++)
            localBotIds[i] = -1;
        game.lessonRules = false;
        game.lessonStep = 0;
        game.combatObserver = null;
        offlineCombat = null;
        quests.beforeBattle();
        releaseBattleArt();
        loadout.releaseMenuArt();
        gifts.releaseArt();
        home.releaseArt();
        ranking.releaseArt();
        bag.releaseArt();
        shop.releaseArt();
        forge.releaseArt();
        tooltip.releaseArt();
        popup.releaseArt();
        ui.releaseArt();
        typing.releaseArt();
        if (lite && net != null)
            net.chat.close();
        if (dungeon != null)
            dungeon.releaseArt();
        if (net != null) {
            net.waiting.releaseArt();
            net.rooms.releaseArt();
            for (int i = 0; i < net.standing.length; i++)
                net.standing[i] = null;
        }
        for (int i = 0; i < stoneShop.icons.length; i++)
            stoneShop.icons[i] = null;

        presentation.offlineSearch = 0;
        emotions.reset();
        if (!onlineAccount() && !quests.practice.active && requireWeapon()) {
            mode = 10;
            loadingRequested = false;
            return;
        }

        endMiniMap(false);
        clearAimInput();
        freeCamera = cameraReturning = cameraOnPlayer = false;
        cameraHeld = 0;
        onlineGround = null;
        opponentStanding = null;
        if (net != null)
            net.results.reset();
        powShotPending = false;
        powCutinTicks = 0;
        powCutin = null;
        resetPowWorld();
        buffFlash = 0;
        for (int i = 0; i < 10; i++)
            impactArt[i] = null;
        for (int i = 0; i < 6; i++) {
            slopeBody[i] = null;
            actors[i] = actorStand[i] = versusPortrait[i] = null;
            loadingHeroes[i] = null;
            loadingWidths[i] = 0;
        }
        miniTerrain = null;
        miniDirty = true;
        held = 0;
        creation = creationCard = creationChoiceButton = creationEnterButton = creationNameInput = null;
        chooseArt[0] = chooseArt[1] = null;
        smallTitle = null;
        lobbyBackground = null;
        for (int i = 0; i < 10; i++) {
            shopArt[i] = null;
            bagIcons[i] = null;
            carry[i] = null;
            backCarry[i] = null;
        }
        portrait[0] = portrait[1] = null;
        for (int i = 0; i < tiles.length; i++)
            tiles[i] = null;
        pixels = scratch = null;
        background = null;
        System.gc();
        aimSector = null;
        aimSectorMin = aimSectorMax = -1;
        mapSpawnPoints = null;
        map = battleMap;
        presentation.prepareMap(map);
        background = load("bg" + map);
        Image terrain = load("land" + map);
        hardTerrain = new byte[(Battle.W * Battle.H + 7) / 8];
        DataInputStream hardIn = new DataInputStream(getClass().getResourceAsStream("/hard" + map + ".dat"));
        hardIn.readFully(hardTerrain);
        hardIn.close();
        onlineGround = new byte[(Battle.W * Battle.H + 7) / 8];
        DataInputStream groundIn = new DataInputStream(getClass().getResourceAsStream("/collision" + map + ".dat"));
        groundIn.readFully(onlineGround);
        groundIn.close();
        terrainWidth = Battle.W * s;
        terrainHeight = Battle.H * s;
        scratch = new int[60 * s * terrainHeight];
        {
            pixels = new int[terrainWidth * terrainHeight];
            terrain.getRGB(pixels, 0, terrainWidth, 0, 0, terrainWidth, terrainHeight);
            terrain = null;
            System.gc();
            for (int i = 0; i < tiles.length; i++)
                dirty[i] = true;
            rebuildTiles();
        }
        mapSpawnPoints = MapSpawns.read(getClass().getResourceAsStream("/spawn" + map + ".dat"));
        game.windLimit = Progression.windLimit(experience);
        game.start(twoPlayers);
        game.viewX = -25;
        game.viewY = -10000;
        game.viewWidth = Battle.W + 50;
        game.viewHeight = 10000 + Battle.H - 9;
        game.units[0].weapon = equipped;
        game.units[1].weapon = nextWeapon(equipped, 1);
        if (training) {
            game.units[0].x = 365;
            game.units[0].y = surface(365, 35);
            game.units[0].face = -1;
            game.units[1].x = 125;
            game.units[1].y = surface(125, 35);
            game.units[1].hp = 650;
            game.countdown = 450;
            game.refreshAim(game.units[0]);
            int best = 999999, bestAngle = 45;
            for (int a = Battle.minLocalAngle(game.units[0]); a <= Battle.maxLocalAngle(game.units[0]); a++) {
                int score = game.error(a, 55);
                if (score < best) {
                    best = score;
                    bestAngle = a;
                }
            }
            game.units[0].angle = bestAngle;
        }
        if (!training && !onlineAccount() && offlineLobby.match && !offlineDungeon.active && !offlineTest
                && !quests.practice.active) {
            if (offlineLobby.battleCount == 6)
                game.configureOnlineTeam();
            else if (offlineLobby.battleCount == 4)
                game.configureTeam(1);
            game.explicitHumans = true;
            for (int i = 0; i < game.unitCount; i++)
                game.units[i].human = i == 0;
            game.units[0].weapon = equipped;
            for (int i = 1; i < game.unitCount; i++) {
                int id = offlineLobby.bots[i];
                localBotIds[i] = id;
                actorSex[i] = botSex(id);
                actorSkin[i] = botSkin(id);
                game.units[i].botStyle = BotRoster.style(id);
                game.units[i].weapon = botWeapon(id);
                Battle.botKit(game.units[i], id);
                loadLocalBotArt(i, id);
            }
        } else if (!training && allyMode > 0 && chosenAllyBot >= 0) {
            game.configureTeam(allyMode);
            game.units[0].weapon = equipped;
            if (allyMode == 2) {
                actorSex[2] = botSex(chosenAllyBot);
                actorSkin[2] = botSkin(chosenAllyBot);
                game.units[2].weapon = botWeapon(chosenAllyBot);
                game.units[2].botStyle = BotRoster.style(chosenAllyBot);
                actors[2] = load("look" + actorSex[2] + "_0_" + actorSkin[2]);
                actorStand[2] = load("stand" + actorSex[2] + "_0_" + actorSkin[2]);
            } else
                applyLocalBot(2, chosenAllyBot);
            for (int i = 1; i < 4; i += 2)
                applyLocalBot(i, randomLocalBot());
        } else if (!training && !onlineAccount()) {
            applyLocalBot(1, randomLocalBot());
            opponentStanding = actorStand[1];
            opponentStandingGender = actorSex[1];
        }
        if (!training) {
            game.turnLimit = turnSeconds * 30;
            game.countdown = game.turnLimit;
        }
        game.angelSpending = new Battle.AngelSpending() {
            public boolean consume(int actor, int id) {
                return onlineBattle() || actor != 0 && !game.units[actor].human || angels.spend(actor, id);
            }
        };
        loadout.apply();
        for (int a = 0; a < game.unitCount; a++)
            for (int i = 0; i < AngelRules.COUNT; i++)
                game.units[a].angelCounts[i] = a == 0 || game.units[a].human ? angels.count(i) : 1;
        if (!onlineAccount())
            for (int i = 0; i < game.unitCount; i++) {
                game.units[i].experience = i == 0 ? experience
                        : Progression.botExperience(localBotIds[i] >= 0 ? localBotIds[i]
                                : i == 2 && chosenAllyBot >= 0 ? chosenAllyBot
                                        : actorSex[i] * 4 + Math.max(0, game.units[i].botStyle));
                if (i > 0 && ((game.explicitHumans || game.teams) ? !game.units[i].human : !game.hotseat) && !training && !offlineTest && !quests.practice.active && !offlineDungeon.active) {
                    int botId = localBotIds[i] >= 0 ? localBotIds[i] : actorSex[i] * 4 + Math.max(0, game.units[i].botStyle);
                    game.units[i].experience = Progression.matchedBotExperience(botId, experience);
                }
                if (i == 0)
                    ForgeRules.apply(game.units[i], economy.bonuses(), economy.ranks());
                else {
                    int[] ranks = new int[ForgeRules.SLOTS];
                    int rank = Progression.botForgeRank(game.units[i].experience);
                    for (int k = 0; k < ranks.length; k++)
                        ranks[k] = rank;
                    int bot = localBotIds[i];
                    ForgeRules.apply(game.units[i],
                            ForgeRules.equipped(ranks, actorSex[i], bot >= 0 ? BotRoster.mask(bot) : 3,
                                    game.units[i].weapon, actorSkin[i], bot >= 0 ? BotRoster.look(bot) : new int[5]),
                            ranks);
                }
                game.units[i].wingHp=i==0?vip.hp():0;
                ItemRules.apply(game.units[i],
                        i == 0 ? wornMask : localBotIds[i] >= 0 ? BotRoster.mask(localBotIds[i]) : 3);
                if (training && i > 0)
                    game.units[i].hp = 650;
            }
        if(!onlineAccount()&&!training&&!offlineTest&&jewels.local.load())JewelryRules.bind(game.units[0],jewels.local.state);
        game.petsDisabled=!onlineAccount()&&arena.battleActive;
        if(!onlineAccount()&&!training&&!offlineTest&&bag.pet.local.load())PetCombat.bind(game,0,bag.pet.local);
        if(!onlineAccount()&&!training&&!offlineTest)for(int a=1;a<game.unitCount;a++)if(game.units[a].npc==0&&(!offlineDungeon.active||a%2==0))BotSupportAI.bind(game,a,localBotIds[a]);
        if (quests.practice.active)
            quests.practice.prepare();
        else if (!onlineAccount() && entry.offline && !offlineTest) {
            applyOfflineGod();
            if (!training)
                observeOffline();
        }
        lastTurn = game.turn;
        feedbackTurn=-1;sfxInit=false;
        cameraActor = game.active;
        cameraX = training ? 85 : 65;
        cameraY = wideLayout != null ? Battle.clamp(game.units[0].y - 100,0,Battle.H - viewHeight()) : training ? 0 : 20;
        mode = 1;
        started = true;
        shootSound = hitSound = 0;
        presentation.sound.clearEffect();
        soundBattleEvents();
        toast = loadingRequested ? "" : "Đến lượt bạn!";
        toastTicks = loadingRequested ? 0 : 55;
    }

    void observeOffline() {
        offlineCombat = new CombatTracker(game) {
            protected void onTitle(int actor, int title, int turn) {
                super.onTitle(actor, title, turn);
                combatTitles.local(actor, title);
            }
        };
        game.combatObserver = offlineCombat;
    }

    // Same return destination for result cards, retreat and loading failure.
    // Save the room context before openLobby clears the encounter flags.
    void returnOfflineEncounter(boolean completed) {
        if (quests.lab.active) {
            quests.lab.leave();
            return;
        }
        if (onlineBattle() || onlineAccount())
            return;
        if (quests.practice.active) {
            quests.practice.leave();
            return;
        }
        if (offlineTest) {
            openLobby();
            return;
        }
        boolean expedition = offlineDungeon.active;
        boolean party = offlineLobby.match && !offlineLobby.quickMatch && offlineLobby.room > 0;
        int group = offlineLobby.kind;
        int nextStage = OfflineReturn.dungeonStage(offlineDungeon.stage, completed, game.winner == 0);
        int destination = OfflineReturn.destination(expedition, party, offlineDungeon.localRoomId > 0);
        popup.opened = false;
        popup.resumeOffline();
        presentation.settings = false;
        typing.cancel();
        pressTouch = -1;
        held = fireKey = cameraHeld = 0;
        net.social.opened = net.social.offlineInvite = false;
        net.create.opened = net.create.locked = false;
        net.create.secret = "";
        net.chat.leaveWaitingRoom();
        net.chat.roomSpeech.reset();
        emotions.reset();
        net.results.reset();
        game.combatObserver = null;
        offlineCombat = null;
        offlineDungeon.searching = offlineDungeon.guestReady = false;
        openLobby();
        if (destination == OfflineReturn.DUNGEON_ROOM) {
            offlineDungeon.returnRoom(nextStage);
            return;
        }
        offlineLobby.open(
                destination == OfflineReturn.DUNGEON_LIST ? 2 : destination == OfflineReturn.PARTY_ROOM ? group : 0);
        if (destination == OfflineReturn.PARTY_ROOM)
            offlineLobby.returnRoom();
        else {
            offlineLobby.room = 0;
            offlineLobby.match = false;
            offlineLobby.quickMatch = false;
        }
    }

    void openLobby() {
        releaseBattleArt();
        loadHomeBase();
        if (net != null && !net.inBattle)
            for (int i = 0; i < net.layers.length; i++)
                for (int j = 0; j < 6; j++)
                    net.layers[i][j] = null;
        offlineLobby.close();
        offlineLobby.match = false;
        offlineDungeon.active = false;
        forge.running = false;
        toastTicks = 0;
        resetPending = loadingRequested = false;
        presentation.offlineSearch = 0;
        resetPowWorld();
        endMiniMap(false);
        clearAimInput();
        freeCamera = cameraReturning = cameraOnPlayer = false;
        cameraHeld = 0;
        onlineGround = null;
        lobbySelection = -1;
        for (int i = 0; i < 10; i++)
            impactArt[i] = null;
        for (int i = 0; i < 6; i++) {
            slopeBody[i] = null;
            actors[i] = actorStand[i] = versusPortrait[i] = null;
            loadingHeroes[i] = null;
            loadingWidths[i] = 0;
        }
        slopePixels = slopeRotated = slopeLayer = null;
        miniTerrain = null;
        miniDirty = true;
        training = false;
        pixels = scratch = null;
        for (int i = 0; i < tiles.length; i++)
            tiles[i] = null;
        System.gc();
        held = 0;
        fireKey = 0;
        game.charging = false;
        mode = 0;
        menuSelection = 0;
        if (offlineTest) {
            finishOfflineTest();
            return;
        }
        loadPortraits();

    }

    // Camera only: do not change flight, burst timing or the shared server state.
    void resetShotCamera() {
        cameraTurn = -1;
        miniMapReturning = false;
        shotCameraGap = shotCameraVX = shotCameraVY = 0;
        shotCameraHeld = shotCameraFlying = slowShotReturn = false;
    }

    // Logical pixels per rendered tick, identical on E72 and E6.
    static final int SHOT_CAMERA_SPEED = 10, SHOT_RETURN_SPEED = 5, SHOT_CAMERA_ACCEL = 2;

    int shotCameraVelocity(int from, int to, int velocity, int limit) {
        int d = to - from;
        if (d == 0)
            return 0;
        int speed = Math.min(limit, Math.max(1, (Math.abs(d) + 5) / 6));
        int desired = d < 0 ? -speed : speed;
        int v = velocity + Battle.clamp(desired - velocity, -SHOT_CAMERA_ACCEL, SHOT_CAMERA_ACCEL);
        v = Battle.clamp(v, -limit, limit);
        // Brake before reversing. Never overshoot the requested target.
        if (d > 0 && v > d)
            v = d;
        if (d < 0 && v < d)
            v = d;
        return v;
    }

    void moveShotCamera(int x, int y, int speed) {
        shotCameraVX = shotCameraVelocity(cameraX, x, shotCameraVX, speed);
        shotCameraVY = shotCameraVelocity(cameraY, y, shotCameraVY, speed);
        int nx = Battle.clamp(cameraX + shotCameraVX, 0, Battle.W - 320);
        int ny = Battle.clamp(cameraY + shotCameraVY, 0, Battle.H - viewHeight());
        // Discard velocity lost at a map boundary.
        shotCameraVX = nx - cameraX;
        shotCameraVY = ny - cameraY;
        cameraX = nx;
        cameraY = ny;
        if (cameraX == x)
            shotCameraVX = 0;
        if (cameraY == y)
            shotCameraVY = 0;
    }

    void aimShotCamera(int x, int y) {
        impactCameraX = Battle.clamp(x - 160, 0, Battle.W - 320);
        impactCameraY = Battle.clamp(y - 100, 0, Battle.H - viewHeight());
    }

    Battle.Ball cameraProjectile() {
        // Track the oldest surviving flight until impact. Do not alternate
        // between volleys just because a younger ball enters the viewport.
        Battle.Ball oldest = null;
        for (int i = 0; i < game.ballCount; i++) {
            Battle.Ball b = game.balls[i];
            if (b == null)
                continue;
            if (oldest == null || b.age > oldest.age)
                oldest = b;
        }
        return oldest;
    }

    void catchShotCamera(int x, int y) {
        aimShotCamera(x, y + 18);
        // No instantaneous viewport-edge clamp: distant shots may be briefly
        // off screen, but the camera always travels smoothly toward them.
        moveShotCamera(impactCameraX, impactCameraY, SHOT_CAMERA_SPEED);
    }

    boolean followShotCamera() {
        Battle.Ball b = cameraProjectile();
        if (b != null) {
            shotCameraFlying = shotCameraHeld = true;
            shotCameraGap = 0;
            slowShotReturn = false;
            catchShotCamera(b.x / 256, b.y / 256);
            return true;
        }
        if (!shotCameraHeld && game.blastCount == 0 && game.damagePopupCount == 0)
            return false;
        if (shotCameraFlying || !shotCameraHeld) {
            int best = -1, age = 9999;
            for (int i = 0; i < game.damagePopupCount; i++)
                if (game.damagePopups[i].age <= age) {
                    best = i;
                    age = game.damagePopups[i].age;
                }
            if (best >= 0 && age <= 12) {
                Battle.DamagePopup d = game.damagePopups[best];
                aimShotCamera(d.x, d.y + 24);
            } else {
                best = -1;
                age = 9999;
                for (int i = 0; i < game.blastCount; i++)
                    if (game.blasts[i].time <= age) {
                        best = i;
                        age = game.blasts[i].time;
                    }
                if (best >= 0 && age <= 12) {
                    Battle.Blast d = game.blasts[best];
                    aimShotCamera(d.x, d.y);
                }
            }
            shotCameraGap = 0;
        }
        shotCameraFlying = false;
        shotCameraHeld = true;
        if (shotCameraGap < 8)
            shotCameraGap++;
        // Between volleys, show the impact briefly, then ease back to the
        // shooter. For the final volley, retain the damage display until done.
        boolean returning = game.bursts > 0 ? shotCameraGap >= 8 : game.blastCount == 0 && game.damagePopupCount == 0;
        if (returning) {
            slowShotReturn = true;
            Battle.Unit shooter = game.units[game.active];
            int tx = Battle.clamp(shooter.x - 160, 0, Battle.W - 320),
                    ty = Battle.clamp(shooter.y - 100, 0, Battle.H - viewHeight());
            moveShotCamera(tx, ty, SHOT_RETURN_SPEED);
        } else {
            moveShotCamera(impactCameraX, impactCameraY, SHOT_CAMERA_SPEED);
        }
        return true;
    }

    void followCamera() {
        if (pressTouch == 4 && (miniDragTurn != game.turn || miniDragActor != game.active
                || !miniMapAvailable())) endMiniMap(false);
        if (miniMapReturning && (!battleControlsVisible() || game.busy() || game.pendingNext)) {
            miniMapReturning = cameraReturning = false;
        }
        if (cameraActor != game.active || cameraTurn != game.turn) {
            miniMapReturning = false;
            slowShotReturn = shotCameraHeld || slowShotReturn;
            cameraTurn = game.turn;
            shotCameraGap = 0;
            shotCameraHeld = shotCameraFlying = false;
            impactCameraX = cameraX;
            impactCameraY = cameraY;
            cameraActor = game.active;
            freeCamera = cameraReturning = cameraOnPlayer = false;
            cameraHeld = 0;
        }
        if (freeCamera) {
            shotCameraVX = shotCameraVY = 0;
            if ((cameraHeld & 1) != 0)
                cameraX -= 4;
            if ((cameraHeld & 2) != 0)
                cameraX += 4;
            if ((cameraHeld & 4) != 0)
                cameraY -= 4;
            if ((cameraHeld & 8) != 0)
                cameraY += 4;
            cameraX = Battle.clamp(cameraX, 0, Battle.W - 320);
            cameraY = Battle.clamp(cameraY, -80, Battle.H - viewHeight());
            return;
        }
        if (cameraReturning) {
            shotCameraVX = shotCameraVY = 0;
            Battle.Unit target = game.units[playerActor()];
            int x = Battle.clamp(target.x - 160, 0, Battle.W - 320),
                    y = Battle.clamp(target.y - 100, 0, Battle.H - viewHeight());
            cameraX = cameraApproach(cameraX, x);
            cameraY = cameraApproach(cameraY, y);
            if (cameraX == x && cameraY == y)
                miniMapReturning = cameraReturning = false;
            return;
        }
        // Flash PetBeatAction centres the map on the bomb's final targetPoint.
        // Keep manual/free camera priority and return normally after the pet phase.
        if(PetCombat.phase(game)&&game.units[game.active].pet.fxTicks>0){
            int x=Battle.clamp(PetCombat.beatCoordinate(game,game.active,true)-160,0,Battle.W-320);
            int y=Battle.clamp(PetCombat.beatCoordinate(game,game.active,false)-100,-80,Battle.H-viewHeight());
            cameraX=cameraApproach(cameraX,x);cameraY=cameraApproach(cameraY,y);return;
        }
        if (!SulanRules.stomping(game) && !SulanRules.cinematic(game)
                && !(TribalRules.active(game) && game.tribalState == TribalRules.OPENING && game.tribalFx > 0)
                && !AntCaveRules.dying(game) && followShotCamera())
            return;
        int tx, ty;
        boolean queenDialogue = !TribalRules.active(game)
                && (AntCaveRules.introducing(game) && game.botPhase < AntCaveRules.GUARD_ENTRY
                        || AntCaveRules.dying(game)
                        || AntCaveRules.summoning(game) && game.botPhase < AntCaveRules.REINFORCEMENTS + 45
                        || game.botPhase == AntCaveRules.QUEEN_THREAT || game.botPhase == AntCaveRules.QUEEN_HIT
                        || game.botPhase == AntCaveRules.QUEEN_SUCCESS);
        // Queen hit/threat dialogue can remain set during projectile flight.
        // Follow the live projectile before any queen/guard dialogue framing.
        boolean queenProjectile = game.dungeonStage == 2 && game.ballCount > 0;
        if (queenProjectile) {
            Battle.Ball b = game.balls[0];
            tx = b.x / 256 - 160;
            ty = b.y / 256 - 82;
        } else if (SulanRules.stomping(game) || SulanRules.cinematic(game)
                || TribalRules.active(game) && game.tribalState == TribalRules.OPENING && game.tribalFx > 0) {
            int elapsed = 120 - game.tribalFx, slot = SulanRules.active(game) ? SulanRules.cameraActor(game)
                    : TribalRules.twins(game) ? TribalRules.introActor(game) : elapsed < 25 ? 0 : game.active;
            if (slot == 0 && onlineBattle())
                slot = playerActor();
            tx = game.units[slot].x - 160;
            ty = game.units[slot].y - (game.units[slot].npc == 0 ? 135 : 170);
        } else if (AntCaveRules.antOpening(game)
                || AntCaveRules.introducing(game) && game.botPhase < AntCaveRules.QUEEN_SPEECH) {
            boolean ants = AntCaveRules.antOpening(game);
            int elapsed = game.botPhase - (ants ? AntCaveRules.ANT_INTRO : AntCaveRules.QUEEN_INTRO);
            int slot = elapsed < 12 ? 0 : elapsed < 23 ? 2 : 4;
            if (elapsed >= 30)
                slot = game.active;
            if (game.units[slot].hp <= 0)
                slot = 0;
            tx = game.units[slot].x - 160;
            ty = game.units[slot].y - (slot == 1 ? 195 : 135);
        } else if ((AntCaveRules.introducing(game) && game.botPhase >= AntCaveRules.GUARD_ENTRY
                || AntCaveRules.summoning(game) && !queenDialogue)
                && game.units[3].hp > 0) {
            Battle.Unit guard = game.units[3];
            tx = guard.x - 160;
            ty = guard.y - 138;
        } else if (queenDialogue) {
            tx = game.units[1].x - 160;
            ty = game.units[1].y - 195;
        } else if (game.ballCount > 0) {
            Battle.Ball b = game.balls[0];
            tx = b.x / 256 - 160;
            ty = b.y / 256 - 82;
        } else if (cameraOnPlayer) {
            Battle.Unit u = game.units[playerActor()];
            tx = u.x - 160;
            ty = u.y - 100;
        } else {
            Battle.Unit u = game.units[game.active];
            tx = u.x - 160;
            ty = u.y - 100;
        }
        tx = Math.max(0, Math.min(Battle.W - 320, tx));
        ty = Battle.clamp(ty, queenDialogue && !queenProjectile ? -100 : 0, Battle.H - viewHeight());
        // Keep dungeon cinematics and explicit camera controls unchanged.
        if (slowShotReturn && !queenDialogue && !queenProjectile && !SulanRules.stomping(game)
                && !SulanRules.cinematic(game)
                && !(TribalRules.active(game) && game.tribalState == TribalRules.OPENING && game.tribalFx > 0)
                && !AntCaveRules.antOpening(game) && !AntCaveRules.introducing(game) && !AntCaveRules.summoning(game)) {
            moveShotCamera(tx, ty, SHOT_RETURN_SPEED);
            if (cameraX == tx && cameraY == ty)
                slowShotReturn = false;
        } else {
            shotCameraVX = shotCameraVY = 0;
            cameraX = cameraApproach(cameraX, tx);
            cameraY = cameraApproach(cameraY, ty);
            if (Math.abs(cameraX - tx) < 4)
                cameraX = tx;
            if (Math.abs(cameraY - ty) < 4)
                cameraY = ty;
        }
    }

    int[] mapSpawnPoints;

    public int[] spawnPoints() {
        return mapSpawnPoints;
    }

    void resetOnlineTerrain() throws IOException {
        net.revision = 0;
        {
            Image terrain = load("land" + map);
            terrain.getRGB(pixels, 0, terrainWidth, 0, 0, terrainWidth, terrainHeight);
        }
        {
            if (onlineGround == null)
                onlineGround = new byte[(Battle.W * Battle.H + 7) / 8];
            DataInputStream in = new DataInputStream(getClass().getResourceAsStream("/collision" + map + ".dat"));
            in.readFully(onlineGround);
            in.close();
        }
        for (int i = 0; i < tiles.length; i++)
            dirty[i] = true;
        miniDirty = true;
    }

    boolean terrainReady() {
        return pixels != null;
    }

    byte[] onlineGround;

    public boolean solid(int x, int y) {
        if (x < 0 || x >= Battle.W || y < 0 || y >= Battle.H)
            return false;
        if (onlineGround != null) {
            int i = y * Battle.W + x;
            return (onlineGround[i >> 3] & (1 << (i & 7))) != 0;
        }
        if ((map == 6 || map == 7) && hardTerrain != null) {
            int bit = y * Battle.W + x;
            return (hardTerrain[bit >> 3] & 1 << (bit & 7)) != 0;
        }
        return pixels != null && (pixels[(y * s) * terrainWidth + x * s] >>> 24) > 96;
    }

    public int surface(int x, int from) {
        if (x < 3 || x >= Battle.W - 3)
            return Battle.H + 30;
        for (int y = Math.max(0, from); y < Battle.H; y++)
            if (solid(x - 2, y) || solid(x + 2, y))
                return y;
        return Battle.H + 30;
    }

    public void crater(int x, int y, int r) {
        if (map >= 8 && map <= 11)
            return;
        if (onlineGround != null)
            for (int py = Math.max(0, y - r); py <= Math.min(Battle.H - 1, y + r); py++)
                for (int px = Math.max(0, x - r); px <= Math.min(Battle.W - 1, x + r); px++)
                    if ((px - x) * (px - x) + (py - y) * (py - y) <= r * r && diggable(px, py)) {
                        int i = py * Battle.W + px;
                        onlineGround[i >> 3] &= ~(1 << (i & 7));
                    }
        miniDirty = true;
        int cx = x * s, cy = y * s, rr = r * s, outer = rr + 2 * s;
        int start = Math.max(0, cx - outer), end = Math.min(terrainWidth - 1, cx + outer);

        for (int py = Math.max(0, cy - outer); py < Math.min(terrainHeight, cy + outer + 1); py++)
            for (int px = start; px <= end; px++) {
                if (!diggable(px / s, py / s))
                    continue;
                int dx = px - cx, dy = py - cy, d = dx * dx + dy * dy, idx = py * terrainWidth + px;
                if (d <= rr * rr)
                    pixels[idx] = 0;
                else if (d <= outer * outer) {
                    int p = pixels[idx];
                    pixels[idx] = (p & 0xff000000) | ((p & 0x00fefefe) >>> 1);
                }
            }
        for (int i = start / (60 * s); i <= end / (60 * s) && i < tiles.length; i++)
            dirty[i] = true;
    }

    void rebuildTiles() {
        if (pixels == null)
            return;
        int tw = 60 * s;
        for (int i = 0; i < tiles.length; i++)
            if (dirty[i]) {
                for (int y = 0; y < terrainHeight; y++)
                    System.arraycopy(pixels, y * terrainWidth + i * tw, scratch, y * tw, tw);
                tiles[i] = null;
                tiles[i] = Image.createRGBImage(scratch, tw, terrainHeight, true);
                dirty[i] = false;
            }
    }

    // Smoothed UI frame rate, shown only when enabled in settings.
    private long fpsWindowStart;
    private int fpsWindowFrames, fpsValue;
    private String fpsText = "FPS 0", netText = "", netText2 = "";
    private long lastNetRx, lastNetTx;
    private volatile int updateMs, paintMs;
    final FrameGapMonitor frameGap = new FrameGapMonitor();
    String gapText = "";
    // Visible only with the existing FPS setting, on Sulan's online encounter.
    final String[] sulanDiagLines = new String[11];
    long sulanDiagAt;
    int sulanDiagRoom = -1;

    static long diagAge(long now, long then) {
        return then <= 0 ? -1 : Math.max(0, now - then);
    }

    static int diagFlag(boolean b) {
        return b ? 1 : 0;
    }

    void drawSulanDiagnostic(long now) {
        if (mode != 1 || !onlineBattle() || !SulanRules.active(game) || popup.opened || typing.active())
            return;
        OnlineChunks ch = net.chunks;
        Battle b = game;
        if (sulanDiagRoom != net.roomId || now - sulanDiagAt >= 500) {
            sulanDiagRoom = net.roomId;
            sulanDiagAt = now;
            sulanDiagLines[0] = "HF28 R" + net.roomId + " T" + b.turn + "/" + net.diagServerTurn + " Rx" + ch.received
                    + "/" + ch.completed + " Fx" + b.tribalFx;
            sulanDiagLines[1] = "Next" + diagFlag(b.pendingNext) + " ACK" + diagFlag(net.resolutionSeen) + " Own"
                    + diagFlag(ch.ownPending) + " End" + diagFlag(ch.terminal) + " B" + b.ballCount;
            sulanDiagLines[2] = "Scene" + diagFlag(ch.scenePlayback()) + " W" + diagFlag(ch.waitingForNext) + " OwnMs"
                    + diagAge(now, ch.ownSince) + " Err" + net.diagFailures;
        }
        all();
        int y = 149;
        for (int i = 0; i < 3; i++) {
            rect(0, y + i * 11, Math.min(255, pcWidth(sulanDiagLines[i]) + 6), 11, 0x21170e);
            pcText(pcShort(sulanDiagLines[i], 249), 3, y + i * 11);
        }
    }

    boolean portraitViewport;
    Image portraitSurface;
    Native360Layout wideLayout;

    int pointerX(int x, int y) {
        if (wideLayout != null) return wideLayout.pointerX(x, y);
        return portraitViewport ? y - (getHeight() - 320 * s) / 2 : x;
    }

    int pointerY(int x, int y) {
        if (wideLayout != null) return wideLayout.pointerY(x, y);
        return portraitViewport ? 240 * s - 1 - (x - (getWidth() - 240 * s) / 2) : y;
    }

    protected synchronized void paint(Graphics graphics) {
        long paintStart = presentation.showFps ? System.currentTimeMillis() : 0;
        portraitViewport = wideLayout == null && getWidth() < 320 * s && getWidth() >= 240 * s && getHeight() >= 320 * s;
        if (portraitViewport) {
            if (portraitSurface == null)
                portraitSurface = Image.createImage(320 * s, 240 * s);
            paintGame(portraitSurface.getGraphics());
            graphics.setClip(0, 0, getWidth(), getHeight());
            graphics.setColor(0x10182a);
            graphics.fillRect(0, 0, getWidth(), getHeight());
            graphics.drawRegion(portraitSurface, 0, 0, 320 * s, 240 * s, Sprite.TRANS_ROT90, (getWidth() - 240 * s) / 2,
                    (getHeight() - 320 * s) / 2, Graphics.TOP | Graphics.LEFT);
        } else {
            portraitSurface = null;
            paintGame(graphics);
        }
        if (paintStart != 0)
            paintMs = (paintMs * 3
                    + (int) Math.min(1000L, BattlePlaybackPacer.elapsed(System.currentTimeMillis(), paintStart)) + 2)
                    / 4;
    }

    void paintGame(Graphics graphics) {
        g = graphics;
        boolean offscreen = portraitViewport || wideLayout != null;
        ox = offscreen ? 0 : (getWidth() - 320 * s) / 2;
        oy = offscreen ? 0 : (getHeight() - 240 * s) / 2;
        g.setColor(0x10182a);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (wideLayout != null) wideLayout.begin(graphics);
        // Startup owns the whole screen: no lobby/quest/toast overlays.
        if (presentation.boot < 2) {
            presentation.draw();
            return;
        }
        net.chat.roomSpeech.beginFrame();
        if (mode == 19) {
            offlineDungeon.draw();
        } else if (mode == 18) {
            forge.draw();
        } else if (mode == 17) {
            maps.draw();
        } else if (mode == 16) {
            net.draw();
            // Room browser: no chat launch overlay; Enter/G still open chat.
        } else if (mode == 14)
            drawVersus();
        else if (mode == 15) {
            drawBattleSetup();
            drawBotList();
        } else if (mode == 12) {
            drawBattleSetup();
            drawRoomMapPicker();
        } else if (mode == 13) {
            drawBattleSetup();
            drawRoomHelp();
        } else if (mode == 11)
            drawPlayerInfo();
        else if (mode == 10)
            drawBattleSetup();
        else if (mode == 8)
            drawBag();
        else if (mode == 9) {
            if (terrainReady())
                drawBattle();
            else
                drawLobby();
            drawCheats();
        } else if (mode == 7)
            drawCreation();
        else if (mode == 0) {
            drawLobby();
        } else if (mode == 5) {
            // Finish the last combat banners over the battlefield before painting results.
            if (quests.practice.active)
                quests.practice.result();
            else if ((combatTitles.size > 0 || presentation.resultPrelude()) && terrainReady())
                drawBattle();
            else
                drawResult();
        } else if (mode == 6)
            drawShop();
        else {
            drawBattle();
            if (mode == 3)
                drawTools();
            else if (mode == 4)
                drawHelp();
            else if (mode == 5)
                drawResult();
        }
        if (mode == 1 || mode == 5)
            combatTitles.draw(System.currentTimeMillis());
        presentation.drawBattleResult();
        quests.guide.drawCoach();
        quests.lab.draw();
        if (mode == 0 && ranking.opened)
            ranking.draw();
        if(mode==0&&arena.opened)arena.draw();
        if (mode == 0 && net.social.opened)
            net.social.draw();
        if (!net.soloSearching()) {
            if (net.chat.lobby())
                net.chat.draw();
            net.chat.roomSpeech.draw();
            presentation.draw();
            if (mode == 16 && !net.logged && !quests.opened)
                pcText("Q: NPC / Luyện tập", 7, 228);
            if (mode == 0 && offlineLobby.opened && !onlineAccount() && !quests.opened && !presentation.settings
                    && !ranking.opened)
                offlineLobby.draw();
            if (offlineLobby.friendsOverlay)
                offlineLobby.chatUI().draw();
            if (quests.opened)
                quests.draw();
            quests.guide.draw();
            quests.guide.tour.drawTarget();
            battleAchievements.draw();
            if(loadout.classicWide!=null)loadout.classicWide.drawPopup();
            popup.draw();
            typing.draw();
            keyBindings.draw();
        }
        if (mode != 14 && !offlineLobby.searching && !net.soloSearching() && presentation.boot == 2 && toastTicks > 0
                && !popup.opened && !keyBindings.opened && (!quests.opened || toast.startsWith("Đã nhận")) && !quests.guide.opened
                && !((mode == 1 || mode == 5) && combatTitles.size > 0))
            drawBattleNotice();
        // HF32: forge result above the toast; interactive modal dialogs stay
        // unobscured.
        if (mode == 18 && presentation.boot == 2 && !net.soloSearching() && !popup.opened && !presentation.settings
                && !typing.active())
            forge.drawResultOverlay();
        if (presentation.showFps) {
            long now = System.currentTimeMillis();
            if (fpsWindowStart == 0)
                fpsWindowStart = now;
            fpsWindowFrames++;
            if (now - fpsWindowStart >= 1000) {
                fpsValue = (int) (fpsWindowFrames * 1000L / Math.max(1L, now - fpsWindowStart));
                fpsText = "FPS " + fpsValue + ((onlineBattle() || offlineTest) ? " U" + updateMs + " P" + paintMs : "");
                gapText = (onlineBattle() || offlineTest)
                        ? "Gap " + frameGap.takeWindowPeak() + "ms Shot " + frameGap.shotPeak() + "ms"
                        : "";
                if (onlineBattle()) {
                    long rx = net.tcp.rxBytes + net.events.transport.rxBytes,
                            tx = net.tcp.txBytes + net.events.transport.txBytes;
                    long ms = Math.max(1, now - fpsWindowStart);
                    long rxRate = Math.max(0, rx - lastNetRx) * 1000 / ms,
                            txRate = Math.max(0, tx - lastNetTx) * 1000 / ms;
                    lastNetRx = rx;
                    lastNetTx = tx;
                    netText = "RTT " + net.tcp.rtt + " J " + net.tcp.jitter + " RX/TX " + rxRate + "/" + txRate
                            + " B/s";
                    netText2 = "RAM "
                            + ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024) + "K Q "
                            + net.queueCount + " B " + net.chunks.bufferedFrames() + " G " + net.chunks.underruns;
                } else {
                    netText = netText2 = "";
                    lastNetRx = lastNetTx = 0;
                }
                fpsWindowFrames = 0;
                fpsWindowStart = now;
            }
            all();
            rect(0, 0, Math.min(180, Math.max(48, pcWidth(fpsText) + 6)), 14, 0x21170e);
            pcText(fpsText, 3, 2);

            if (onlineBattle() && netText.length() > 0 && !(mode == 1 && SulanRules.active(game))) {
                rect(0, 14, 240, 26, 0x21170e);
                pcText(netText, 3, 15);
                pcText(netText2, 3, 28);
            }
            if ((onlineBattle() || offlineTest) && mode == 1 && gapText.length() > 0
                    && !(onlineBattle() && SulanRules.active(game))) {
                int y = onlineBattle() ? 40 : 14;
                rect(0, y, Math.min(240, pcWidth(gapText) + 6), 13, 0x21170e);
                pcText(gapText, 3, y + 1);
            }
            drawSulanDiagnostic(now);
        } else {
            fpsWindowStart = 0;
            fpsWindowFrames = fpsValue = 0;
            fpsText = "FPS 0";
        }
    }

    void clip(int x, int y, int w, int h) {
        if (wideLayout != null && wideLayout.ui()) { h = wideLayout.height(y, h); y = wideLayout.y(x, y); }
        g.setClip(ox + x * s, oy + y * s, w * s, h * s);
    }

    void all() {
        clip(0, 0, 320, 240);
    }

    void rect(int x, int y, int w, int h, int c) {
        if (wideLayout != null && wideLayout.ui()) { h = wideLayout.height(y, h); y = wideLayout.y(x, y); }
        g.setColor(c);
        g.fillRect(ox + x * s, oy + y * s, w * s, h * s);
    }

    void line(int x, int y, int xx, int yy, int c) {
        if (wideLayout != null && wideLayout.ui()) { y = wideLayout.y(x, y); yy = wideLayout.y(xx, yy); }
        g.setColor(c);
        g.drawLine(ox + x * s, oy + y * s, ox + xx * s, oy + yy * s);
    }

    void oval(int x, int y, int w, int h, int c) {
        if (wideLayout != null && wideLayout.ui()) y = wideLayout.y(x, y);
        g.setColor(c);
        g.fillArc(ox + x * s, oy + y * s, w * s, h * s, 0, 360);
    }

    void img(Image im, int x, int y) {
        if (im != null && wideLayout != null && wideLayout.image(im, x, y)) return;
        if (im != null)
            g.drawImage(im, ox + x * s, oy + y * s, Graphics.TOP | Graphics.LEFT);
    }

    void part(Image im, int x, int y, int w, int h, int px, int py, boolean flip) {
        if (im != null && w == 32 && h == 40 && im.getHeight() == 48 * s) {
            x = x / 32 * 48;
            w = h = 48;
            px -= 8;
            py -= 4;
        }
        if (im != null && wideLayout != null && wideLayout.ui()) {
            int top = wideLayout.y(px, py);
            wideLayout.hit(px, py, w, h, top, h);
            py = top;
        }
        if (im != null)
            g.drawRegion(im, x * s, y * s, w * s, h * s, flip ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE, ox + px * s,
                    oy + py * s, Graphics.TOP | Graphics.LEFT);
    }

    int[] glyphLow, glyphVietnamese;

    int glyph(char c) {
        if (glyphLow != null) {
            if (c < 512)
                return glyphLow[c];
            if (c >= 0x1e80 && c < 0x1f00)
                return glyphVietnamese[c - 0x1e80];
        }
        for (int i = 0; i < glyphs.length; i++)
            if (glyphs[i] == c)
                return i;
        return 31;
    }

    boolean smallBattleText() {
        return mode >= 1 && mode <= 4;
    }

    int textWidth(String value) {
        return army.width(value, smallBattleText() ? ArmyFont.SMALL : ArmyFont.LARGE);
    }

    void text(String value, int x, int y) {
        if (smallBattleText())
            pcText(value, x, y + 1);
        else
            army.draw(value, x, y, ArmyFont.LARGE, army.image(ArmyFont.LARGE, ArmyFont.INK));
    }

    void center(String value, int x, int y) {
        text(value, x - textWidth(value) / 2, y);
    }

    void panel(int x, int y, int w, int h) {
        rect(x, y, w, h, 0x283b58);
        rect(x + 1, y + 1, w - 2, h - 2, 0x526987);
        rect(x + 2, y + 2, w - 4, h - 4, 0x192b45);
        line(x + 2, y + 2, x + w - 3, y + 2, 0x91b6d2);
        line(x + 2, y + h - 3, x + w - 3, y + h - 3, 0x0a172b);
    }

    void button(String label, int x, int y, int w, int h, boolean selected) {
        ui.button(label, x, y, w, h, selected);
    }

    int lobbyIconY(int index, int height) {
        return index == 2 ? 92 - height / 2 : 237 - height;
    }

    void drawMenuBackground() {
        all();
        if(!home.studioArt.draw(-1)) { loadLegacyLobbyArt(); img(lobbyBackground,0,0); }
    }

    void drawLobby() {
        home.draw();
    }

    void drawLegacyLobby() {
        loadHomeBase();loadLegacyLobbyArt();
        all();
        img(lobbyBackground,0,0);
        for (int i = 0; i < 5; i++) {
            boolean selected = i == lobbySelection;
            Image icon = lobbyMenu[i * 2 + (selected ? 1 : 0)];
            int w = icon.getWidth() / s, h = icon.getHeight() / s, x = LOBBY_X[i] - w / 2, y = lobbyIconY(i, h);
            img(icon, x, y);
            if (i == 2)
                img(lobbyHallLabel, LOBBY_X[i] - 24, 141);
        }
        if (onlineLabel == null) {
            onlineLabel = combatRoomArt("lobby-online-label");
            onlineHover = combatRoomArt("lobby-online-hover");
        }
        if (lobbySelection == 5)
            img(onlineHover, 179, 117);
        img(onlineLabel, 204, 201);
        drawLobbyTooltip();
    }

    String lobbyTooltipLabel() {
        return lobbySelection == 0 ? "Túi (X)"
                : lobbySelection == 1 ? "Shop (Z)" : lobbySelection == 3 ? "Thiết lập (B)" : "Thoát (N)";
    }

    void drawLobbyTooltip() {
        if (lobbySelection < 0 || lobbySelection == 2 || lobbySelection == 5)
            return;
        String label = lobbyTooltipLabel();
        Image icon = lobbyMenu[lobbySelection * 2 + 1];
        int width = textWidth(label) + 12, height = 20,
                x = Battle.clamp(LOBBY_X[lobbySelection] - width / 2, 2, 318 - width),
                y = lobbyIconY(lobbySelection, icon.getHeight() / s) - height - 3;
        g.setColor(0x31291d);
        g.fillRoundRect(ox + x * s, oy + y * s, width * s, height * s, 4 * s, 4 * s);
        g.setColor(0xb19a63);
        g.drawRoundRect(ox + x * s, oy + y * s, (width - 1) * s, (height - 1) * s, 4 * s, 4 * s);
        army.draw(label, x + 6, y + 4, ArmyFont.LARGE, army.outlinedWhite(ArmyFont.LARGE));
    }

    String shortcutLabel(String label){
        if(presentation==null||presentation.showKeyHints||label==null)return label;
        int n=label.length();
        if(n>=4&&label.charAt(n-4)==' '&&label.charAt(n-3)=='('&&label.charAt(n-1)==')'&&label.charAt(n-2)>='A'&&label.charAt(n-2)<='Z')return label.substring(0,n-4);
        return label;
    }
    void drawTooltip(String label, int centerX, int y) {
        label=shortcutLabel(label);
        int width = textWidth(label) + 12, height = 20, x = Battle.clamp(centerX - width / 2, 2, 318 - width);
        g.setColor(0x31291d);
        g.fillRoundRect(ox + x * s, oy + y * s, width * s, height * s, 4 * s, 4 * s);
        g.setColor(0xb19a63);
        g.drawRoundRect(ox + x * s, oy + y * s, (width - 1) * s, (height - 1) * s, 4 * s, 4 * s);
        army.draw(label, x + 6, y + 4, ArmyFont.LARGE, army.outlinedWhite(ArmyFont.LARGE));
    }

    int lobbyHit(int x, int y) {
        return home.hit(x, y);
    }

    int legacyLobbyHit(int x, int y) {
        if (x >= 181 && x < 290 && y >= 117 && y < 230)
            return 5;
        if (x >= 119 && x < 208 && y >= 50 && y < 162)
            return 2;
        if (y < 176 || y >= 240)
            return -1;
        int[] order = { 0, 1, 3, 4 };
        for (int n = 0; n < 4; n++) {
            int i = order[n], half = i == 3 ? 25 : 21;
            if (x >= LOBBY_X[i] - half && x < LOBBY_X[i] + half)
                return i;
        }
        return -1;
    }

    void moveLobby(int dir) {
        home.move(dir);
    }

    void moveLegacyLobby(int dir) {
        int[] px = { 64, 22, 163, 108, 300, 237 }, py = { 217, 217, 92, 217, 217, 162 };
        if (lobbySelection < 0) {
            lobbySelection = 2;
            return;
        }
        int best = -1, score = 99999;
        for (int i = 0; i < 6; i++) {
            if (i == lobbySelection)
                continue;
            int dx = px[i] - px[lobbySelection], dy = py[i] - py[lobbySelection],
                    along = dir == 1 ? -dx : dir == 2 ? dx : dir == 4 ? -dy : dy,
                    cross = dir == 1 || dir == 2 ? Math.abs(dy) : Math.abs(dx);
            if (along <= 0)
                continue;
            int cost = along + cross * 2;
            if (cost < score) {
                score = cost;
                best = i;
            }
        }
        if (best >= 0)
            lobbySelection = best;
    }

    void stepLobby(int direction) {
        moveLobby(direction < 0 ? 1 : 2);
    }

    void drawPlayerInfo() {
        loadLegacyLobbyArt();
        all();
        drawMenuBackground();
        panel(25, 25, 270, 186);
        center("THÔNG TIN", 160, 35);
        standingAppearance(43, 76);
        text("Tên: " + playerName, 100, 66);
        text("Giới tính: " + (gender == 0 ? "Nam" : "Nữ"), 100, 88);
        text("Xu: " + coins, 100, 106);
        text("Tiền: " + shoppingMoney, 100, 123);
        text("Trận thắng: " + wins, 100, 140);
        text("Vũ khí: " + WEAPON_NAMES[equipped], 100, 157);
        center("OK / Phím phải: trở về", 160, 187);
    }

    boolean hallRoomHit(int x, int y) {
        return !home.studioArt.active() && x >= 138 && x < 211 && y >= 58 && y < 130;
    }

    void activateLobby() {
        home.activate();
    }

    void activateLegacyLobby() {
        if (lobbySelection == 5) {
            net.open();
            return;
        }
        if (lobbySelection == 0)
            openBag();
        else if (lobbySelection == 1)
            openShop();
        else if (lobbySelection == 3) {
            presentation.settings = true;
        } else if (lobbySelection == 4)
            popup.confirmQuit();
        else {
            if (onlineAccount()) {
                net.open();
                return;
            }
            mode = 10;
            loadout.toolbarTouch = false;
            loadout.toolbarHover = -1;
            menuSelection = 0;
            twoPlayers = false;
            roomSelection = 5;
        }
    }

    String roomShortName(String name) {
        while (name.length() > 1 && textWidth(name) > 53)
            name = name.substring(0, name.length() - 1);
        return name;
    }

    Image roomExitSelected;

    void loadRoomArt() {
        if (roomLayout == null) {
            roomLayout = combatRoomArt("room-layout");
            roomHost = combatRoomArt("room-host");
            roomReady = combatRoomArt("room-ready");
            roomClosed = combatRoomArt("room-closed");
            roomWaiting = combatRoomArt("room-waiting");
            roomRandom = combatRoomArt("room-map-random");
            for (int i = 0; i < 3; i++)
                roomControl[i] = combatRoomArt("room-control-" + (i == 0 ? "closed" : i == 1 ? "bot" : "human"));
        }
    }

    void drawRoomExitSelected() {
        if (roomExitSelected == null)
            roomExitSelected = combatRoomArt("room-exit-selected");
        img(roomExitSelected, 283, 207);
    }

    void drawBattleSetup() {
        all();
        loadRoomArt();
        loadout.load();
        img(loadout.background, 0, 0);
        img(loadout.left, 0, 0);
        try {
            if (roomSelf == null)
                roomSelf = standingPreview(gender, skin, true, 52, 64);
            if (allyMode != 0 && chosenAllyBot >= 0 && roomMate == null)
                roomMate = chosenAllyBot == 21 ? botStandingPreview(21, 52, 64)
                        : standingPreview(botSex(chosenAllyBot), botSkin(chosenAllyBot), false, 52, 64);
        } catch (IOException ignored) {
        }
        wallet(8, 24);
        g.translate(0, -28 * s);
        img(loadout.card, 5, 76);
        pcText(pcShort(playerName, 84), 11, 79);
        img(roomSelf, 29, 97);
        net.chat.roomSpeech.head(0, 55, 83);
        if ((wornMask & 1) != 0)
            img(weapons[equipped], 13, 143);
        img(roomHost, 12, 169);
        drawLevel(experience, 76, 96);
        img(allyMode == 0 ? loadout.closed : chosenAllyBot < 0 ? loadout.waiting : loadout.card, 108, 76);
        if (allyMode != 0 && chosenAllyBot >= 0) {
            pcText(pcShort(allyMode == 1 ? BOT_NAMES[chosenAllyBot] : "Người 2", 84), 114, 79);
            img(roomMate, 132, 97);
            img(weapons[botWeapon(chosenAllyBot)], 115, 143);
            drawLevel(allyMode==1?Progression.matchedBotExperience(chosenAllyBot,experience):Progression.botExperience(chosenAllyBot), 179, 96);
            img(roomReady, 112, 125);
        }
        g.translate(0, 28 * s);
        loadout.draw(false);
        if (roomSelection == 0)
            drawSelectionGlow(4, 47, 102, 107);
        else if (roomSelection == 1)
            drawSelectionGlow(107, 47, 102, 107);
    }

    void drawBotList() {
        if (net.social.offlineInvite) {
            net.social.drawInvitePopup();
            return;
        }
        if (botListFrame == null)
            botListFrame = combatRoomArt("room-bot-list");
        img(botListFrame, 24, 14);
        pcCenter("MỜI BOT VÀO PHÒNG", 160, 24);
        int first = botChoice / 3 * 3;
        for (int row = 0; row < 3 && first + row < BotRoster.COUNT; row++) {
            int id = first + row, y = 47 + row * 51;
            try {
                if (botPortrait[id] == null)
                    botPortrait[id] = id == 21 ? botStandingPreview(id, 32, 40)
                            : standingPreview(botSex(id), botSkin(id), false, 32, 40);
            } catch (IOException ignored) {
            }
            img(botPortrait[id], 44, y + 2);
            pcText(BOT_NAMES[id], 88, y + 5);
            pcText(pcShort(WEAPON_NAMES[botWeapon(id)], 132), 88, y + 20);
            img(weapons[botWeapon(id)], 243, y + 10);
            if (id == botChoice)
                drawSelectionGlow(37, y - 1, 246, 48);
        }
        pcCenter("Phím hướng: chọn • OK: mời", 160, 204);
        pcCenter("Phím phải: trở về", 160, 217);
    }

    Image combatRoomArt(String name) {
        try {
            return load(name);
        } catch (IOException e) {
            return null;
        }
    }

    void drawRoomMapPicker() {
        panel(22, 43, 276, 158);
        pcCenter("CHỌN BẢN ĐỒ", 160, 49);
        for (int i = 0; i < 4; i++) {
            int x = 34 + i % 2 * 140, y = 64 + i / 2 * 59;
            if (i == 0)
                img(roomRandom, x, y);
            else {
                if(thumbs[i-1]==null) thumbs[i-1]=combatRoomArt("thumb"+(i-1));
                img(thumbs[i - 1], x + 7, y);
                pcCenter(MAPS[i - 1], x + 47, y + 42);
            }
            if (i == mapCursor)
                drawSelectionGlow(x - 3, y - 2, i == 0 ? 123 : 101, 60);
        }
        pcCenter("Chọn Ngẫu nhiên hoặc map • OK: xác nhận", 160, 187);
    }

    void drawRoomHelp() {
        panel(30, 55, 260, 132);
        center("PHÒNG THI ĐẤU", 160, 65);
        center("4 phím hướng: chuyển ô chọn", 160, 88);
        center("OK: mở mục đang chọn", 160, 109);
        center("Ô 2: Đóng / Máy / Người", 160, 130);
        center("Bắt đầu: vào trận • OK: đóng", 160, 155);
    }

    void openShop() {
        shopReturnMode = mode == 16 || mode == 10 || mode == 19 ? mode : 0;
        mode = 6;
        held = 0;
        fireKey = 0;
        game.charging = false;
        shopSelection = equipped;
        shop.open();
    }

    void buyEquip() {
        if (onlineAccount()) {
            net.buyId = shopSelection;
            net.request("buy");
            return;
        }
        int id = shopSelection;
        if (!WeaponCatalog.sold(id)) {
            message("Vũ khí chỉ nhận qua thành tựu");
            return;
        }
        if ((owned & (1 << id)) == 0) {
            if (coins < PRICES[id]) {
                message("Chưa đủ vàng • thắng trận +300");
                return;
            }
            coins -= PRICES[id];
            owned |= 1 << id;
        }
        equipped = id;
        saveSettings();
        message("Đã trang bị " + WEAPON_NAMES[id]);
    }

    void drawShop() {
        shop.draw();
    }

    final DungeonConditions conditions = new DungeonConditions(this);

    // Exact logical screen bounds; keep all visible effects and animation frames.
    static boolean worldVisible(int x, int y, int w, int h) {
        return x < 320 && y < 240 && x + w > 0 && y + h > 0;
    }

    int viewHeight() { return wideLayout != null ? 180 : 240; }

    void drawBattle() {
        if (wideLayout != null) wideLayout.world = true;
        if (onlineBattle())
            net.visuals.age(game, System.currentTimeMillis());
        Graphics screen = g;
        int oldX = ox, oldY = oy;
        boolean zoom = !lite && showingPowCutin() && presentation.effectsLevel >= 25;
        int tribalShake = (SulanRules
                .active(game)
                        ? SulanRules.shake(game)
                        : TribalRules.swordShaking(game) || TribalRules.active(game) && game.tribalPhase == 2
                                && game.tribalFx > 0 && game.tribalState != TribalRules.DEAD)
                                        ? (frame % 2 == 0 ? 1 : -1)
                                        : 0;
        cameraX += tribalShake;
        int liveCameraX = cameraX, liveCameraY = cameraY;
        if (!zoom && (powWorld != null || powWorldPixels != null))
            resetPowWorld();
        if (!zoom && powCutinTicks <= 0)
            powCutin = null;
        if (!zoom || powWorldPixels == null) {
            if (zoom) {
                if (powWorld == null)
                    powWorld = Image.createImage(320 * s, viewHeight() * s);
                g = powWorld.getGraphics();
                ox = oy = 0;
                if (wideLayout != null) {
                    // Reframe only the frozen POW snapshot, never the live camera.
                    // The 144px VIP circle must fit even at the last animation frame.
                    Battle.Unit actor = game.units[powCutinActor];
                    int focusX = actor.x - cameraX, focusY = actor.y - cameraY - 18;
                    cameraX += focusX - Battle.clamp(focusX, 74, 246);
                    cameraY += focusY - Battle.clamp(focusY, 74, viewHeight() - 74);
                }
            }

            rebuildTiles();
            clip(0, 0, 320, 240);
            img(background, 0, 0);
            for (int i = 0; i < tiles.length; i++) {
                int x = i * 60 - cameraX;
                if (x > -61 && x < 320)
                    img(tiles[i], x, -cameraY);
            }
            drawAimFan();
            for (int i = 0; i < game.unitCount; i++)
                drawUnit(i);
            petBattle.draw();
            if (TribalRules.active(game))
                tribalArt.worldEffects();
            drawAimRay();
            loadout.preview();
            for (int i = 0; presentation.effects && i < game.trailCount; i++) {
                if (!presentation.trailVisible(i)) continue;
                if (game.trailWeapon[i] == 8 && !game.trailPowered[i]) {
                    int x = game.trailX[i] / 256 - cameraX, y = game.trailY[i] / 256 - cameraY;
                    int radius = Math.max(1, 3 - game.trailAge[i] / 5);
                    if (worldVisible(x - radius, y - radius, radius * 2, radius * 2))
                        oval(x - radius, y - radius, radius * 2, radius * 2,
                                game.trailAge[i] < 5 ? 0xb8e778 : 0x688449);
                    continue;
                }
                if (TribalRules.payload(game.trailWeapon[i])) {
                    tribalArt.trail(game.trailX[i] / 256 - cameraX, game.trailY[i] / 256 - cameraY, game.trailWeapon[i],
                            game.trailAge[i], game.trailFrame[i]);
                    continue;
                }
                if (game.trailWeapon[i] == AntCaveRules.QUEEN_ARROW) {
                    int x = game.trailX[i] / 256 - cameraX, y = game.trailY[i] / 256 - cameraY;
                    int radius = Math.max(1, 3 - game.trailAge[i] / 5);
                    oval(x - radius, y - radius, radius * 2, radius * 2, game.trailAge[i] < 5 ? 0xffbe56 : 0x9b622d);
                    continue;
                }
                if (combatWeapons.trail(game.trailWeapon[i], game.trailPowered[i], game.trailFrame[i], game.trailAge[i],
                        game.trailLife[i], game.trailX[i] / 256 - cameraX, game.trailY[i] / 256 - cameraY))
                    continue;
                if (!WeaponCatalog.valid(game.trailWeapon[i]) || game.trailPowered[i])
                    continue;
                int fade = game.trailAge[i] * 6 / game.trailLife[i];
                int size = projectileArtSize(game.trailWeapon[i]);
                if (!worldVisible(game.trailX[i] / 256 - cameraX - size / 2, game.trailY[i] / 256 - cameraY - size / 2,
                        size, size))
                    continue;
                part(trailArt[game.trailWeapon[i]], lite ? 0
                        : (Battle.nativeWeapon(game.trailWeapon[i]) ? game.trailFrame[i] / 2 : game.trailFrame[i])
                                * size,
                        lite ? 0 : fade * size, size, size,
                        game.trailX[i] / 256 - cameraX - size / 2, game.trailY[i] / 256 - cameraY - size / 2, false);
            }
            for (int i = 0; i < game.ballCount; i++) {
                Battle.Ball b = game.balls[i];
                int x = b.x / 256 - cameraX, y = b.y / 256 - cameraY;
                int size = projectileArtSize(b.weapon);
                if(petBattle.projectiles.projectile(this,b,x,y))continue;
                if (propEffects.projectile(b, x, y))
                    continue;
                if (TribalRules.payload(b.weapon)) {
                    tribalArt.projectile(b);
                    continue;
                }
                if (b.freeze) {
                    if (iceDirections == null)
                        iceDirections = combatRoomArt("ice762-directions");
                    part(iceDirections, flightDirection(b.vx, b.vy) * 32, 0, 32, 32, x - 16, y - 16, false);
                } else if (b.weapon == AntCaveRules.QUEEN_ARROW) {
                    if (queenArrow == null)
                        queenArrow = combatRoomArt("npc780-queen-arrow");
                    img(queenArrowImage(b.vx, b.vy), x - 16, y - 16);
                } else if (b.fly) {
                    drawFlight(b.vx, b.vy, b.age / 8 % 2, x, y);
                } else if (b.weapon == 8 && tribalArt.playerSpear(b)) {
                    // Preserve the normal 32-direction spear; powered shots use the cached pike2
                    // totem.
                } else if (combatWeapons.ready(b.weapon)) {
                    if (worldVisible(x - 24, y - 24, 48, 48))
                        combatWeapons.projectile(b, x, y);
                } else if (WeaponCatalog.valid(b.weapon) && !b.powered
                        && worldVisible(x - size / 2, y - size / 2, size, size))
                    part(bullets[b.weapon], lite ? 0 : projectileFrame(b) * size,
                            !lite && b.weapon == 9 ? (b.age / 4 % 5) * size : 0, size,
                            size, x - size / 2, y - size / 2, false);
            }
            for (int i = 0; i < game.blastCount; i++) {
                Battle.Blast b = game.blasts[i];
                if(PetCombat.beatMarker(b))continue;
                // Explosion visuals are independent; healing and freeze retain weapon FX settings.
                if (b.angel > 0 || b.freeze) {
                    if (!presentation.effects) continue;
                } else if (!presentation.explosionVisible()) continue;
                int x = b.x - cameraX, y = b.y - cameraY;
                if(petBattle.projectiles.impact(this,b,x,y))continue;
                if (propEffects.impact(b, x, y))
                    continue;
                if (TribalRules.payload(b.weapon)) {
                    tribalArt.impact(b);
                    continue;
                }
                if (b.freeze) {
                    loadout.impact(b.time, x, y);
                    continue;
                }
                int impactHalf = b.weapon == 19 && b.powered ? 64 : 48;
                if (!worldVisible(x - impactHalf, y - impactHalf, impactHalf * 2, impactHalf * 2))
                    continue;
                if (combatWeapons.impact(b, x, y))
                    continue;
                if (!WeaponCatalog.valid(b.weapon) || b.powered)
                    continue;
                int ef = Math.min(11, b.time * 12 / 25);
                part(impactArt(b.weapon), lite ? 0 : ef % 4 * 96, lite ? 0 : ef / 4 * 96, 96, 96, x - 48, y - 48,
                        false);
            }
            drawDamagePopups();
        }
        if (zoom)
            drawPowWorldZoom(screen, oldX, oldY);
        all();
        if (wideLayout != null && zoom) {
            cameraX = liveCameraX - tribalShake;
            cameraY = liveCameraY;
        } else cameraX -= tribalShake;
        if (wideLayout != null) drawPowCutin();
        if (AntCaveRules.titleVisible(game))
            drawQueenTitle();
        drawTop();
        drawHud();
        if (!TribalRules.active(game))
            drawDungeonSpeech();
        else
            tribalArt.overlay();
        offlineLobby.drawSpeech();
        if (wideLayout == null) drawPowCutin();
        conditions.draw();
        if (training && battleControlsVisible()) {
            panel(52, 149, 208, 42);
            center(game.turn <= 1 ? "Giữ " + keyBindings.name(32) + " để lấy lực" : "Chỉnh góc để bắn trúng bia", 156,
                    152);
            center("Thả phím khi lực đạt 50-60", 156, 169);
        }
        emotions.draw();
        if (wideLayout != null) wideLayout.world = false;
    }

    void drawAimFan() {
        if (!battleControlsVisible())
            return;
        Battle.Unit u = game.units[game.active];
        game.refreshAim(u);
        int low = Battle.minAimAngle(u), high = Battle.maxAimAngle(u), radius = Battle.AIM_RADIUS * s,
                side = radius * 2 + 1;
        if (aimSector == null || aimSectorMin != low || aimSectorMax != high) {
            int[] data = new int[side * side];
            int rr = radius * radius, inner = (radius - s) * (radius - s);
            int lowCos = Battle.cos(low), lowSin = Battle.sin(low), highCos = Battle.cos(high),
                    highSin = Battle.sin(high);
            for (int py = 0; py < side; py++)
                for (int px = 0; px < side; px++) {
                    int dx = px - radius, dy = radius - py, d = dx * dx + dy * dy;
                    if (d <= rr && dy * lowCos - dx * lowSin >= 0 && dy * highCos - dx * highSin <= 0) {
                        int alpha = d >= inner ? 190 : 12 + d * 70 / rr;
                        data[py * side + px] = (alpha << 24) | 0xff743a;
                    }
                }
            aimSector = Image.createRGBImage(data, side, side, true);
            aimSectorMin = low;
            aimSectorMax = high;
        }
        int x = Battle.guideOriginX(u) - cameraX, y = Battle.guideOriginY(u) - cameraY;
        g.drawRegion(aimSector, 0, 0, side, side, u.face < 0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE,
                ox + (x - Battle.AIM_RADIUS) * s, oy + (y - Battle.AIM_RADIUS) * s, Graphics.TOP | Graphics.LEFT);
    }

    void drawAimRay() {
        if (!battleControlsVisible())
            return;
        Battle.Unit u = game.units[game.active];
        int distance = game.guideDistance(u);
        for (int d = 4; d < distance; d += 5) {
            int x = Battle.aimPointX(u, d) - cameraX, y = Battle.aimPointY(u, d) - cameraY;
            oval(x - 1, y - 1, 3, 3, 0xb58412);
            oval(x, y - 1, 2, 2, 0xffe74d);
        }
        int x = Battle.aimPointX(u, distance) - cameraX, y = Battle.aimPointY(u, distance) - cameraY;
        oval(x - 1, y - 1, 3, 3, 0xffe74d);
        int labelX = Battle.guideOriginX(u) - cameraX + (u.face > 0 ? -65 : 12),
                labelY = Battle.guideOriginY(u) - cameraY - 15;
        text("Góc " + Battle.aimAngle(u) + "°", Math.max(0, Math.min(265, labelX)),
                Math.max(54, Math.min(193, labelY)));
    }

    int projectileArtSize(int weapon) {
        return weapon == 9 ? 32 : Battle.projectileSize(weapon);
    }

    int projectileFrame(Battle.Ball b) {
        return Battle.ballFrame(b);
    }

    void drawFlight(int vx, int vy, int pose, int x, int y) {
        int direction = flightDirection(Math.abs(vx), vy);
        part(flightProjectile, direction * 32, lite ? 0 : pose * 32, 32, 32, x - 16, y - 16, vx < 0);
    }

    final Image[] queenArrowRotations = new Image[8];
    final int[] queenArrowAngles = new int[8];
    int queenArrowSlot;

    int queenArrowDirection(int vx, int vy) {
        int best = 0;
        long score = Long.MIN_VALUE;
        for (int i = 0; i < 72; i++) {
            long dot = (long) vx * Battle.cos(i * 5) + (long) vy * Battle.sin(i * 5);
            if (dot > score) {
                score = dot;
                best = i;
            }
        }
        return best;
    }

    Image queenArrowImage(int vx, int vy) {
        int direction = queenArrowDirection(vx, vy);
        for (int i = 0; i < queenArrowRotations.length; i++)
            if (queenArrowRotations[i] != null && queenArrowAngles[i] == direction)
                return queenArrowRotations[i];
        if (queenArrow == null)
            queenArrow = combatRoomArt("npc780-queen-arrow");
        int size = 32 * s, cos = Battle.cos(direction * 5), sin = Battle.sin(direction * 5);
        int[] source = new int[size * size], pixels = new int[size * size];
        queenArrow.getRGB(source, 0, size, 0, 0, size, size);
        for (int y = 0; y < size; y++)
            for (int x = 0; x < size; x++) {
                int dx = x * 2 - size + 1, dy = y * 2 - size + 1;
                int sx = ((dx * cos + dy * sin) / 1024 + size - 1) / 2;
                int sy = ((-dx * sin + dy * cos) / 1024 + size - 1) / 2;
                if (sx >= 0 && sx < size && sy >= 0 && sy < size)
                    pixels[y * size + x] = source[sy * size + sx];
            }
        int slot = queenArrowSlot;
        queenArrowSlot = (queenArrowSlot + 1) % queenArrowRotations.length;
        queenArrowAngles[slot] = direction;
        return queenArrowRotations[slot] = Image.createRGBImage(pixels, size, size, true);
    }

    int flightDirection(int vx, int vy) {
        int best = 0;
        long score = Long.MIN_VALUE;
        for (int i = 0; i < 16; i++) {
            int degrees = i * 360 / 16;
            long dot = (long) vx * Battle.cos(degrees) + (long) vy * Battle.sin(degrees);
            if (dot > score) {
                score = dot;
                best = i;
            }
        }
        return best;
    }

    static boolean throwingWeapon(int id) {
        return Battle.isThrown(id);
    }

    boolean flightActor(int index) {
        return index == game.active && game.fly;
    }

    boolean throwingActor(int index) {
        return game.units[index].angelHolding > 0 || throwingWeapon(game.units[index].weapon) || flightActor(index)
                || index == game.active && game.freezeShot;
    }

    boolean readyToAttack(int index) {
        return index == game.active && !game.charging && game.bursts > 0
                && game.burstDelay <= (throwingActor(index) ? Battle.THROW_WINDUP : 2);
    }

    boolean attackPose(int index) {
        return readyToAttack(index) || game.units[index].attackTicks > 0;
    }

    boolean freezeHolding(int index) {
        Battle.Unit u = game.units[index];
        return game.freezeShot && readyToAttack(index) && !game.pendingNext && !game.over && u.attackTicks == 0;
    }

    Image buffArt(int id) {
        // Activation-only icon; do not trigger native impact animations.
        if (id >= 50 && id <= 55)
            id = id - 40 + 11;
        return id >= 11 && id < 11 + Battle.ITEM_COST.length && BattleProps.valid(id - 11) ? loadout.icon(id - 11)
                : id >= 0 && id < propArt.length ? propArt[id] : null;
    }

    boolean handVisible(int index) {
        if (game.units[index].angelHolding > 0)
            return readyToAttack(index);

        return freezeHolding(index)
            || attackPose(index)
            && (!throwingActor(index) || readyToAttack(index));
    }

    int unitAnimation(int index) {
        Battle.Unit u = game.units[index];
        if (throwingActor(index)) {
            // User-selected source sequence: 32 -> 33 -> 34 -> 35.
            if (readyToAttack(index))
                return 18 + Battle.clamp((Battle.THROW_WINDUP - game.burstDelay) / 2, 0, 2);
            if (u.attackTicks > 0)
                return 21;
            if (freezeHolding(index))
                return 18;
        } else if (attackPose(index))
            return readyToAttack(index) ? 10 : 10 + Math.min(5, (8 - u.attackTicks) * 6 / 8);
        return !lite && (held & 3) != 0 && index == game.active ? 1 + frame / 2 % 9 : 1;
    }

    // Native glove joints from source cloth cells 30..35,26,27,29,28.
    static final int[] THROW_HAND_X = { -10, -11, -10, -5, -1, 0, 3, 3, 3, 1 };
    static final int[] THROW_HAND_Y = { -9, -8, -7, -9, -8, -6, -8, -7, -7, -5 };
    static final int[] THROW_HELD_FRAMES = { 7, 5, 2, 0 };

    int handOffsetX(int index) {
        int anim = unitAnimation(index);
        return throwingActor(index) ? THROW_HAND_X[Battle.clamp(anim - 16, 0, THROW_HAND_X.length - 1)]
                : StudioWeaponPose.gun(game.units[index].weapon) ? StudioWeaponPose.handX(game.units[index].weapon)
                        : twoHandAim(game.units[index].weapon) ? -2 : 7;
    }

    int handOffsetY(int index) {
        int anim = unitAnimation(index);
        return throwingActor(index) ? THROW_HAND_Y[Battle.clamp(anim - 16, 0, THROW_HAND_Y.length - 1)]
                : StudioWeaponPose.gun(game.units[index].weapon) ? StudioWeaponPose.handY(game.units[index].weapon)
                        : twoHandAim(game.units[index].weapon) ? -9 : -12;
    }

    static int handSize(int weapon) {
        return throwingWeapon(weapon) ? 32 : 24;
    }

    // HF70: only actual non-throwing two-handed weapons use the calibrated grip
    // atlas.
    static boolean twoHandAim(int weapon) {
        return false; // HF78: original standing / attack poses, no rotated body
    }

    int heldFrame(int index) {
        Battle.Unit u = game.units[index];
        if (throwingActor(index))
            return THROW_HELD_FRAMES[Math.min(3, Math.max(0, unitAnimation(index) - 18))];
        int angle = StudioWeaponPose.FIXED_HELD_ANGLE;
        int acute = angle > 90 ? 180 - angle : angle;
        // 13 pre-rotated frames, in ascending 7.5-degree order around the actual grip.
        return twoHandAim(u.weapon) ? (acute * 12 + 45) / 90 : acute * 7 / 90;
    }

    void restoreHandClip(int index, int anim, int x, int y, int hx, int hy, int w, int h) {
        Battle.Unit u = game.units[index];
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(ox + (x + u.face * hx - w / 2) * s, oy + (y + hy - h / 2) * s, w * s, h * s);
        actorAppearance(index, anim, x - 16, y - 38, u.face < 0);
        g.setClip(cx, cy, cw, ch);
    }

    int heldTransform(int index) {
        Battle.Unit u = game.units[index];
        return u.face < 0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE;
    }

    Image fadeBuffer;
    int[] fadePixels;
    final Image[] fadedUnits = new Image[Battle.MAX_UNITS];
    final int[] fadedKeys = new int[Battle.MAX_UNITS];

    void drawUnit(int index) {
        if (index >= 6 && game.units[index].npc == 0)
            return;
        int dx = 0, dy = 0;
        if (onlineBattle() && net.liveCap && !(wideLayout != null && powWorld != null
                && showingPowCutin() && powCutinActor == index)) {
            long now = System.currentTimeMillis();
            dx = net.motion.offset(index, false, s, now);
            dy = net.motion.offset(index, true, s, now);
        }
        g.translate(dx, dy);
        Battle.Unit preview=game.units[index];
        int originalFace=preview.face,originalAngle=preview.angle;
        if(onlineBattle() && index==preparedActor && !isLocalTurn()){preview.face=preparedFace;preview.angle=preparedAngle;}
        try {
            drawUnitAuthoritative(index);
            if (!loadout.hidden(index))
                propEffects.actor(game.units[index], game.units[index].x - cameraX, game.units[index].y - cameraY);
        } finally {
            preview.face=originalFace;preview.angle=originalAngle;
            g.translate(-dx, -dy);
        }
    }

    void drawUnitAuthoritative(int index) {
        Battle.Unit u = game.units[index];
        if (loadout.hidden(index))
            return;
        if (u.invisible <= 0 || u.hp <= 0) {
            drawUnitRaw(index);
            return;
        }
        int fadeKey = unitAnimation(index) + u.weapon * 31 + u.hp * 101 + u.face * 137 + u.slope * 173
                + frame / 3 % 8 * 251 + u.freezeTurns * 300001 + u.rage * 503 + u.flashTicks * 601
                + u.angelShield * 17311 + u.angelHolding * 7919 + u.angelHoly * 19001 + (u.angelSlayActive ? 23003 : 0)
                + u.armorBuff * 3301 + u.armorTurns * 4301 + u.aegisHits * 5301 + u.aegisTicks * 6301
                + u.guardTicks * 8301 + (u.aegisGuard ? 7301 : 0) + u.attackBuff * 3701 + u.landingTicks * 701
                + u.lastBuff * 1901 + (index == game.active && game.freezeShot ? 1234567 : 0)
                + (index == game.active && game.fly ? 234567 : 0);
        if (handVisible(index))
            fadeKey = fadeKey * 181 + (index == game.active && game.pow ? 10007 : 0);
        if(hitReactions.active(index))fadeKey=fadeKey*31+1;
        if (fadedUnits[index] != null && fadedKeys[index] == fadeKey) {
            img(fadedUnits[index], u.x - cameraX - 40, u.y - cameraY - 70);
            return;
        }
        int width = 80 * s, height = 100 * s;
        if (fadePixels == null || fadePixels.length != width * height) {
            fadePixels = new int[width * height];
            fadeBuffer = Image.createImage(width, height);
        }
        Graphics old = g;
        int oldOx = ox, oldOy = oy, oldX = cameraX, oldY = cameraY;
        g = fadeBuffer.getGraphics();
        g.setColor(0xff00ff);
        g.fillRect(0, 0, width, height);
        ox = oy = 0;
        cameraX = u.x - 40;
        cameraY = u.y - 70;
        drawUnitRaw(index);
        fadeBuffer.getRGB(fadePixels, 0, width, 0, 0, width, height);
        g = old;
        ox = oldOx;
        oy = oldOy;
        cameraX = oldX;
        cameraY = oldY;
        for (int i = 0; i < fadePixels.length; i++) {
            int color = fadePixels[i] & 0xffffff;
            fadePixels[i] = color == 0xff00ff ? 0 : 0x58000000 | color;
        }
        fadedUnits[index] = Image.createRGBImage(fadePixels, width, height, true);
        fadedKeys[index] = fadeKey;
        img(fadedUnits[index], u.x - cameraX - 40, u.y - cameraY - 70);
    }

    final StudioArmOverlay studioArm = new StudioArmOverlay(this);
    final TribalArt tribalArt = new TribalArt(this);
    final Image[] npc780 = new Image[4];
    final Image[][] antPoses = new Image[2][5];
    final Image[] antIdle = new Image[2];
    final Image[] antWalk = new Image[2];
    final Image[] antBeat = new Image[2];
    Image queenCall, queenBow, queenDeath, queenArrow, queenIdle, queenTitle, speechFont;
    Image bossFrame, bossHp, bossPortrait;
    Image queenShade, queenHit;
    int queenShadeAlpha;
    final int[] antLastWalk = new int[Battle.MAX_UNITS], antLastMoveFrame = new int[Battle.MAX_UNITS];
    final int[] antDeathFrame = new int[Battle.MAX_UNITS];
    final boolean[] antWasDead = new boolean[Battle.MAX_UNITS];
    private static final String[] ANT_RELUCTANT = { "Đừng trách, cuộc", "đời mà... bị ép!" };
    private static final String[] ANT_ATTACK = { "Đánh... đánh... đánh!" };
    private static final String[] QUEEN_INTRO = {
            "Rương là của ta,", "bảo bối là của ta,", "chỉ cần ta nhìn thấy", "đều là của ta!"
    };
    private static final String[] QUEEN_CALL = { "Hộ giá! Hộ giá!!" };
    private static final String[] GUARD_ORDER = {
            "Tiêu diệt kẻ xâm nhập,", "Nữ Vương sẽ thưởng cho!"
    };
    private static final String[] QUEEN_THREAT = { "Cho nếm mùi lợi hại!" };
    private static final String[] ANT_HALT = { "Không được nhúc nhích!", "Tiền thưởng hội, mạng của mình." };
    private static final String[] GUARD_LOOT = { "Giao hết của cải đây!" };
    private static final String[] GUARD_HAIR = { "Dũng sĩ mạnh nhất", "được ban sợi tóc Nữ Vương." };
    private static final String[] QUEEN_HIT = { "Ặc, giáp trụ xinh", "của mình bị trầy rồi..." };
    private static final String[] QUEEN_SUCCESS = { "Trúng phóc!" };
    private static final String[] QUEEN_SUMMON = { "Cộc, cộc! Vệ sĩ đâu?", "Mau tới hộ giá!" };
    private static final String[] QUEEN_FALL = { "Ôi, vương miện của ta!" };
    private static final String[] QUEEN_LAST = { "Các ngươi hãy đợi đó!" };
    private static final String[] QUEEN_WARNING = { "Nữ Vương Kiến", "Vệ sĩ, bảo vệ Huyệt Ma Kiến!" };

    int queenActionFrame(Battle.Unit unit) {
        int phase = game.botPhase;
        if (phase >= AntCaveRules.QUEEN_CALL && phase < AntCaveRules.GUARD_ENTRY)
            return (phase - AntCaveRules.QUEEN_CALL) / 4;
        if (AntCaveRules.summoning(game))
            return Math.min(9, (phase - AntCaveRules.REINFORCEMENTS) / 4);
        if (phase == AntCaveRules.QUEEN_THREAT)
            return game.charging ? 15 : 10 + (frame / 5) % 3;
        if (unit.attackTicks > 0)
            return Math.min(19, 16 + (8 - unit.attackTicks) / 2);
        return -1;
    }

    void drawDungeonSpeech() {
        if (game.over || !(offlineDungeon.active || onlineBattle() && net.roomKind == 3))
            return;
        int phase = game.botPhase, speaker = game.active;
        String[] lines;
        if (AntCaveRules.introducing(game)) {
            if (phase < AntCaveRules.QUEEN_SPEECH)
                return;
            if (phase < AntCaveRules.QUEEN_TITLE)
                lines = QUEEN_INTRO;
            else if (phase < AntCaveRules.QUEEN_CALL)
                return;
            else if (phase < AntCaveRules.GUARD_ENTRY)
                lines = QUEEN_CALL;
            else if (phase >= AntCaveRules.GUARD_ORDER_START) {
                speaker = 3;
                lines = GUARD_ORDER;
            } else
                return;
        } else if (phase == AntCaveRules.ANT_RELUCTANT)
            lines = ANT_RELUCTANT;
        else if (phase == AntCaveRules.ANT_ATTACK)
            lines = ANT_ATTACK;
        else if (phase == AntCaveRules.ANT_HALT)
            lines = ANT_HALT;
        else if (phase == AntCaveRules.GUARD_ORDER)
            lines = GUARD_ORDER;
        else if (phase == AntCaveRules.GUARD_LOOT)
            lines = GUARD_LOOT;
        else if (phase == AntCaveRules.GUARD_HAIR)
            lines = GUARD_HAIR;
        else if (phase == AntCaveRules.QUEEN_THREAT)
            lines = QUEEN_THREAT;
        else if (phase == AntCaveRules.QUEEN_SUCCESS) {
            speaker = 1;
            lines = QUEEN_SUCCESS;
        } else if (phase == AntCaveRules.QUEEN_HIT) {
            speaker = 1;
            lines = QUEEN_HIT;
        } else if (phase == AntCaveRules.QUEEN_WARNING) {
            drawDungeonSpeech(game.units[1], QUEEN_WARNING);
            return;
        } else if (AntCaveRules.summoning(game)) {
            speaker = 1;
            lines = QUEEN_SUMMON;
        } else if (AntCaveRules.dying(game)) {
            speaker = 1;
            lines = phase < AntCaveRules.QUEEN_DEATH + 40 ? QUEEN_FALL : QUEEN_LAST;
        } else
            return;
        Battle.Unit unit = game.units[speaker];
        int x = unit.x - cameraX, y = unit.y - cameraY;
        if (unit.hp <= 0 && !AntCaveRules.dying(game) || unit.npc == 0 || x < -12 || x > 332)
            return;
        drawDungeonSpeech(unit, lines);
    }

    // NPC dialogue uses world/screen coordinates, not the legacy 240px HUD clamp.
    // Prefer clear space around the entire group, never push a bubble down over a sprite.
    private String[] npcSpeechSource, npcSpeechLines;
    private String[] compactNpcSpeech(String[] lines) {
        if (npcSpeechSource == lines && npcSpeechLines != null) return npcSpeechLines;
        java.util.Vector wrapped = new java.util.Vector();
        for (int row = 0; row < lines.length; row++) {
            String text = lines[row];
            int start = 0;
            while (start < text.length()) {
                int end = start + 1, lastSpace = -1;
                while (end <= text.length() && pcWidth(text.substring(start, end)) <= 142) {
                    if (end < text.length() && text.charAt(end) == ' ') lastSpace = end;
                    end++;
                }
                int next = end > text.length() ? text.length() : lastSpace > start ? lastSpace : Math.max(start + 1, end - 1);
                wrapped.addElement(text.substring(start, next));
                start = next;
                while (start < text.length() && text.charAt(start) == ' ') start++;
            }
        }
        npcSpeechSource = lines;
        npcSpeechLines = new String[wrapped.size()];
        wrapped.copyInto(npcSpeechLines);
        return npcSpeechLines;
    }

    private int dungeonSpeechHeight(Battle.Unit u) {
        return u.npc >= 4 ? tribalArt.size(u.npc) : u.npc == 3 ? 100 : u.npc > 0 ? 42 : 48;
    }

    private int dungeonSpeechOverlap(int left, int top, int w, int h, Battle.Unit speaker) {
        int overlap = 0;
        for (int i = 0; i < game.unitCount; i++) {
            Battle.Unit u = game.units[i];
            if (u != speaker && u.hp <= 0) continue;
            int x = u.x - cameraX, feet = u.y - cameraY;
            int tall = dungeonSpeechHeight(u), half = u.npc >= 14 || u.npc == 3 ? 38 : u.npc >= 4 ? 25 : 23;
            int dx = Math.min(left + w, x + half + 3) - Math.max(left, x - half - 3);
            int dy = Math.min(top + h, feet + 9) - Math.max(top, feet - tall - 3);
            if (dx > 0 && dy > 0) overlap += dx * dy;
        }
        return overlap;
    }

    void drawDungeonSpeech(Battle.Unit speaker, String[] text) {
        if (speaker == null || text == null || text.length == 0) return;
        int x = speaker.x - cameraX, feet = speaker.y - cameraY;
        if (x < -12 || x > 332 || feet < 0 || feet - dungeonSpeechHeight(speaker) >= viewHeight()) return;
        String[] lines = compactNpcSpeech(text);
        if (lines.length == 0) return;
        int w = 0;
        for (int i = 0; i < lines.length; i++) w = Math.max(w, pcWidth(lines[i]));
        w = Math.max(32, w + 20);
        int h = lines.length * 11 + 10, head = feet - dungeonSpeechHeight(speaker) - 4;
        int bottom = viewHeight() - 5;
        if (h + 8 > bottom) return;
        int best = Integer.MAX_VALUE, bestLeft = 0, bestY = 0;
        // The first positions follow the speaker. Edge lanes are fallbacks for crowded waves.
        for (int pass = 0; pass < 2 && best == Integer.MAX_VALUE; pass++) {
            int top = pass == 0 ? 29 : 4;
            if (top + h > bottom) continue;
            for (int j = 0; j < 5; j++) {
                int left = Battle.clamp(j == 0 ? x - w / 2 : j == 1 ? x - w - 12 : j == 2 ? x + 12 : j == 3 ? 4 : 316 - w, 4, 316 - w);
                for (int k = 0; k < 4; k++) {
                    int yy = Battle.clamp(k == 0 ? head - h - 9 : k == 1 ? feet + 18 : k == 2 ? top : bottom - h, top, bottom - h);
                    if (dungeonSpeechOverlap(left, yy, w, h, speaker) != 0) continue;
                    int cost = Math.abs(left + w / 2 - x) + Math.abs(yy + h / 2 - head) + (k == 1 ? 12 : 0);
                    if (cost < best) { best = cost; bestLeft = left; bestY = yy; }
                }
            }
        }
        if (best == Integer.MAX_VALUE) return; // No safe space in this frame; do not obscure the mob.
        boolean tailUp = bestY >= head;
        int tip = tailUp ? bestY - 9 : bestY + h + 9;
        int tailX = Battle.clamp(x, bestLeft + 6, bestLeft + w - 6);
        drawSpeechBubbleBox(tailX, tip, lines, bestLeft, bestY, w, h, tailUp);
    }

    void drawSpeechBubble(int x, int tip, String[] lines) {
        drawSpeechBubble(x, tip, lines, 31);
    }

    void drawSpeechBubble(int x, int tip, String[] lines, int top) {
        drawSpeechBubble(x, tip, lines, top, false);
    }

    int speechBubbleLeft(int x, int width, boolean tailUp) {
        int left = tailUp ? (x < 160 ? x - width + 14 : x - 14) : x - width / 2;
        return Battle.clamp(left, 4, 316 - width);
    }

    Image speechOverride;

    void drawSpeechBubble(int x, int tip, String[] lines, int top, boolean tailUp) {
        int w = 0;
        for (int i = 0; i < lines.length; i++)
            w = Math.max(w, pcWidth(lines[i]));
        w += 20;
        int h = lines.length * 11 + 10;
        if(wideLayout!=null){w=Math.min(w,308);int bottom=176;top=Math.min(top,Math.max(4,bottom-h-9));tip=tailUp?Battle.clamp(tip,0,Math.max(0,bottom-h-9)):Battle.clamp(tip,top+h+9,bottom);}
        if (!tailUp)
            tip = Math.max(top + h + 9, tip);
        int left = speechBubbleLeft(x, w, tailUp);
        int y = tailUp ? Math.max(top, tip + 9) : tip - h - 9;
        drawSpeechBubbleBox(x, tip, lines, left, y, w, h, tailUp);
    }

    private void drawSpeechBubbleBox(int x, int tip, String[] lines, int left, int y, int w, int h, boolean tailUp) {
        int tail = Battle.clamp(x, left + 14, left + w - 14);
        int px = ox + left * s, py = oy + y * s;
        g.setColor(0x302d2e);
        g.fillRoundRect(px, py, w * s, h * s, 12 * s, 12 * s);
        g.fillTriangle(ox + (tail - 9) * s, py + (tailUp ? 4 : h - 4) * s, ox + (tail + 10) * s,
                py + (tailUp ? 4 : h - 4) * s, ox + x * s, oy + tip * s);
        g.setColor(0xc6cfee);
        g.fillRoundRect(px + s, py + s, (w - 2) * s, (h - 2) * s, 11 * s, 11 * s);
        g.fillTriangle(ox + (tail - 7) * s, py + (tailUp ? 5 : h - 5) * s, ox + (tail + 8) * s,
                py + (tailUp ? 5 : h - 5) * s, ox + x * s, oy + (tailUp ? tip + 2 : tip - 2) * s);
        g.setColor(0xffffff);
        g.fillRoundRect(px + 3 * s, py + 3 * s, (w - 6) * s, (h - 6) * s, 8 * s, 8 * s);
        g.fillTriangle(ox + (tail - 5) * s, py + (tailUp ? 6 : h - 6) * s, ox + (tail + 6) * s,
                py + (tailUp ? 6 : h - 6) * s, ox + x * s, oy + (tailUp ? tip + 5 : tip - 5) * s);
        if (speechFont == null)
            speechFont = army.image(ArmyFont.SMALL, ArmyFont.INK);
        boolean roomText = wideLayout != null;
        boolean previousDirect = wideLayout != null && wideLayout.direct;
        if(roomText)wideLayout.direct=true;
        try {
        for (int row = 0; row < lines.length; row++) {
            String value = wideLayout!=null?pcShort(lines[row],w-12):lines[row];
            int textX = left + (w - pcWidth(value)) / 2;
            army.draw(value, textX, y + 5 + row * 11, ArmyFont.SMALL,
                    speechOverride == null ? speechFont : speechOverride);
        }
        } finally {if(roomText)wideLayout.direct=previousDirect;}
    }

    Image antPose(int type, int pose, Image fallback) {
        Image[] poses = antPoses[type - 1];
        if (poses[pose] == null)
            poses[pose] = combatRoomArt("npc780-" + type + "-pose-" + pose);
        return poses[pose] == null ? fallback : poses[pose];
    }

    void drawNpc780(int index) {
        Battle.Unit unit = game.units[index];
        int type = unit.npc, x = unit.x - cameraX, y = unit.y - cameraY;
        if (npc780[type] == null)
            npc780[type] = combatRoomArt("npc780-" + type);
        Image sprite = npc780[type];
        if (sprite == null)
            return;
        antWasDead[index] = false;
        if (antLastWalk[index] != unit.walk) {
            antLastWalk[index] = unit.walk;
            antLastMoveFrame[index] = frame;
        }
        y += type == 3 ? 7 : 2;
        int w = sprite.getWidth() / s, h = sprite.getHeight() / s;
        boolean flip = type < 3 && unit.face > 0;
        int attackAge = 18 - unit.attackTicks;
        int queenPose = type == 3 && game.active == index ? queenActionFrame(unit) : -1;
        if (type == 3 && unit.flashTicks > 0) {
            if (queenHit == null)
                queenHit = combatRoomArt("npc780-queen-hit");
            drawQueenPose(queenHit, Math.min(7, (24 - unit.flashTicks) / 3), x, y, unit.face > 0);
        } else if (queenPose >= 0) {
            if (queenPose < 10) {
                if (queenCall == null)
                    queenCall = combatRoomArt("npc780-queen-call");
                drawQueenPose(queenCall, queenPose, x, y, unit.face > 0);
            } else {
                if (queenBow == null)
                    queenBow = combatRoomArt("npc780-queen-bow");
                drawQueenPose(queenBow, queenPose - 10, x, y, unit.face > 0);
            }
        } else if (type < 3 && unit.attackTicks > 0 && (type == 2 || attackAge < 14)) {
            if (antBeat[type - 1] == null)
                antBeat[type - 1] = combatRoomArt("npc780-beat-" + type);
            int cell = Math.max(0, attackAge);
            if (antBeat[type - 1] != null) {
                int width = antBeat[type - 1].getWidth() / ((lite ? 1 : 5) * s);
                int height = type == 1 ? 42 : 40;
                part(antBeat[type - 1], lite ? 0 : cell % 5 * width, lite ? 0 : cell / 5 * height, width, height,
                        x - width / 2, y - 38, flip);
            } else
                part(sprite, 0, 0, w, h, x - w / 2, y - h, flip);
        } else if (type < 3 && unit.attackTicks == 0 && unit.walk > 0 && frame - antLastMoveFrame[index] < 5) {
            if (antWalk[type - 1] == null)
                antWalk[type - 1] = combatRoomArt("npc780-walk-" + type);
            int cell = (unit.walk - 1) % 17 / 2;
            if (antWalk[type - 1] != null)
                part(antWalk[type - 1], lite ? 0 : cell % 3 * 48, lite ? 0 : cell / 3 * 40, 48, 40, x - 24, y - 38,
                        flip);
            else
                part(sprite, 0, 0, w, h, x - w / 2, y - h, flip);
        } else if (type < 3) {
            if (antIdle[type - 1] == null)
                antIdle[type - 1] = combatRoomArt("npc780-idle-" + type);
            int cell = (frame + index * 5) % 17;
            if (antIdle[type - 1] != null)
                part(antIdle[type - 1], lite ? 0 : cell % 5 * 44, lite ? 0 : cell / 5 * 36, 44, 36, x - 22, y - 36,
                        flip);
            else
                part(sprite, 0, 0, w, h, x - w / 2, y - h, flip);
        } else {
            if (queenIdle == null)
                queenIdle = combatRoomArt("npc780-queen-idle");
            int tick = (frame / 2) % 25;
            int pose = tick < 11 ? tick / 2 : tick == 11 ? 6 : (tick + 2) / 2;
            if (queenIdle != null)
                part(queenIdle, lite ? 0 : pose % 4 * 76, lite ? 0 : pose / 4 * 100, 76, 100, x - 38, y - 98,
                        unit.face > 0);
            else
                part(sprite, 0, 0, w, h, x - w / 2, y - h, unit.face < 0);
        }
        rect(x - 13, y + 2, 26, 3, 0x293040);
        rect(x - 12, y + 3, Math.max(1, unit.hp * 24 / unit.maxHp), 1, 0xff7954);
        pcCenter(actorName(index), Battle.clamp(x, 36, 284), y + 6);
    }

    long queenDeathStarted;

    int queenDeathPose() {
        if (queenDeathStarted == 0 && (AntCaveRules.dying(game) || game.ending() || game.over))
            queenDeathStarted = System.currentTimeMillis();
        if (queenDeathStarted == 0)
            return 0;
        return Battle.clamp((int) ((System.currentTimeMillis() - queenDeathStarted) / 133L), 0, 12);
    }

    boolean queenDeathPending() {
        return mode == 1 && game.dungeonStage == 2 && game.units[1].npc == 3 && game.units[1].hp <= 0
                && (queenDeathPose() < 12 || System.currentTimeMillis() - queenDeathStarted < 2100L);
    }

    void drawQueenPose(Image art, int pose, int x, int y, boolean flip) {
        part(art, lite ? 0 : pose % 5 * 100, lite ? 0 : pose / 5 * 102, 100, 102, x - 50, y - 98, flip);
    }

    final String[] battleNameSource = new String[Battle.MAX_UNITS], battleNameShort = new String[Battle.MAX_UNITS];

    String battleLabel(int index) {
        String label = actorName(index);
        if (!game.teams)
            return label;
        if (label.equals(battleNameSource[index]))
            return battleNameShort[index];
        battleNameSource[index] = label;
        if (textWidth(label) > 44) {
            while (label.length() > 1 && textWidth(label + "...") > 44)
                label = label.substring(0, label.length() - 1);
            label += "...";
        }
        return battleNameShort[index] = label;
    }

    void drawUnitRaw(int index) {
        if (index >= 6 && game.units[index].npc == 0)
            return;
        if (offlineDungeon.active && index > 0 && index < 6 && index % 2 == 0 && offlineDungeon.allyAt(index) < 0)
            return;
        Battle.Unit u = game.units[index];
        if (u.maxHp == 0 && u.hp <= 0 || index >= 6 && u.npc == 0 && u.hp <= 0)
            return;
        if (onlineBattle() && net.roomKind == 3 && index < net.count && index % 2 == 0 && !net.present[index]
                && u.hp <= 0)
            return;
        if (loadout.hidden(index))
            return;
        if (u.npc >= 4) {
            tribalArt.draw(index);
            return;
        }
        if (u.npc > 0) {
            if (u.hp <= 0) {
                if (u.npc == 3) {
                    // Keep the native broken-bow pose through the result delay; never rotate the
                    // queen sprite.
                    if (queenDeath == null)
                        queenDeath = combatRoomArt("npc780-queen-death");
                    int pose = queenDeathPose();
                    drawQueenPose(queenDeath, pose, u.x - cameraX, u.y - cameraY + 7, u.face > 0);
                    return;
                }
                // HP can reach zero before the next snapshot marks the death.
                // Unspawned reinforcement slots have zero max HP and stay hidden.
                if (u.npc < 3 && (u.dead || u.maxHp > 0)) {
                    if (!antWasDead[index])
                        antDeathFrame[index] = frame;
                    antWasDead[index] = true;
                    int age = frame - antDeathFrame[index];
                    if (age < 36) {
                        if (npc780[u.npc] == null)
                            npc780[u.npc] = combatRoomArt("npc780-" + u.npc);
                        Image carcass = antPose(u.npc, age < 7 ? 3 : 4, npc780[u.npc]);
                        if (carcass != null) {
                            int w = carcass.getWidth() / s, h = carcass.getHeight() / s;
                            int deathX = u.dead ? u.deathX : u.x;
                            int deathY = u.dead ? u.deathY : u.y;
                            part(carcass, 0, 0, w, h, deathX - cameraX - w / 2, deathY - cameraY - h, u.face > 0);
                        }
                    }
                    return;
                }
                return;
            }
            drawNpc780(index);
            return;
        }
        if (u.hp <= 0) {
            drawDeadUnit(index);
            return;
        }
        int x = u.x - cameraX, y = u.y - cameraY;

        if (!hitReactions.burning(index)&&(lite || presentation.effectsLevel < 25 || !(showingPowCutin() && powCutinActor == index)))
            vip.battleWing(index, false);
        if (u.rage >= 100)
            part(hudPowAura, lite ? 0 : frame / 3 % 5 * 64, 0, 64, 54, x - 32, y - 50, false);

        boolean shooting = attackPose(index) || freezeHolding(index);
        int anim = unitAnimation(index);
        oval(x - 10, y - 3, 22, 5, 0x453b35);
        if(hitReactions.burning(index))hitReactions.burn(index,x,y);
        else if (!shooting && u.slope != 0)
            drawSlopedBody(index, anim, x, y);
        else {
            // Original back and body sprites share their origin, animation and mirror.
            if (!shooting)
                part(backArt(u.weapon), lite ? 0 : (anim - 1) * 32, 0, 32, 40, x - 16, y - 38, u.face < 0);
            boolean carrying = handVisible(index);
            actorAppearance(index, anim, x - 16, y - 38, u.face < 0);
            int cs = Battle.cos(StudioWeaponPose.FIXED_HELD_ANGLE) * u.face,
                    sn = Battle.sin(StudioWeaponPose.FIXED_HELD_ANGLE);
            // Draw held art above the body; only the grip is restored below.
            // Rendering rear-hand weapons underneath the full avatar hides small items.
            if (carrying)
                drawHeldItem(index, x, y);
            if (carrying && u.angelHolding == 0 && !flightActor(index) && !(index == game.active && game.freezeShot)
                    && StudioWeaponPose.overlay(u.weapon, index == game.active && game.pow,
                            StudioWeaponPose.phase(anim, throwingActor(index)))) {
                studioArm.draw(index, anim, x, y, throwingActor(index));
            } else if (carrying && throwingActor(index)) {
                if (u.weapon != 14 || flightActor(index) || freezeHolding(index))
                    restoreHandClip(index, anim, x, y, handOffsetX(index), handOffsetY(index), 4, 4);
            }
            if (!throwingActor(index) && u.attackTicks >= 6) {
                oval(x + cs * 17 / 1024 - 3, y - 12 - sn * 17 / 1024 - 3, 6, 6, u.weapon == 9 ? 0x8ceaff : 0xffdb85);
            }
        }
        hitReactions.face(index,x,y);
        if (presentation.effects && u.angelHolding == 0)
            combatWeapons.launch(index, x, y);
        if (!hitReactions.burning(index)&&(lite || presentation.effectsLevel < 25 || !(showingPowCutin() && powCutinActor == index)))
            vip.battleWing(index, true);
        if (u.freezeTurns > 0)
            loadout.frost(x, y);
        if (index == game.active && !game.busy()) {
            int by = y - 44 + (frame / 6 % 2);
            line(x - 4, by, x, by + 3, 0x5edbff);
            line(x, by + 3, x + 4, by, 0x5edbff);
        }
        rect(x - 13, y + 2, 26, 3, 0x293040);
        rect(x - 12, y + 3, 24 * u.hp / u.maxHp, 1, hudBlueTeam(index) ? 0x58b8ff : 0xff7954);
        if (x >= 0 && x < 320) {
            String label = battleLabel(index);
            Image level = levelIcon(actorExp(index));
            int levelSpace = level == null ? 0 : level.getWidth() / s + 3;
            int labelWidth = textWidth(label);
            int labelX = Battle.clamp(x - labelWidth / 2, 1 + levelSpace, 318 - labelWidth);
            img(level, labelX - levelSpace, y + 5);
            text(label, labelX, y + 6);
        }
        if (u.landingTicks > 0) {
            if (fxLanding == null)
                fxLanding = combatEffect("flight-landing");
            int effectFrame = Math.min(12, (32 - u.landingTicks) * 13 / 32);
            part(fxLanding, effectFrame % 4 * 64, effectFrame / 4 * 80, 64, 80, x - 32, y - 72, false);
        }
        if (u.flashTicks > 0 && u.lastBuff != 22 && u.lastBuff != 23 && u.lastBuff != 24 && u.lastBuff != 26) {
            if (fxBuff == null)
                fxBuff = combatEffect("buff-flash");
            int effectFrame = Math.min(15, (36 - u.flashTicks) * 16 / 36);
            part(fxBuff, effectFrame % 4 * 56, effectFrame / 4 * 67, 56, 67, x - 28, y - 58, false);
            if (u.flashTicks <= 27 && u.flashTicks > 7)
                img(buffArt(u.lastBuff), x - 13, y - 65 - (36 - u.flashTicks) / 4);
        }
    }

    void drawDamagePopups() {
        for (int n = 0; n < game.damagePopupCount; n++) {
            Battle.DamagePopup popup = game.damagePopups[n];
            String digits = "" + popup.value;
            int x = popup.x - cameraX - digits.length() * 5, y = popup.y - cameraY - Math.min(24, popup.age * 2 / 3);
            if (popup.style == Battle.DamagePopup.STYLE_BPOW)
                img(fxDamageBackground, popup.x - cameraX - 29, y - 5);
            Image digitsArt = popup.style == Battle.DamagePopup.STYLE_SPECIAL && fxDamageSpecial != null
                    ? fxDamageSpecial
                    : fxDamage;
            for (int i = 0; i < digits.length(); i++)
                part(digitsArt, (digits.charAt(i) - '0') * 12, 0, 12, 18, x + i * 10, y, false);
        }
    }

    // One cached active pose, sharing the existing terrain-slope work buffers.
    // The hands are extracted from the original outfit, not invented sprites.
    Image aimPoseBody, aimPoseRear, aimPoseFront;
    int aimPoseActor = -1, aimPoseAnim, aimPoseFace, aimPoseLean;
    boolean aimPoseLowMemory;
    static final int AIM_BODY_W = 80, AIM_BODY_H = 60, AIM_BODY_X = 40, AIM_BODY_Y = 54;

    void ensureSlopeWorkspace() {
        int side = 88 * s;
        if (slopePixels == null || slopeRotated == null || slopeLayer == null) {
            int[] source = new int[side * side], rotated = new int[side * side], layer = new int[48 * 48 * s * s];
            slopePixels = source;
            slopeRotated = rotated;
            slopeLayer = layer;
        }
    }

    void stampAimActor(int index, int anim, boolean flip) {
        if (onlineBattle() && net.custom[index]) {
            stampLookLayers(net.layers[index], anim, flip);
        } else if (!onlineBattle() && index == 0 && customLook) {
            stampLookLayers(lookLayers, anim, flip);
        } else {
            int sex = index == 0 ? gender : 1 - gender;
            stampSlopeLayer((onlineBattle() || index > 0) && actors[index] != null ? actors[index] : hero[sex],
                    actorCell(anim, false), flip);
        }
    }

    Image aimHand(int face, int hx, int hy, boolean remove) {
        // Five logical pixels across the palm, six high. Mirror source rectangle
        // exactly.
        int w = 5 * s, h = 6 * s, side = 88 * s;
        int left = (44 + (face > 0 ? hx - 2 : -hx - 3)) * s, top = (60 + hy - 3) * s;
        for (int row = 0; row < h; row++)
            for (int col = 0; col < w; col++) {
                int at = (top + row) * side + left + col;
                slopeLayer[row * w + col] = slopePixels[at];
                if (remove)
                    slopePixels[at] = 0;
            }
        return Image.createRGBImage(slopeLayer, w, h, true);
    }

    boolean prepareAimPose(int index, int anim, int face, int lean) {
        if (aimPoseLowMemory)
            return false;
        if (aimPoseBody != null && aimPoseActor == index && aimPoseAnim == anim && aimPoseFace == face
                && aimPoseLean == lean)
            return true;
        aimPoseBody = aimPoseRear = aimPoseFront = null;
        aimPoseActor = -1;
        boolean hadWorkspace = slopePixels != null && slopeRotated != null && slopeLayer != null;
        try {
            ensureSlopeWorkspace();
            for (int i = 0; i < slopePixels.length; i++)
                slopePixels[i] = 0;
            stampAimActor(index, anim, face < 0);
            aimPoseRear = aimHand(face, -2, -7, false);
            // Remove the old supporting palm; it will be placed on the angled barrel.
            aimPoseFront = aimHand(face, 4, -8, true);
            int side = 88 * s, w = AIM_BODY_W * s, h = AIM_BODY_H * s, ax = AIM_BODY_X * s, ay = AIM_BODY_Y * s;
            int cs = Battle.cos(lean), sn = Battle.sin(lean), pos = 0;
            int rowX = -cs * ax + sn * ay, rowY = -sn * ax - cs * ay;
            for (int py = 0; py < h; py++, rowX -= sn, rowY += cs) {
                int nx = rowX, ny = rowY;
                for (int px = 0; px < w; px++, nx += cs, ny += sn) {
                    int sx = 44 * s + AimGripPose.round(nx), sy = 60 * s + AimGripPose.round(ny);
                    slopeRotated[pos++] = sx >= 0 && sx < side && sy >= 0 && sy < side ? slopePixels[sy * side + sx]
                            : 0;
                }
            }
            aimPoseBody = Image.createRGBImage(slopeRotated, w, h, true);
            aimPoseActor = index;
            aimPoseAnim = anim;
            aimPoseFace = face;
            aimPoseLean = lean;
            return true;
        } catch (OutOfMemoryError low) {
            aimPoseBody = aimPoseRear = aimPoseFront = null;
            aimPoseActor = -1;
            aimPoseLowMemory = true;
            if (!hadWorkspace)
                slopePixels = slopeRotated = slopeLayer = null;
            // Keep the original non-rotating body fallback available on low-heap handsets.
            return false;
        }
    }

    boolean drawTwoHandPose(int index, int anim, int x, int y) {
        Battle.Unit u = game.units[index];
        if (!combatWeapons.ready(u.weapon))
            return false;
        int angle = Battle.aimAngle(u), face = AimGripPose.direction(u.face, angle),
                a = AimGripPose.signedFrameAngle(angle);
        int lean = AimGripPose.lean(u.face, angle, u.slope);
        if (!prepareAimPose(index, anim, face, lean))
            return false;
        int rx = x + AimGripPose.rotateX(face * -2, -7, lean), ry = y + AimGripPose.rotateY(face * -2, -7, lean);
        int wx = AimGripPose.anchorX(u.weapon, face, a, rx), wy = AimGripPose.anchorY(u.weapon, a, ry);
        int fx = wx + face * AimGripPose.rotateX(AimGripPose.frontX(u.weapon), AimGripPose.frontY(u.weapon), a);
        int fy = wy + AimGripPose.rotateY(AimGripPose.frontX(u.weapon), AimGripPose.frontY(u.weapon), a);
        // Both signed angle ranges are baked upright; only mirror left/right.
        int transform = face < 0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE;
        img(aimPoseBody, x - AIM_BODY_X, y - AIM_BODY_Y);
        combatWeapons.draw(u.weapon, index == game.active && game.pow, WeaponCombatArt.HELD,
                AimGripPose.atlasFrame(angle), wx, wy, transform);
        img(aimPoseFront, fx - (face > 0 ? 2 : 3), fy - 3);
        img(aimPoseRear, rx - (face > 0 ? 2 : 3), ry - 3);
        return true;
    }

    void drawSlopedBody(int index, int anim, int x, int y) {
        if (index < 0 || index >= actors.length)
            return;
        Battle.Unit u = game.units[index];
        int key = anim + 100 * (u.slope + 65) + 20000 * (u.face + 1) + 60000 * u.weapon;
        if (slopeBody[index] == null || slopeKeys[index] != key) {
            int side = 88 * s;
            if (slopePixels == null) {
                slopePixels = new int[side * side];
                slopeRotated = new int[side * side];
                slopeLayer = new int[48 * 48 * s * s];
            }
            for (int i = 0; i < slopePixels.length; i++)
                slopePixels[i] = 0;
            stampSlopeLayer(backArt(u.weapon), lite ? 0 : anim - 1, u.face < 0);
            int sex = index == 0 ? gender : 1 - gender;
            if (onlineBattle() && net.custom[index]) {
                stampLookLayers(net.layers[index], anim, u.face < 0);
            } else if (!onlineBattle() && index == 0 && customLook) {
                stampLookLayers(lookLayers, anim, u.face < 0);
            } else
                stampSlopeLayer((onlineBattle() || index > 0) && actors[index] != null ? actors[index] : hero[sex],
                        actorCell(anim, false), u.face < 0);
            int cs = Battle.cos(u.slope), sn = Battle.sin(u.slope), ax = 44 * s, ay = 60 * s;
            int rowX = -cs * ax + sn * ay + 512, rowY = -sn * ax - cs * ay + 512, pos = 0;
            for (int py = 0; py < side; py++, rowX -= sn, rowY += cs) {
                int nx = rowX, ny = rowY;
                for (int px = 0; px < side; px++, nx += cs, ny += sn) {
                    int sx = ax + ((nx + (nx < 0 ? 1023 : 0)) >> 10), sy = ay + ((ny + (ny < 0 ? 1023 : 0)) >> 10);
                    slopeRotated[pos++] = sx >= 0 && sx < side && sy >= 0 && sy < side ? slopePixels[sy * side + sx]
                            : 0;
                }
            }
            slopeBody[index] = Image.createRGBImage(slopeRotated, side, side, true);
            slopeKeys[index] = key;
        }
        img(slopeBody[index], x - 44, y - 60);
    }

    void stampSlopeLayer(Image art, int cell, boolean flip) {
        stampSlopeRows(art, cell, flip, 0, 48);
    }

    void stampSlopeRows(Image art, int cell, boolean flip, int from, int to) {
        if (art == null)
            return;
        boolean hair = art.getHeight() == 48 * s;
        int width = (hair ? 48 : 32) * s, height = (hair ? 48 : 40) * s, side = 88 * s, left = (hair ? 20 : 28) * s,
                top = (hair ? 18 : 22) * s;
        int start = Math.max(0, Math.min(height, from * s)), end = Math.max(start, Math.min(height, to * s));
        if (end <= start)
            return;
        art.getRGB(slopeLayer, start * width, width, cell * width, start, width, end - start);
        for (int y = start; y < end; y++)
            for (int x = 0; x < width; x++) {
                int fg = slopeLayer[y * width + (flip ? width - 1 - x : x)], alpha = fg >>> 24;
                if (alpha == 0)
                    continue;
                int index = (top + y) * side + left + x, bg = slopePixels[index], backAlpha = bg >>> 24;
                if (alpha == 255 || backAlpha == 0) {
                    slopePixels[index] = fg;
                    continue;
                }
                int weight = (backAlpha * (255 - alpha) + 127) / 255, outAlpha = alpha + weight;
                int red = (((fg >> 16) & 255) * alpha + ((bg >> 16) & 255) * weight + outAlpha / 2) / outAlpha;
                int green = (((fg >> 8) & 255) * alpha + ((bg >> 8) & 255) * weight + outAlpha / 2) / outAlpha;
                int blue = ((fg & 255) * alpha + (bg & 255) * weight + outAlpha / 2) / outAlpha;
                slopePixels[index] = (outAlpha << 24) | (red << 16) | (green << 8) | blue;
            }
    }

    void drawDeadUnit(int index) {
        Battle.Unit u = game.units[index];
        int x = u.deathX - cameraX, y = u.deathY - cameraY;
        if (!u.dead) {
            x = u.x - cameraX;
            y = Math.min(Battle.H - 4, u.y) - cameraY;
        }
        img(hudTomb, x - 11, y - 29);
        int bob = Battle.sin(frame * 5) * 3 / 1024;
        actorAppearance(index, 26, x - 16, y - 65 + bob, u.face < 0);
        center(actorName(index), Math.max(30, Math.min(290, x)), y + 5);
    }

    void drawHeldItem(int index, int x, int y) {
        if (game.units[index].angelHolding > 0) {
            Battle.Unit a = game.units[index];
            img(loadout.icon(a.angelHolding), x + a.face * handOffsetX(index) - 12, y + handOffsetY(index) - 12);
            return;
        }
        if (flightActor(index)) {
            Battle.Unit u = game.units[index];
            drawFlight(Battle.aimCos(u), -Battle.aimSin(u), 0,
                    x + u.face * handOffsetX(index), y + handOffsetY(index));
            return;
        }
        if (index == game.active && game.freezeShot) {
            img(loadout.ice(), x + game.units[index].face * handOffsetX(index) - 12, y + handOffsetY(index) - 8);
            return;
        }
        Battle.Unit u = game.units[index];
        boolean powered = index == game.active && game.pow;
        int phase = StudioWeaponPose.phase(unitAnimation(index), throwingActor(index));
        int angle = StudioWeaponPose.FIXED_HELD_ANGLE;
        int held = StudioWeaponPose.frame(u.weapon, powered, phase, angle);
        if (combatWeapons.draw(u.weapon, powered, WeaponCombatArt.HELD, held,
                x + u.face * handOffsetX(index), y + handOffsetY(index),
                u.face < 0 ? Sprite.TRANS_MIRROR : Sprite.TRANS_NONE))
            return;
        if (u.weapon == 8 && !powered && tribalArt.heldPlayerSpear(u.face, unitAnimation(index), angle,
                x + u.face * handOffsetX(index), y + handOffsetY(index)))
            return;
        int size = handSize(u.weapon);
        Image art = heldArt(u.weapon);
        if (art != null && art.getWidth() >= size * s && art.getHeight() >= size * s)
            g.drawRegion(art,
                    Math.min(twoHandAim(u.weapon) && !throwingActor(index) ? heldFrame(index) * 7 / 12
                            : heldFrame(index), art.getWidth() / (size * s) - 1) * size * s,
                    0, size * s, size * s, heldTransform(index),
                    ox + (x + u.face * handOffsetX(index) - size / 2) * s, oy + (y + handOffsetY(index) - size / 2) * s,
                    Graphics.TOP | Graphics.LEFT);
    }

    Image opponentStanding;
    int opponentStandingGender = -1;
    final Image[] teamNameBackground = new Image[2];
    String teamNameCached, teamNameShown;
    boolean teamNameSmall;
    int teamNameWidth;

    boolean hudBlueTeam(int actor) {
        int side = (game.teams ? game.units[actor].team : actor) == 0 ? 0 : 1;
        if (!onlineBattle() && offlineLobby.match && offlineLobby.kind == 1)
            return (side ^ offlineLobby.localSide) == 1;
        return side == 0;
    }

    void drawTeamName() {
        String name = activeStandingName();
        if (name == null)
            name = "";
        int side = hudBlueTeam(game.active) ? 0 : 1;
        // Keep the label left of the central wind HUD. Fit long names with the small
        // font.
        final int limit = 132;
        if (teamNameCached == null || !teamNameCached.equals(name)) {
            teamNameCached = name;
            teamNameSmall = true;
            teamNameShown = pcShort(name, limit - 9);
            teamNameWidth = Math.max(9, Math.min(limit, pcWidth(teamNameShown) + 9));
        }
        int w = teamNameWidth;
        if (teamNameBackground[side] == null || teamNameBackground[side].getWidth() != w * s) {
            int width = w * s, height = 14 * s;
            int[] pixels = new int[width * height];
            int color = side == 0 ? 0x164bff : 0xf02026;
            for (int x = 0; x < width; x++) {
                int alpha = 245 - 70 * x / width;
                for (int y = 0; y < height; y++)
                    pixels[y * width + x] = (alpha << 24) | color;
            }
            teamNameBackground[side] = Image.createRGBImage(pixels, width, height, true);
        }
        img(teamNameBackground[side], 0, 0);
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(ox, oy, limit * s, 14 * s);
        if (teamNameSmall)
            pcText(teamNameShown, 2, 2);
        else
            text(teamNameShown, 2, 0);
        g.setClip(cx, cy, cw, ch);
    }

    String activeStandingName() {
        return actorName(game.active);
    }

    void drawQueenTitle() {
        int age = game.botPhase - AntCaveRules.QUEEN_TITLE;
        int alpha = 56 + Math.min(5, Math.min(age, AntCaveRules.QUEEN_CALL - game.botPhase) / 2) * 20;
        if (queenShade == null || queenShadeAlpha != alpha) {
            int[] pixels = new int[320 * s * 8 * s];
            for (int i = 0; i < pixels.length; i++)
                pixels[i] = alpha << 24;
            queenShade = Image.createRGBImage(pixels, 320 * s, 8 * s, true);
            queenShadeAlpha = alpha;
        }
        for (int y = 0; y < 240; y += 8)
            img(queenShade, 0, y);
        if (queenTitle == null)
            queenTitle = combatRoomArt("npc780-queen-title");
        int reveal = age < 10 ? 101 : age < AntCaveRules.QUEEN_TITLE_REVEAL ? 183 : 304;
        clip(8, 40, reveal, 34);
        img(queenTitle, 8, 40);
        all();
    }

    void drawBossStatus() {
        if (bossFrame == null) {
            bossFrame = combatRoomArt("npc780-boss-frame");
            bossHp = combatRoomArt("npc780-boss-hp");
            bossPortrait = combatRoomArt("npc780-boss-portrait");
        }
        Battle.Unit queen = game.units[1];
        int percent = queen.hp <= 0 ? 0 : Math.max(1, queen.hp * 100 / Math.max(1, queen.maxHp));
        int x = 171;
        int cy = g.getClipY(), cx = g.getClipX(), cw = g.getClipWidth(), ch = g.getClipHeight();
        img(bossFrame, x, 0);
        img(bossPortrait, x + 3, 3);
        if (percent > 0) {
            g.clipRect(ox + (x + 29) * s, oy + 10 * s, Math.max(1, 46 * percent / 100) * s, 12 * s);
            img(bossHp, x + 23, 9);
        }
        g.setClip(cx, cy, cw, ch);
        pcCenter("Daniliz", x + 43, 2);
        pcCenter(percent + "%", x + 50, 14);
    }

    int battleTimerX() {
        return TribalRules.twins(game) ? 150 : 160;
    }

    boolean passHit(int x, int y) {
        int left = battleTimerX() - 16;
        return battleControlsVisible() && x >= left && x < left + 32 && y >= 62 && y < 76;
    }

    void drawTop() {
        boolean twinBossHud = TribalRules.twins(game);
        boolean bossHud = game.dungeonStage == 2 || twinBossHud || game.dungeonStage == 6;
        if (offlineDungeon.active || onlineBattle() && net.roomKind == 3) {
            int stage = offlineDungeon.active ? offlineDungeon.stage : net.dungeonStage,
                    kills = offlineDungeon.active ? offlineDungeon.kills : net.dungeonKills,
                    diff = offlineDungeon.active ? offlineDungeon.difficulty : net.dungeonDifficulty;
            if (stage < 3)
                pcText(stage == 1 ? "Ải 1: " + kills + "/20" : "Ải 2: Nữ Vương", 72, 32);
            pcText(dungeon.difficultyName(diff), 193, twinBossHud ? 61 : 32);
        }
        tribalArt.hud();
        int activeNpc = game.units[game.active].npc;
        final int topLeftPreviewX = 4;
        final int topLeftPreviewY = 9;
        final int topLeftVipCenterX = 24;
        if (activeNpc == 0)
            vip.back(vip.actorExp(game.active), vip.actorWing(game.active), topLeftVipCenterX, 58, 1, false);
        if (activeNpc >= 4)
            tribalArt.header(activeNpc);
        else if (activeNpc > 0 && activeNpc < npcHeader780.length) {
            if (npcHeader780[activeNpc] == null) {
                Image source = combatRoomArt("npc780-" + activeNpc);
                if (source != null) {
                    int width = Math.min(48, source.getWidth() / s);
                    int height = source.getHeight() * width / source.getWidth();
                    npcHeader780[activeNpc] = NativeUi.fit(source, width * s, height * s, 0);
                }
            }
            img(npcHeader780[activeNpc], 0, 12);
        } else if (onlineBattle())
            img(actorStand[game.active], topLeftPreviewX, topLeftPreviewY);
        else if (game.active == 0)
            standingAppearance(topLeftPreviewX, topLeftPreviewY);
        else if (actorStand[game.active] != null)
            img(actorStand[game.active], topLeftPreviewX, topLeftPreviewY);
        else {
            int opponentGender = 1 - gender;
            if (opponentStanding == null || opponentStandingGender != opponentGender) {
                try {
                    opponentStanding = load("heroStand" + opponentGender);
                    opponentStandingGender = opponentGender;
                } catch (IOException e) {
                    opponentStanding = null;
                }
            }
            img(opponentStanding, topLeftPreviewX, topLeftPreviewY);
        }
        if (game.teams || onlineBattle() && net.roomKind == 3) {
            for (int i = 0; i < game.unitCount; i++)
                if (turnPortraitParticipant(i))
                    drawTurnPortrait(i, teamPortraitX(i), 1);
        } else {
            drawTurnPortrait(0, 112, 1);
            drawTurnPortrait(1, 184, 1);
        }
        drawMiniMap();
        int windX = bossHud ? 152 : game.teams ? 156 : 160;
        img(hudWindTitle, windX - 12, 0);
        part(hudWindArrow, 0, 0, 36, 12, windX - 18, 10, game.wind >= 0);
        center("" + Math.abs(game.wind) / 10 + "." + Math.abs(game.wind) % 10, windX, 10);
        if (game.dungeonStage == 2) {
            drawBossStatus();
        }
        if (battleControlsVisible()) {
            int seconds = (game.countdown + 29) / 30;
            String digits = "" + seconds;
            int timerX = battleTimerX();
            int x = timerX - digits.length() * 10;
            for (int i = 0; i < digits.length(); i++)
                part(hudCountDown, (digits.charAt(i) - '0') * 20, 0, 20, 28, x + i * 20, 32, false);
            img(hudPass, timerX - 16, 62);
        }
        // Draw the active name last, above every player/NPC portrait, in every mode.
        drawTeamName();
    }

    // 24px portraits and their selection glow fit before the minimap at x=248.
    int teamPortraitX(int index) {
        if (game.dungeonStage > 0 || onlineBattle() && net.roomKind == 3)
            return (index % 2 == 0 ? 61 : 174) + index / 2 * 24;
        // From the wind HUD outwards. Keep team colors and actor identity stable.
        return index % 2 == 0 ? 113 - index / 2 * 24 : 174 + index / 2 * 24;
    }

    // HF36: keep actual battle participants registered for HUD speech even at HP=0.
    int hudParticipantMask;
    int[] defeatedPortraitShade;

    boolean turnPortraitParticipant(int index) {
        if (index < 0 || index >= 6 || index >= game.unitCount || game.units[index].npc != 0)
            return false;
        if (onlineBattle() && net.roomKind == 3)
            return index % 2 == 0 && net.present[index];
        if (game.units[index].hp > 0 || onlineBattle() && net.present[index])
            hudParticipantMask |= 1 << index;
        return (hudParticipantMask & (1 << index)) != 0;
    }

    void shadeDefeatedPortrait(int x, int y) {
        int side = 22 * s;
        if (defeatedPortraitShade == null || defeatedPortraitShade.length != side * side) {
            defeatedPortraitShade = new int[side * side];
            for (int i = 0; i < defeatedPortraitShade.length; i++)
                defeatedPortraitShade[i] = 0xB04A4A4A;
        }
        g.drawRGB(defeatedPortraitShade, 0, side, ox + (x + 1) * s, oy + (y + 1) * s, side, side, true);
    }

    final Image[] npcHud780 = new Image[4], npcHeader780 = new Image[4];

    void drawTurnPortrait(int index, int x, int y) {
        net.chat.roomSpeech.head(index, x + 12, y + 26);
        img(hudPropSlot, x, y);
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(ox + (x + 1) * s, oy + (y + 1) * s, 22 * s, 22 * s);
        int type = game.units[index].npc;
        if (type > 0 && type < npcHud780.length) {
            if (npcHud780[type] == null) {
                Image source = combatRoomArt("npc780-" + type);
                if (source != null) {
                    if (type == 3)
                        source = Image.createImage(source, 0, 0, source.getWidth(),
                                Math.min(source.getHeight(), source.getWidth()), 0);
                    npcHud780[type] = NativeUi.fit(source, 22 * s, 22 * s, 0);
                }
            }
            img(npcHud780[type], x + 1, y + 1);
        } else {
            vip.back(vip.actorExp(index), vip.actorWing(index), x + 12, y + 25, 2, false);
            actorAppearance(index, 0, x - 4, y - 7, false);
        }
        boolean defeated = game.units[index].hp <= 0;
        if (defeated)
            shadeDefeatedPortrait(x, y);
        g.setClip(cx, cy, cw, ch);
        int color = defeated ? 0x777777 : index == game.active ? 0xffd455 : 0xc5d1d9;
        line(x, y, x + 23, y, color);
        line(x, y, x, y + 23, color);
        line(x + 23, y, x + 23, y + 23, color);
        // Always paint the empty track first; a zero-HP portrait must not show the map
        // behind it.
        rect(x + 1, y + 24, 22, 2, 0x293040);
        if (!defeated)
            nativeFill(hudPortraitHP, x + 1, y + 24, 22, 2, game.units[index].hp, game.units[index].maxHp);
        if (!defeated && index == game.active && !game.over)
            drawSelectionGlow(x - 2, y - 2, 28, 28);
    }

    int[] miniSample;

    void drawMiniMap() {
        if (miniTerrain == null || miniDirty) {
            int width = 70 * s, height = 34 * s;
            if (miniSample == null)
                miniSample = new int[width * height];
            int[] sample = miniSample;
            if (pixels != null)
                for (int y = 0; y < height; y++)
                    for (int x = 0; x < width; x++)
                        sample[y * width + x] = pixels[(y * terrainHeight / height) * terrainWidth
                                + x * terrainWidth / width];
            miniTerrain = Image.createRGBImage(sample, width, height, true);
            miniDirty = false;
        }
        img(hudMapFrame, 248, 0);
        img(hudMapGrid, 249, 9);
        img(miniTerrain, 249, 9);
        img(hudMapTitle, 248, 0);
        img(hudMapSettings, 302, 1);
        img(hudMapClose, 311, 1);
        text("Dừng", 270, 0);
        int left = 249 + Battle.clamp(cameraX, 0, Battle.W - 320) * 70 / Battle.W,
                top = 9 + Battle.clamp(cameraY, 0, Battle.H - viewHeight()) * 34 / Battle.H;
        int width = 320 * 70 / Battle.W, height = Math.min(viewHeight(), Battle.H - Math.max(0, cameraY)) * 34 / Battle.H;
        line(left, top, left + width, top, 0xf3f0dc);
        line(left, top, left, top + height, 0xf3f0dc);
        line(left + width, top, left + width, top + height, 0xf3f0dc);
        line(left, top + height, left + width, top + height, 0xf3f0dc);
        for (int i = 0; i < game.unitCount; i++) {
            Battle.Unit u = game.units[i];
            if (loadout.hidden(i) || game.dungeonStage > 0 && u.hp <= 0)
                continue;
            oval(248 + u.x * 70 / Battle.W, 8 + Math.min(Battle.H, u.y) * 34 / Battle.H, 3, 3,
                    u.hp <= 0 ? 0x9b9b9b : hudBlueTeam(i) ? 0x48aeff : 0xff3734);
        }
    }

    final Image[] grayProps = new Image[5];

    Image grayProp(int i) {
        if (grayProps[i] == null)
            grayProps[i] = combatRoomArt("buff754-gray" + i);
        return grayProps[i];
    }

    boolean propDisabled(int i, Battle.Unit u) {
        return BattleProps.propBlocked(game,i) || u.energy < Battle.propCost(i) || i == 4 && u.flyCooldown > 0
                || i == 3 && (u.heals <= 0 || u.hp >= u.maxHp) || i == 0 && game.extra > 2 || i == 1 && game.triple
                || i == 2 && game.boost >= 100 || game.freezeShot && (i == 0 || i == 1 || i == 2 || i == 4);
    }

    // Logical 320x240 HUD coordinates; drawing and touch use the same layout.
    static final int HUD_MERGED_REVISION_3 = 3;
    static final int HUD_DIAL_Y = 198, HUD_CAMERA_Y = 226, HUD_CAMERA_AIM_Y = 187;

    int cameraHudY() {
        return battleControlsVisible() && !freeCamera ? HUD_CAMERA_AIM_Y : HUD_CAMERA_Y;
    }

    boolean cameraHudHit(int x, int y) {
        int top = cameraHudY();
        return x >= 0 && x < Math.max(40, textWidth(freeCamera ? "Về NV" : "Camera") + 4) && y >= top
                && y < Math.min(240, top + 12);
    }

    boolean dialHudHit(int x, int y) {
        return x >= 0 && x < 40 && y >= HUD_DIAL_Y && y < HUD_DIAL_Y + 40 && !cameraHudHit(x, y);
    }

    void drawHud() {
        int nativeOy = oy;
        if (wideLayout != null) oy -= 60 * s;
        Battle.Unit u = game.units[playerActor()];
        boolean controls = battleControlsVisible() && !freeCamera;
        if (controls) {
            img(hudAngleJoin, 0, HUD_DIAL_Y);
            // Paint power numbers and pointer over the buff icons.
            drawPowerRuler(u);
            drawAngleDial(u);
            // Hide the whole local HP/energy panel with the firing controls.
            img(hudHealthFrame, 208, 212);
            nativeFill(hudEnergyFill, 210, 214, 54, 6, u.energy, u.maxEnergy);
            nativeFill(hudHealthFill, 210, 223, 63, 11, u.hp, u.maxHp);
            center("" + u.energy, 237, 212);
            center("" + u.hp, 241, 222);
            int rage = Battle.clamp(u.rage, 0, 100);
            part(hudPowRing, rage / 10 * 44, 0, 44, 44, 270, 188, false);
            if (BattleProps.angelUsed(game)) {
                img(hudPowLabel, 282, 202);
                center("Khóa", 292, 220);
            } else if (rage >= 100) {
                if (frame / 5 % 2 == 0) {
                    img(hudPowReady, 278, 195);
                } else
                    img(hudPowLabel, 282, 202);
            } else {
                img(hudPowLabel, 282, 202);
                center(isLocalTurn() && game.pow ? "Đã bật" : "" + rage, 292, 220);
            }
            if (isLocalTurn() && game.pow) {
                line(272, 188, 311, 188, 0xffe37e);
                line(272, 232, 311, 232, 0xffe37e);
            }
            if (wideLayout != null) oy = nativeOy;
            for (int i = 0; i < 5; i++) {
                int px = wideLayout != null ? 50 + i * 26 : 296, py = wideLayout != null ? 125 : 50 + i * 27;
                img(hudPropSlot, px, py);
                img(propDisabled(i, u) ? grayProp(i) : propArt[i], px - 1, py + 1);
                if(presentation.showKeyHints){
                String boundKey = keyBindings.name(PROP_KEYS[i].charAt(0) + 32);
                int keyRight = i == 3 || i == 4 && u.flyCooldown > 0 ? px + 8 : px + 23;
                int keyX = Math.min(px + 1, keyRight - textWidth(boundKey));
                rect(keyX - 1, py, textWidth(boundKey) + 2, 9, 0x263444);
                text(boundKey, keyX, py - 2);
                }
                if (i == 4 && u.flyCooldown > 0) {
                    text("" + Math.min(2, u.flyCooldown), px + 10, py - 2);
                }
                if (i == 3) {
                    rect(px + 9, py, 15, 10, 0x172235);
                    text("" + u.heals, px + 10, py - 2);
                }
            }
            if (wideLayout != null) oy = nativeOy - 60 * s;
            if(presentation.showKeyHints){String powKey = keyBindings.name('b');
            text(powKey, Math.min(306, 319 - textWidth(powKey)), 188);}
            if (buffFlash > 0 && mode != 3)
                drawTools();
        }
        loadout.hud();
        if(wideLayout==null || freeCamera) text(freeCamera ? "Về NV" : "Camera", 2, cameraHudY());
        drawUsedBuffs(controls);
        if(controls&&wideLayout!=null&&isLocalTurn()&&(game.charging||game.busy())){oy=nativeOy-60*s;int pointer=55+151*Battle.clamp(u.power,0,100)/100;center(""+u.power,Math.max(62,Math.min(198,pointer)),204);}
        oy = nativeOy;
        pets.drawHud();
        oy = nativeOy;
    }

    // Snapshot/Offline Battle already records the actual ordered buffs of the
    // active turn.
    // Persistent effects occupy one HUD slot each, not a second turn-history icon.
    void drawUsedBuffs(boolean controls) {
        int start = Math.max(44, textWidth(freeCamera ? "Về NV" : "Camera") + 7);
        int columns = controls ? Math.max(1, (184 - start) / 25) : Math.max(1, (320 - start) / 25);
        int y = controls ? (wideLayout!=null?158:180) : 216;
        int at = 0;
        for (int i = 0; i < game.usedPropCount && i < game.usedPropHistory.length; i++) {
            int id = game.usedPropHistory[i];
            int item = id - 11;
            if (item == BattleProps.HOLY || item == BattleProps.PURITY || item == BattleProps.SLAY
                    || item == BattleProps.SHIELD || item == AegisRules.ID)
                continue;
            Image art = buffArt(id);
            if (art == null)
                continue;
            int x = start + (at % columns) * 25, rowY = y - (at / columns) * 25;
            at++;
            img(hudPropSlot, x, rowY);
            img(art, x - 1, rowY + 1);
        }
        // Free practice can switch the controlled actor with H.
        Battle.Unit a = game.units[quests.lab.active ? game.active : playerActor()];
        for (int i = 0; i < 5; i++) {
            int value = i == 0 ? a.angelHoly
                    : i == 1 ? a.angelShield : i == 2 ? a.angelSlay : i == 3 ? a.armorTurns : a.aegisHits;
            if (value <= 0)
                continue;
            int x = start + at % columns * 25, yy = y - at / columns * 25;
            at++;
            img(hudPropSlot, x, yy);
            if (i < 4 && hudActiveBuffs != null)
                part(hudActiveBuffs, i * 24, 0, 24, 24, x, yy, false);
            else
                img(loadout.icon(i < 3 ? BattleProps.HOLY + i : i == 3 ? BattleProps.SHIELD : AegisRules.ID), x, yy);
            pcCenter("" + value, x + 12, yy + 14);
        }
    }

    void drawAngleDial(Battle.Unit u) {
        if (dialFace == null || dialSlope != u.slope) {
            int side = 40 * s;
            if (dialPixels == null) {
                dialPixels = new int[side * side];
                hudAngle.getRGB(dialPixels, 0, side, 0, 0, side, side);
            }
            if (dialRotated == null)
                dialRotated = new int[side * side];
            int[] rotated = dialRotated;
            int cs = Battle.cos(u.slope), sn = Battle.sin(u.slope), middle = side - 1;
            for (int py = 0; py < side; py++)
                for (int px = 0; px < side; px++) {
                    int dx = 2 * px - middle, dy = 2 * py - middle;
                    int sx = (cs * dx - sn * dy + middle * 1024 + 1024) / 2048,
                            sy = (sn * dx + cs * dy + middle * 1024 + 1024) / 2048;
                    rotated[py * side + px] = sx >= 0 && sx < side && sy >= 0 && sy < side ? dialPixels[sy * side + sx]
                            : 0;
                }
            dialFace = Image.createRGBImage(rotated, side, side, true);
            dialSlope = u.slope;
        }
        img(dialFace, 0, HUD_DIAL_Y);
        dialNeedle(u, Battle.minAimAngle(u), 0x151515, 17);
        dialNeedle(u, Battle.maxAimAngle(u), 0x151515, 17);
        dialNeedle(u, Battle.aimAngle(u), 0xf23825, 16);
        oval(18, HUD_DIAL_Y + 18, 4, 4, 0xb8bac1);
        center("" + Battle.aimAngle(u) + "°", 20, HUD_DIAL_Y + 23);
    }

    void dialNeedle(Battle.Unit u, int angle, int color, int radius) {
        int x = 20 + u.face * Battle.cos(angle) * radius / 1024,
                y = HUD_DIAL_Y + 20 - Battle.sin(angle) * radius / 1024;
        line(20, HUD_DIAL_Y + 20, x, y, color);
        line(20, HUD_DIAL_Y + 19, x, y - 1, color);
    }

    void drawPowerRuler(Battle.Unit u) {
        img(hudPowerFrame, 40, 222);
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.clipRect(ox + 55 * s, oy + 229 * s, 151 * s, 6 * s);
        if (u.lastPower >= 0)
            nativeFill(hudPowerLast, 55, 229, 151, 6, u.lastPower, 100);
        if (isLocalTurn() && (game.charging || game.busy()))
            nativeFill(hudPowerFill, 55, 229, 151, 6, u.power, 100);
        g.setClip(cx, cy, cw, ch);
        img(hudPowerTicks, 55, 225);
        for (int mark = 0; mark <= 100; mark += 5) {
            int x = 55 + 151 * mark / 100;
            if (mark > 0 && mark % 20 == 0)
                center("" + mark, Math.min(199, x), 215);
        }
        g.setColor(0xed3f2c);
        g.fillTriangle(ox + 51 * s, oy + 221 * s, ox + 59 * s, oy + 221 * s, ox + 55 * s, oy + 225 * s);
        if (isLocalTurn() && (game.charging || game.busy())) {
            int pointer = 55 + 151 * Battle.clamp(u.power, 0, 100) / 100;
            line(pointer, 225, pointer, 234, 0x40e8ff);
            g.setColor(0x40e8ff);
            g.fillTriangle(ox + (pointer - 4) * s, oy + 218 * s, ox + (pointer + 4) * s, oy + 218 * s, ox + pointer * s,
                    oy + 225 * s);
            center("" + u.power, Math.max(62, Math.min(198, pointer)), 204);
        }
    }

    void nativeFill(Image art, int x, int y, int w, int h, int value, int maximum) {
        if (art == null || maximum <= 0 || value <= 0)
            return;
        int width = w * Battle.clamp(value, 0, maximum) / maximum;
        if (width > 0)
            part(art, 0, 0, width, h, x, y, false);
    }

    void drawTools() {
        if (!battleControlsVisible())
            return;
        if (wideLayout != null) {
            int previousY = oy;
            boolean previousDirect = wideLayout.direct;
            oy = 0;
            wideLayout.direct = true;
            drawSelectionGlow(49 + propSelection * 26, 124, 26, 26);
            wideLayout.direct = previousDirect;
            oy = previousY;
            return;
        }
        drawSelectionGlow(292, 48 + propSelection * 27, 28, 28);
    }

    void drawSelectionGlow(int x, int y, int w, int h) {
        drawSelectionGlowPhase(x, y, w, h, frame / 5 % 4);
    }

    void drawItemSelection(int x, int y, int w, int h, boolean inspecting) {
        int t = (int) (System.currentTimeMillis() / 180 % 6);
        drawSelectionGlowPhase(x, y, w, h, inspecting ? (t < 4 ? t : 6 - t) : 0);
    }

    void drawSelectionGlowPhase(int x, int y, int w, int h, int phase) {
        if (hudSelectGlow == null)
            try {
                hudSelectGlow = load("hud-select-glow");
            } catch (Exception ignored) {
                return;
            }
        boolean nativeDecoration = wideLayout != null && wideLayout.ui();
        if (nativeDecoration) {
            int oldY = y;
            y = wideLayout.y(x,y);
            h = wideLayout.height(oldY,h);
            if (mode == 6 && oldY >= 87 && oldY < 210 && h >= 28) h = 32;
            wideLayout.world = true;
        }
        int frameX = phase * 28, corner = 6;
        part(hudSelectGlow, frameX, 0, corner, corner, x, y, false);
        part(hudSelectGlow, frameX + 22, 0, corner, corner, x + w - corner, y, false);
        part(hudSelectGlow, frameX, 22, corner, corner, x, y + h - corner, false);
        part(hudSelectGlow, frameX + 22, 22, corner, corner, x + w - corner, y + h - corner, false);
        for (int dx = corner; dx < w - corner; dx += 16) {
            int width = Math.min(16, w - corner - dx);
            part(hudSelectGlow, frameX + corner, 0, width, corner, x + dx, y, false);
            part(hudSelectGlow, frameX + corner, 22, width, corner, x + dx, y + h - corner, false);
        }
        for (int dy = corner; dy < h - corner; dy += 16) {
            int height = Math.min(16, h - corner - dy);
            part(hudSelectGlow, frameX, corner, corner, height, x, y + dy, false);
            part(hudSelectGlow, frameX + 22, corner, corner, height, x + w - corner, y + dy, false);
        }
        if (nativeDecoration) wideLayout.world = false;
    }

    void enterBuffs() {
        if (!isLocalTurn() || !game.input())
            return;
        mode = 3;
        propSelection = Battle.clamp(propSelection, 0, 4);
        held = fireKey = 0;
        pressTouch = -1;
        game.charging = false;
    }

    void exitBuffs() {
        mode = 1;
        held = fireKey = 0;
        pressTouch = -1;
        game.charging = false;
    }

    void drawHelp() {
        panel(11, 27, 298, 183);
        center("HƯỚNG DẪN", 160, 36);
        String[] lines = { keyBindings.name(52) + " / " + keyBindings.name(54) + ": di chuyển",
                keyBindings.name(50) + " / " + keyBindings.name(56) + ": chỉnh góc",
                "Giữ " + keyBindings.name(32) + ": lấy lực", "Thả phím để bắn; đồng hồ dừng",
                keyBindings.name('q') + " +2, " + keyBindings.name('w') + " x3, " + keyBindings.name('e') + " +50%",
                keyBindings.name('r') + " hồi HP, " + keyBindings.name('t') + " bay, " + keyBindings.name('b') + " POW",
                keyBindings.name('z') + " / " + keyBindings.name('x') + " / " + keyBindings.name('c') + ": đạo cụ",
                keyBindings.name('v') + ": bỏ lượt; " + keyBindings.name('f') + ": đổi vũ khí",
                "Quá lực: quay về 0 một lần rồi bỏ lượt" };
        for (int i = 0; i < lines.length; i++)
            text(lines[i], 26, 57 + i * 16);
    }

    void drawResult() {
        if (offlineTest) {
            all();
            rect(0, 0, 320, 240, 0x192b45);
            img(game.winner == 0 ? hudResultWin : game.winner == 1 ? hudResultLose : hudResultTie,
                    game.winner == 0 ? 65 : game.winner == 1 ? 101 : 125, 43);
            pcCenter("TEST BOT OFFLINE - Không tính thưởng", 160, 105);
            pcCenter("Shot gap: " + frameGap.shotPeak() + " ms", 160, 123);
            button("Chơi lại", 80, 150, 160, 25, true);
            button("Về đăng nhập", 80, 185, 160, 25, false);
            return;
        }
        if (net != null) {
            net.results.draw();
            return;
        }
        int winner = game.winner;
        if (onlineBattle() && winner < 2)
            winner = winner == net.myActor % 2 ? 0 : 1;
        if (winner == 0)
            img(hudResultWin, 65, 43);
        else if (winner == 1)
            img(hudResultLose, 101, 43);
        else
            img(hudResultTie, 125, 43);
        center(onlineBattle() ? "OK: phòng • Phím phải: phòng" : "OK: chơi lại • Phím phải: sảnh", 160, 179);
    }

    int feedbackTurn=-1;
    int sfxTurn=-1,sfxActor=-1,sfxAngle,sfxWalk,sfxSecond=-1,sfxProps,sfxShot,sfxDead;
    boolean sfxCharging,sfxInit;
    final boolean[] sfxFalling=new boolean[64],sfxLanding=new boolean[64];
    final int[] sfxAegisHits=new int[64];
    boolean sfxShieldBlock;
    final int[] npcSfxX=new int[64],npcSfxAttack=new int[64],npcSfxHP=new int[64],npcSfxKind=new int[64];
    int npcSfxLastPayload=-1,npcSfxState=-1;
    // NPC melee never increments shotSerial; grouped walking is not just active actor.
    void dungeonAudio(boolean first){
        if(game.dungeonStage<=0){npcSfxLastPayload=-1;return;}
        if(first){npcSfxLastPayload=-1;npcSfxState=game.tribalState;}
        boolean step=false,melee=false,damage=false,heal=false;
        int activeKind=game.units[game.active].npc;
        for(int i=0;i<game.unitCount&&i<npcSfxX.length;i++){
            Battle.Unit a=game.units[i];boolean same=!first&&npcSfxKind[i]==a.npc&&npcSfxHP[i]>0;
            if(same&&a.npc>0&&a.hp>0){
                if(a.x!=npcSfxX[i]&&Math.abs(a.x-npcSfxX[i])<=8&&a.walk>0)step=true;
                if(DungeonSound.melee(a.npc)&&a.attackTicks>npcSfxAttack[i])melee=true;
                if(a.hp>npcSfxHP[i])heal=true;
            }
            if(same&&a.npc==0&&a.hp<npcSfxHP[i])damage=true;
            npcSfxX[i]=a.x;npcSfxAttack[i]=a.attackTicks;npcSfxHP[i]=a.hp;npcSfxKind[i]=a.npc;
        }
        if(first)return;
        if(step)presentation.cue(44);
        if(melee)presentation.cue(DungeonSound.MELEE_START);
        // Ant contact attacks have no Blast/hitSerial. Other NPC impacts use the normal serial.
        if(damage&&DungeonSound.melee(activeKind)&&game.hitSerial==hitSound)presentation.cue(DungeonSound.MELEE_HIT);
        if(heal||game.tribalState!=npcSfxState&&(game.tribalState==TribalRules.SUMMON||game.tribalState==TribalRules.TRANSFORM))presentation.cue(WeaponSound.PROP_ACTIVATE);
        npcSfxState=game.tribalState;
    }
    void soundBattleEvents(){
        sfxShieldBlock=false;
        if((mode!=1&&mode!=3)||game.unitCount<=0||game.active<0||game.active>=game.unitCount)return;
        Battle.Unit u=game.units[game.active];
        int sec=(game.countdown+29)/30,dead=0;
        if(!game.over&&sec>3)presentation.ui.countdown(2,sec);
        if(!game.over&&sec>0&&sec<=3&&sec!=sfxSecond)presentation.cue(67);
        for(int i=0;i<game.unitCount&&i<31;i++)if(game.units[i].dead||game.units[i].hp<=0)dead|=1<<i;
        boolean first=!sfxInit;
        boolean fresh=first||sfxTurn!=game.turn||sfxActor!=game.active;
        if(first){sfxInit=true;sfxShot=game.shotSerial;hitSound=game.hitSerial;sfxDead=dead;for(int i=0;i<sfxFalling.length;i++){sfxFalling[i]=sfxLanding[i]=false;sfxAegisHits[i]=i<game.unitCount?game.units[i].aegisHits:0;}}
        dungeonAudio(first);
        if(fresh){if(sfxCharging)presentation.sound.endCharge();sfxTurn=game.turn;sfxActor=game.active;sfxAngle=u.angle;sfxWalk=u.walk;sfxProps=game.usedPropCount;sfxSecond=sec;sfxCharging=false;
            // Holy's second heal is a support cue, only on the new recipient turn.
            if(!first&&u.lastBuff==AngelRules.HOLY_TICK_FX&&u.flashTicks>0&&u.propHeal>0)presentation.cue(WeaponSound.SUPPORT_IMPACT);
        }
        else{
            if(isLocalTurn()&&u.angle!=sfxAngle&&game.input())presentation.cue(6);
            // Original SelfPlayerWalkAction/PlayerWalkAction uses Sound044.
            // walk increments only after a successful step (also synced online).
            if(u.npc==0&&u.walk>sfxWalk&&!game.over&&!u.dead&&u.hp>0)presentation.cue(44);
            // Flash GameLiving.doUseItemAnimation uses Sound039 for accepted props.
            for(int n=sfxProps;n<game.usedPropCount;n++)presentation.cue(WeaponSound.PROP_ACTIVATE);
            // Sound014 follows each visible second, shared by both teams.
        }
        if(!game.over&&isLocalTurn()&&game.charging&&!sfxCharging)presentation.cue(20);
        if(sfxCharging&&!game.charging)presentation.sound.endCharge();
        if(game.shotSerial>sfxShot){
            presentation.sound.endCharge();
            // Newest projectile, not the current player's equipped weapon: online
            // snapshots and extra shots may contain projectiles from earlier volleys.
            Battle.Ball newest=null;
            for(int i=0;i<game.ballCount;i++){Battle.Ball b=game.balls[i];if(b!=null&&(newest==null||b.age<newest.age))newest=b;}
            if(newest!=null){
                if(game.dungeonStage>0&&DungeonSound.reserved(newest.weapon)){
                    npcSfxLastPayload=newest.weapon;
                    int npc=newest.owner>=0&&newest.owner<game.unitCount?game.units[newest.owner].npc:0;
                    presentation.cue(DungeonSound.launch(newest.weapon,npc));
                }else{npcSfxLastPayload=-1;int petCue=PetFullProjectileData.index(newest.petSkill);presentation.cue(petCue>=0?PetFullProjectileData.SHOOT[petCue]:WeaponSound.shot(newest.fly,newest.freeze,newest.angel,newest.nuclear,newest.weapon,newest.powered));}
            }else{
                if(game.dungeonStage>0&&u.npc==3){npcSfxLastPayload=AntCaveRules.QUEEN_ARROW;presentation.cue(DungeonSound.launch(npcSfxLastPayload,u.npc));}
                else if(game.dungeonStage==0||u.npc==0){npcSfxLastPayload=-1;presentation.cue(WeaponSound.shot(game.fly,game.freezeShot,game.angelShot,game.nuclearShot,u.weapon,game.pow));}
            }
        }
        if((dead&~sfxDead)!=0)presentation.cue(42);
        for(int i=0;i<game.unitCount&&i<sfxFalling.length;i++){
            Battle.Unit a=game.units[i];boolean falling=a.vy>2&&!a.dead&&a.hp>0;
            // Aegis consumes a charge on a real block, not on a visual frame.
            if(!first&&a.aegisHits<sfxAegisHits[i]&&a.aegisTicks>0)sfxShieldBlock=true;
            sfxAegisHits[i]=a.aegisHits;
            if(a.landingTicks>0&&!sfxLanding[i])presentation.cue(WeaponSound.PLANE_LAND);
            sfxLanding[i]=a.landingTicks>0;
            if(sfxFalling[i]&&!falling&&!a.dead&&a.hp>0&&a.landingTicks==0)presentation.cue(78);
            sfxFalling[i]=falling;
        }
        sfxAngle=u.angle;sfxWalk=u.walk;sfxProps=game.usedPropCount;sfxSecond=sec;sfxCharging=isLocalTurn()&&game.charging;sfxShot=Math.max(sfxShot,game.shotSerial);sfxDead=dead;
    }
    void battleFeedback(){
        if(mode!=1&&mode!=3)return;
        hitReactions.observe(System.currentTimeMillis());
        soundBattleEvents();
        petBattle.tick();
        if(mode==1&&!game.over&&(!onlineBattle()||net.phase==1)&&game.turn!=feedbackTurn){
            feedbackTurn=game.turn;
            if(isLocalTurn())presentation.feedback(1);else presentation.cue(38);
        }
        if(game.hitSerial>hitSound){
            hitSound=game.hitSerial;
            Battle.Blast newest=null;
            for(int i=0;i<game.blastCount;i++){Battle.Blast b=game.blasts[i];if(b!=null&&!PetCombat.beatMarker(b)&&(newest==null||b.time<newest.time||b.time==newest.time&&b.powered&&!newest.powered))newest=b;}
            boolean powered=newest!=null&&newest.powered;
            // A single cue per observed impact update avoids three simultaneous
            // decoders on legacy Nokia when a triple volley hits at once.
            int cue=newest==null?(sfxShieldBlock?WeaponSound.AEGIS_BLOCK:3):WeaponSound.hit(newest.freeze,newest.angel,newest.nuclear,sfxShieldBlock,newest.weapon,powered);
            if(newest!=null&&newest.petSkill>0){int petCue=PetFullProjectileData.index(newest.petSkill);if(petCue>=0)cue=PetFullProjectileData.SOUND[petCue];}
            if(game.dungeonStage>0&&!sfxShieldBlock){
                if(newest!=null&&DungeonSound.reserved(newest.weapon))cue=newest.weapon==TribalRules.SPEAR_SHOT&&newest.radius<=1?DungeonSound.MELEE_HIT:DungeonSound.impact(newest.weapon);
                // Queen arrows render as weapon 9 in Blast (including network snapshots).
                else if(newest!=null&&newest.weapon==9&&npcSfxLastPayload==AntCaveRules.QUEEN_ARROW)cue=DungeonSound.impact(AntCaveRules.QUEEN_ARROW);
                else if(newest==null&&game.units[game.active].npc>0)cue=DungeonSound.MELEE_HIT;
            }
            if(cue==3||cue==4)presentation.feedback(cue);
            else{if(mode==1||mode==3)presentation.vibrate(powered?450:140);presentation.cue(cue);}
        }
    }

    void syncTurnNotice() {
        if (mode != 1 || onlineBattle() && net.phase != 1)
            return;
        if (game.turn == lastTurn)
            return;
        lastTurn = game.turn;
        if (isLocalTurn() && !game.over)
            message("Đến lượt bạn!");
        else if (toast.equals("Đến lượt bạn!")) {
            toast = "";
            toastTicks = 0;
        }
    }

    Image noticeSource, noticePanel, noticeFont;
    int noticeW, noticeH, noticeCount;
    final String[] noticeRows = new String[5];
    String noticeText;

    void drawBattleNotice() {
        // HF35: restore the original sliding turn banner.
        if (mode == 1 && "Đến lượt bạn!".equals(toast) && hudYourTurn != null) {
            all();
            img(hudYourTurn, turnNoticeX(), 88);
            return;
        }
        if (noticeSource == null) {
            noticeSource = combatRoomArt("notice754-bg");
            noticeFont = army.image(ArmyFont.SMALL, ArmyFont.YELLOW);
        }
        String value = toast == null ? "" : toast;
        if (!value.equals(noticeText) || noticePanel == null) {
            noticeText = value;
            String rest = value;
            int count = 0, w = 0;
            while (rest.length() > 0 && count < noticeRows.length) {
                int end = rest.length();
                while (end > 1 && pcWidth(rest.substring(0, end)) > 280)
                    end--;
                if (end < rest.length()) {
                    int space = rest.lastIndexOf(' ', end);
                    if (space > 0)
                        end = space;
                }
                noticeRows[count] = rest.substring(0, end);
                w = Math.max(w, pcWidth(noticeRows[count++]));
                rest = rest.substring(end).trim();
            }
            noticeCount = count;
            for (int i = count; i < noticeRows.length; i++)
                noticeRows[i] = null;
            w = Math.max(110, w + 18);
            int h = count * 12 + 10;
            if (noticePanel == null || noticeW != w || noticeH != h) {
                noticeW = w;
                noticeH = h;
                noticePanel = NativeUi.fit(noticeSource, w * s, h * s, 4 * s);
            }
        }
        int noticeY = 63; // HF32: original notice position
        img(noticePanel, (320 - noticeW) / 2, noticeY);
        for (int i = 0; i < noticeCount; i++)
            tooltip.colored(noticeRows[i], 160 - pcWidth(noticeRows[i]) / 2, noticeY + 5 + i * 12, noticeFont);
    }

    void message(String value) {
        toast = value == null ? "" : value;
        toastTicks = 55;
    }

    int action(int key) {
        try {
            return getGameAction(key);
        } catch (Exception ignored) {
            return 0;
        }
    }

    int direction(int key) {
        int a = action(key);
        if (a == LEFT || key == KEY_NUM4)
            return 1;
        if (a == RIGHT || key == KEY_NUM6)
            return 2;
        if (a == UP || key == KEY_NUM2)
            return 4;
        if (a == DOWN || key == KEY_NUM8)
            return 8;
        return 0;
    }

    boolean fire(int key) {
        return key == 32 || key == 13 || key == 10 || key == KEY_NUM5 || action(key) == FIRE;
    }

    boolean nokiaQwerty() {
        String platform = System.getProperty("microedition.platform");
        if (platform == null)
            return false;
        platform = platform.toUpperCase();
        return platform.indexOf("E72") >= 0 || platform.indexOf("E71") >= 0 || platform.indexOf("E63") >= 0
                || platform.indexOf("E6-") >= 0;
    }

    // int buffKey(int key) {
    // if (key == '1' && nokiaQwerty())
    // return 1;
    // int lower = key >= 65 && key <= 90 ? key + 32 : key;
    // return lower == 'q' ? 0
    // : lower == 'w' ? 1 : lower == 'e' ? 2 : lower == 'r' ? 3 : lower == 't' ? 4 :
    // lower == 'b' ? 5 : -1;
    // }
    int buffKey(int key) {
        if (key == '1' && nokiaQwerty())
            return 1;

        // Nokia đang dùng bàn phím tiếng Việt
        if (key == 'ư' || key == 'Ư') {
            return 1; // Tương đương phím W
        }

        int lower = key >= 'A' && key <= 'Z' ? key + 32 : key;

        return lower == 'q' ? 0
                : lower == 'w' ? 1 : lower == 'e' ? 2 : lower == 'r' ? 3 : lower == 't' ? 4 : lower == 'b' ? 5 : -1;
    }

    int cameraApproach(int from, int to) {
        int diff = to - from;
        if (diff == 0)
            return from;
        int step = Math.max(1, Math.min(12, Math.abs(diff) / 5));
        return from + (diff < 0 ? -step : step);
    }

    // Only the direction pulse is sent to async simulation, not the physical hold.
    void clearAimInput() {
        aimKeys.reset();
        held &= ~12;
    }

    void syncAimInput() {
        if (aimTurn != game.turn || aimActor != game.active) {
            clearAimInput();
            aimTurn = game.turn;
            aimActor = game.active;
        }
        if (mode != 1 || freeCamera || popup.opened || presentation.settings || keyBindings.opened
                || quests.lab.itemsOpen || emotions.opened || typing.active() || net.chat.opened
                || net.chat.roomSpeech.modal() || !battleControlsVisible())
            clearAimInput();
    }

    int preparedActor=-1, preparedFace, preparedAngle;
    void prepareWaitingAim(int dir) {
        int actor=playerActor();
        if(mode!=1 || freeCamera || actor<0 || actor>=game.unitCount || game.units[actor].hp<=0) return;
        Battle.Unit u=game.units[actor];
        if(preparedActor!=actor){preparedActor=actor;preparedFace=u.face;preparedAngle=u.angle;}
        if(dir==1 || dir==2) preparedFace=dir==1?-1:1;
        else if(dir==4 || dir==8) preparedAngle=Battle.clamp(preparedAngle+(dir==4?1:-1),Battle.minLocalAngle(u),Battle.maxLocalAngle(u));
        if(!onlineBattle()){u.face=preparedFace;u.angle=preparedAngle;game.refreshAim(u);}
    }
    void applyWaitingAim(){
        if(preparedActor<0 || !battleControlsVisible() || preparedActor!=game.active)return;
        Battle.Unit u=game.units[preparedActor];
        if(!onlineBattle()){u.face=preparedFace;u.angle=preparedAngle;game.refreshAim(u);preparedActor=-1;}
    }

    void holdBattleDirection(int dir) {
        if(mode==1 && !isLocalTurn() && !freeCamera){prepareWaitingAim(dir);return;}
        syncAimInput();
        if ((dir & 12) != 0) {
            if (!battleControlsVisible() || freeCamera || mode != 1) return;
            if ((held & dir) == 0 && (!onlineBattle() || net.asyncTurns))
                aimKeys.press(dir, System.currentTimeMillis());
            held = (held & 3) | dir;
        } else held |= dir;
    }

    int aimFrameMask(long now) {
        syncAimInput();
        if(onlineBattle() && preparedActor==game.active && battleControlsVisible()){
            Battle.Unit u=game.units[preparedActor];
            int target=Battle.clamp(preparedAngle,Battle.minLocalAngle(u),Battle.maxLocalAngle(u));
            if(u.face!=preparedFace)return preparedFace<0?1:2;
            if(u.angle!=target)return u.angle<target?4:8;
            preparedActor=-1;
        }
        return (held & 3) | aimKeys.peek(held, now);
    }

    boolean miniMapHit(int x, int y) {
        return x >= 249 && x < 319 && y >= 9 && y < 43;
    }

    boolean miniMapAvailable() {
        return mode == 1 && battleControlsVisible() && !game.charging && fireKey == 0 && pressTouch != 1
                && !popup.opened && !presentation.settings && !keyBindings.opened && !typing.active()
                && !emotions.opened && !quests.lab.itemsOpen
                && !quests.practice.lockBattle() && !quests.guide.opened && !quests.opened
                && !quests.guide.tour.locked() && !net.chat.opened && !net.chat.roomSpeech.modal();
    }

    void moveMiniMap(int x, int y) {
        int mx = Battle.clamp(x - 249, 0, 69), my = Battle.clamp(y - 9, 0, 33);
        cameraX = Battle.clamp(mx * Battle.W / 69 - 160, 0, Battle.W - 320);
        cameraY = Battle.clamp(my * Battle.H / 33 - viewHeight() / 2, 0, Math.max(0, Battle.H - viewHeight()));
    }

    void startMiniMap(int x, int y) {
        if (!miniMapAvailable()) return;
        clearAimInput();
        if (cameraTurn != game.turn || cameraActor != game.active) followCamera();
        miniDragWasFree = freeCamera;
        miniDragTurn = game.turn;
        miniDragActor = game.active;
        freeCamera = true;
        miniMapReturning = cameraReturning = false;
        cameraHeld = held = 0;
        pressTouch = 4;
        moveMiniMap(x, y);
        repaint();
    }

    void endMiniMap(boolean returnToPlayer) {
        if (pressTouch != 4) return;
        pressTouch = -1;
        cameraHeld = 0;
        if (returnToPlayer && miniDragTurn == game.turn && miniDragActor == game.active && battleControlsVisible()) {
            freeCamera = miniDragWasFree;
            miniMapReturning = cameraReturning = !freeCamera;
            if (!freeCamera) cameraOnPlayer = true;
        } else miniMapReturning = freeCamera = cameraReturning = false;
        miniDragTurn = miniDragActor = -1;
    }

    void toggleCamera() {
        if (game.charging && isLocalTurn()) {
            message("Thả phím bắn trước khi xem camera.");
            return;
        }
        if (pressTouch == 4) { endMiniMap(true); return; }
        clearAimInput();
        miniMapReturning = false;
        freeCamera = !freeCamera;
        cameraHeld = held = fireKey = 0;
        cameraReturning = !freeCamera;
        if (!freeCamera)
            cameraOnPlayer = true;
        message(freeCamera ? "4 hướng: xem bản đồ • " + keyBindings.name(-6) + ": về NV" : "Đã trở về nhân vật");
    }

    private int offlineCheatCode, offlineCheatMode=-1;
    private long offlineCheatAt;
    private boolean offlineCheatKey(int key) {
        if (onlineAccount() || (mode != 0 && mode != 1) || !cheatAllowed() || popup.opened || typing.active()
                || quests.guide.opened || quests.guide.tour.active() || quests.opened || offlineLobby.opened
                || offlineLobby.friendsOverlay || net.social.opened || net.chat.opened || ranking.opened || presentation.settings) {
            offlineCheatCode=0; return false;
        }
        long now=System.currentTimeMillis();
        if(now-offlineCheatAt>2500L||offlineCheatMode!=mode)offlineCheatCode=0;
        offlineCheatMode=mode;
        String code="37791";
        if(key==code.charAt(offlineCheatCode)) {
            offlineCheatAt=now;
            if(++offlineCheatCode==code.length()){offlineCheatCode=0;openCheats();}
            return true;
        }
        offlineCheatCode=key=='3'?1:0;offlineCheatAt=now;
        return offlineCheatCode!=0;
    }
    private int sliderHoldKey,sliderHoldDirection,sliderHoldTarget,sliderHoldTab,sliderHoldFocus;
    private long sliderHoldStarted,sliderHoldNext;
    void stopSliderHold(){sliderHoldTarget=0;}
    private int sliderTarget(){
        if(typing.active()||keyBindings.opened)return 0;
        if(popup.opened)return popup.action==QuestInventory.QUANTITY&&quests.gifts.quantityPicker.focus<2?1:0;
        return presentation.settings&&presentation.controls.isSlider()?2:0;
    }
    private boolean beginSliderHold(int key,int direction,long now){
        if(sliderHoldTarget!=0&&sliderHoldKey==key&&sliderTarget()==sliderHoldTarget)return false;
        stopSliderHold();
        int target=sliderTarget();
        if(target!=0&&(direction==1||direction==2)){
            sliderHoldKey=key;sliderHoldTarget=target;sliderHoldDirection=direction;
            sliderHoldTab=presentation.controls.tab;sliderHoldFocus=presentation.controls.focus;
            sliderHoldStarted=now;sliderHoldNext=now+350;
        }
        return true;
    }
    void tickSliderHold(long now){
        if(sliderHoldTarget==0)return;
        if(sliderTarget()!=sliderHoldTarget||sliderHoldTarget==2&&(sliderHoldTab!=presentation.controls.tab||sliderHoldFocus!=presentation.controls.focus)){stopSliderHold();return;}
        if(now<sliderHoldNext)return;
        long age=now-sliderHoldStarted;int sign=sliderHoldDirection==1?-1:1;
        if(sliderHoldTarget==1){
            GiftQuantityPicker picker=quests.gifts.quantityPicker;
            int step=age<1000?1:age<1800?2:age<2600?5:age<4000?Math.max(10,picker.max/1000):Math.max(20,picker.max/50);
            picker.adjust(sign*step);
        }else{
            SettingsPanel settings=presentation.controls;
            int step=age<1000?5:age<2000?10:20;
            settings.change(settings.value()+sign*step);
        }
        sliderHoldNext=now+(age<1000?130:age<2000?90:55);
    }

    protected synchronized void keyPressed(int key) {
        int mapped=keyBindings.map(key);
        if(!beginSliderHold(key,direction(mapped),System.currentTimeMillis()))return;
        boolean menu=mode!=1&&mode!=3||popup.opened||presentation.settings;
        boolean pageKey=mapped==32&&(mode==8&&!bag.visibilityOpen&&!jewels.view.opened||mode==18)&&!popup.opened&&!presentation.settings;
        boolean navigation=menu&&presentation.boot==2&&!typing.active()&&(direction(mapped)!=0||pageKey&&(mode==8&&(bag.pet.opened||!bag.tabFocused())||mode==18&&!forge.tabsFocused));
        boolean click=menu&&!typing.active()&&!navigation&&!pageKey&&(fire(mapped)||key==-6||key==-7);
        int surface=presentation.ui.surface();
        try{keyPressedBody(key);}finally{
            presentation.ui.inputFinished(click);
            if(navigation&&surface==presentation.ui.surface())presentation.ui.navigation();
        }
    }
    private void keyPressedBody(int key) {
        if (keyBindings.opened) {
            keyBindings.press(key);
            repaint();
            return;
        }
        if (presentation.boot < 2) {
            int mapped = keyBindings.map(key);
            presentation.key(mapped, direction(mapped), fire(mapped));
            repaint();
            return;
        }
        if(presentation.resultPrelude())return;
        if (net.soloSearching()) {
            int mapped = keyBindings.map(key);
            if (key == -7 || mapped == -7 || key == 27 || key == '0' || key == 'n' || key == 'N')
                net.cancelSolo();
            else if (key == 'h' || key == 'H' || mapped == 'h' || mapped == 'H')
                net.soloBot();
            return;
        }

        if (typing.key(key)) {
            repaint();
            return;
        }
        if (mode == 1 && !popup.opened && game.dungeonStage > 0 && (key == 'm' || key == 'M')) {
            conditions.toggle();
            repaint();
            return;
        }
        if (battleAchievements.opened) {
            battleAchievements.key(key);
            repaint();
            return;
        }
        if(offlineCheatKey(key))return;
        if(mode==1&&!popup.opened&&!presentation.settings&&!net.chat.opened&&pets.battleKey(key)){repaint();return;}
        int rawKey = key;
        if(mode==1&&(key=='k'||key=='K')&&!popup.opened&&!presentation.settings&&!net.chat.opened&&!quests.opened&&!quests.guide.opened&&!emotions.opened){clearAimInput();pets.keyboardSkills();repaint();return;}
        if (keyBindings.press(key))
            return;
        key = keyBindings.map(key);
        if(mode==0&&arena.opened&&!popup.opened){arena.key(key,direction(key),fire(key));repaint();return;}
        if(mode==0&&!popup.opened&&(key=='u'||key=='U')){arena.open();repaint();return;}
        if ((mode == 1 || mode == 3) && (rawKey == 'p' || rawKey == 'P')
                && !presentation.settings && !net.chat.opened && !net.chat.roomSpeech.modal()
                && !quests.guide.opened && !quests.opened && !emotions.opened) {
            if (popup.opened) {
                if (popup.action == 1 || popup.action == 70) popup.dismiss();
            } else {
                clearAimInput();
                held = cameraHeld = 0;
                if (!onlineBattle()) {
                    fireKey = 0;
                    pressTouch = -1;
                    game.charging = false;
                }
                popup.pause();
            }
            repaint();
            return;
        }
        if(presentation.settings){presentation.controls.key(key,direction(key),fire(key));repaint();return;}
        if (mode == 1 && powShotPending && rawKey != 13 && rawKey != 10)
            return;
        int dir = direction(key);
        boolean ok = fire(key);
        if(loadout.classicWide!=null&&loadout.classicWide.key(rawKey=='x'||rawKey=='X'?rawKey:key,dir,ok,!net.waiting.localRoom())){repaint();return;}
        if (popup.opened) {
            popup.key(key, dir, ok);
            return;
        }
        if (mode == 1 && (key == 'n' || key == 'N') && !quests.guide.opened && !quests.opened && !presentation.settings
                && !net.chat.opened && !emotions.opened) {
            popup.openRange(false);
            repaint();
            return;
        }
        if (quests.guide.opened && quests.guide.manualReplay) {
            if (key == 27) quests.guide.close();
            else quests.key(key, dir, ok);
            repaint();
            return;
        }
        if (key == -7 || key == '0' || key == 27) {
            if (quests.guide.opened && !quests.guide.preview && quests.features.feature >= 0) {
                quests.features.finish();
                quests.guide.close();
                return;
            }
            if (quests.guide.tour.onboardingPending()
                    && (quests.guide.opened || quests.guide.tour.active() || quests.practice.active)) {
                quests.guide.tour.skip();
                return;
            }
        }
        if (quests.lab.key(key, dir, ok))
            return;
        if (quests.guide.tour.key(key, ok))
            return;
        if (quests.practice.acceptTargetOK(ok))
            return;
        if (!quests.practice.allowedKey(key, dir, ok))
            return;
        if (onlineAccount() && (key == 'g' || key == 'G') && mode == 0 && cheatAllowed() && !quests.guide.tour.active()
                && !quests.guide.preview && quests.guide.opened && !quests.opened && !net.social.opened
                && !ranking.opened) {
            quests.guide.close();
            quests.awaiting = false;
            openCheats();
            return;
        }
        if (mode == 9) {
            if(fragmentCheats.opened){fragmentCheats.key(key,dir,ok);return;}
            if (key == -7) {
                mode = returnMode;
                return;
            }
            if (dir == 4)
                cheatSelection = (cheatSelection + cheatOptions() - 1) % cheatOptions();
            else if (dir == 8)
                cheatSelection = (cheatSelection + 1) % cheatOptions();
            else if (ok || key == -6)
                cheat();
            return;
        }
        if (quests.guide.opened || quests.opened || quests.practice.active && mode == 5) {
            quests.key(key, dir, ok);
            return;
        }
        if ((rawKey == 'c' || rawKey == 'C')
                && (mode == 0 || mode == 16 && net.logged && net.phase == 0 && !dungeon.picker && !dungeon.rewardsOpen
                        || mode == 10 || mode == 19 && !offlineDungeon.picker && !offlineDungeon.searching)
                && !net.inBattle && !net.chat.opened && !net.chat.roomSpeech.modal() && !net.social.opened
                && !ranking.opened && !presentation.settings && !offlineLobby.searching && !offlineLobby.chat
                && !offlineLobby.friendsOverlay && !net.create.opened && !net.soloSearching() && !net.matchQueued) {
            quests.openBoard();
            return;
        }
        if (offlineLobby.friendsOverlay) {
            offlineLobby.friendsKey(rawKey, dir, ok);
            return;
        }
        if (lobbyShortcuts(rawKey, key))
            return;
        if (mode == 0 && !onlineAccount() && offlineLobby.key(key, dir, ok))
            return;
        if (mode == 0 && offlineLobby.available() && !presentation.settings && !ranking.opened
                && (key == 'j' || key == 'J')) {
            offlineLobby.openChat();
            return;
        }
        if ((rawKey == 'c' || rawKey == 'C') && mode == 16 && !net.logged && !net.chat.opened && !net.social.opened
                && !ranking.opened && !presentation.settings) {
            typing.cancel();
            quests.openBoard();
            return;
        }
        if (quests.practice.active && mode == 1) {
            if ((key == 'f' || key == 'F') && game.active == 0 && game.input()) {
                int w = nextWeapon(game.units[game.active].weapon, 1);
                ItemRules.weapon(game.units[game.active], w);
                message(WEAPON_NAMES[w]);
                return;
            }
            if (key == '0') {
                quests.practice.leave();
                return;
            }
            if (key == '*' && quests.practice.lesson) {
                quests.key(key, dir, ok);
                return;
            }
        }
        if (mode == 16 && net.roomKind == 3 && net.roomId > 0 && dungeon.rewardsOpen && !net.social.opened) {
            dungeon.keyRewards(key, dir, ok);
            return;
        }
        if (onlineAccount() && (key == 'g' || key == 'G') && cheatAllowed() && mode != 9 && mode != 7 && mode != 14 && mode != 5
                && !presentation.settings && !net.social.opened && !ranking.opened && !net.chat.opened) {
            openCheats();
            return;
        }
        if (net.chat.opened && !presentation.settings && net.chat.key(net.chat.rawBinding(rawKey, key), dir, ok))
            return;
        if (roomKitContext() && loadout.groupKey(key, dir, ok, mode != 10))
            return;
        if (presentation.key(key, dir, ok))
            return;
        if (mode == 0 && net.social.opened) {
            net.social.key(key, dir, ok);
            return;
        }
        if (mode == 0 && ranking.opened) {
            ranking.key(key, dir, ok);
            return;
        }
        if (!onlineAccount() && !offlineTest && !quests.practice.active && !entry.offline && mode != 16) {
            net.loginForm(false);
            return;
        }
        if (net.chat.roomSpeech.key(net.chat.rawBinding(rawKey, key), dir, ok))
            return;
        if (net.chat.key(net.chat.rawBinding(rawKey, key), dir, ok))
            return;
        if (mode == 10 && (key == -6 || key == -7)) {
            if (key == -6)
                inviteBot();
            else {
                roomSelection = 5;
                roomActivate();
            }
            return;
        }
        if (mode == 16 && net.logged && net.roomId > 0 && net.roomKind != 3 && net.phase == 0 && !net.social.opened
                && !net.create.opened
                && (key == -6 || key == -7)) {
            if (key == -6)
                net.waiting.invite();
            else if (presentation.searching() && net.host)
                presentation.toggleSearch();
            else {
                roomSelection = 5;
                net.waiting.activate();
            }
            return;
        }
        if (key == -9 && (mode == 0 || mode == 10 || mode == 16)) {
            presentation.settings = true;
            return;
        }
        if (mode == 1 && emotions.opened) {
            emotions.key(key, dir, ok);
            return;
        }
        // HF31: @ is handled by RoomSpeech, the same picker as avatar chat.
        if ((mode == 1 || mode == 3) && key == -6) {
            mode = 1;
            toggleCamera();
            return;
        }
        if (mode == 1 && freeCamera && dir != 0) {
            cameraHeld |= dir;
            return;
        }
        if (mode == 1 || mode == 3) {
            int lowerItem = key >= 65 && key <= 90 ? key + 32 : key;
            if (lowerItem == 'z' || lowerItem == 'x' || lowerItem == 'c') {
                loadout.use(lowerItem == 'z' ? 0 : lowerItem == 'x' ? 1 : 2);
                return;
            }
            int prop = buffKey(key);
            if (prop >= 0) {
                if (freeCamera) {
                    message(keyBindings.name(-6) + ": trở về nhân vật để dùng đạo cụ.");
                    return;
                }
                if (!isLocalTurn()) {
                    message("Đến lượt bạn mới sử dụng được");
                    return;
                }
                if (mode == 3)
                    exitBuffs();
                useProp(prop);
                return;
            }
            if (freeCamera && key != -7 && key != '0')
                return;
        }
        if (mode == 0 && (rawKey == 'a' || rawKey == 'A' || key == 'a' || key == 'A')) {
            battleAchievements.open();
            return;
        }
        if (mode == 19) {
            offlineDungeon.key(key, dir, ok);
            return;
        }
        if (mode == 18) {
            forge.key(key, dir, ok);
            return;
        }
        if (mode == 17) {
            maps.key(key, dir, ok);
            return;
        }
        if (mode == 16) {
            net.key(key, dir, ok);
            return;
        }
        if (onlineBattle() && (mode == 1 || mode == 3 || mode == 5 || mode == 2)) {
            if (mode == 5) {
                net.results.key(key, dir, ok);
                return;
            }
            if (key == -7 || key == '0') {
                held = 0;
                popup.pause();
                return;
            }
            if (mode == 5)
                return;
            if (!isLocalTurn()) {
                if(dir!=0){prepareWaitingAim(dir);return;}
                message("Đến lượt bạn mới sử dụng được");
                return;
            }
            if (dir != 0) {
                if (isLocalTurn())
                    holdBattleDirection(dir);
                return;
            }
            if (key == 'b' || key == 'B') {
                net.command(3, 5);
                return;
            }
            if (key == 'v' || key == 'V') {
                net.command(4, 0);
                return;
            }
            if (key == 'f' || key == 'F') {
                int w = game.units[game.active].weapon;
                do {
                    w = nextWeapon(w, 1);
                } while ((owned & (1 << w)) == 0);
                net.command(5, w);
                return;
            }
            if (ok && isLocalTurn() && fireKey == 0) {
                fireKey = key;
                net.command(1, 0);
            }
            return;
        }
        if (onlineAccount() && (key == 'g' || key == 'G') && mode != 7 && mode != 9) {
            openCheats();
            return;
        }
        if (mode == 8) {
            bag.key(key, dir, ok);
            return;
        }

        if (mode == 7) {
            if (key == 'n' || key == 'N') {
                editName();
                return;
            }
            if (dir == 1 || dir == 2)
                gender = 1 - gender;
            else if (dir == 4)
                createFocus = onlineAccount() ? 2 - createFocus : (createFocus + 2) % 3;
            else if (dir == 8)
                createFocus = onlineAccount() ? 2 - createFocus : (createFocus + 1) % 3;
            else if (ok || key == -6) {
                if (createFocus == 0)
                    createFocus = onlineAccount() ? 2 : 1;
                else if (createFocus == 1)
                    editName();
                else
                    enterCharacter();
            }
            return;
        }
        if (mode == 14) {
            presentation.prepareMap(map);
            if (!onlineBattle() && !offlineTest && !quests.practice.active
                    && (key == '0' || key == -7)) {
                popup.pausedOffline = true;
                popup.open("Thoát trận", "Bạn muốn rời trận đang tải?", new String[] { "Ở lại", "Thoát trận" }, 3);
                return;
            }
            if (ok && canFinishLoading()) {
                mode = 1;
                releaseLoadingArt();
                vip.retryPackedWingsAfterLoading();
                toast = "Đến lượt bạn!";
                toastTicks = 55;
            }
            return;
        }
        if (mode == 12) {
            if (key == -7) {
                mode = 10;
                return;
            }
            if (dir == 1)
                mapCursor = (mapCursor + 3) % 4;
            else if (dir == 2)
                mapCursor = (mapCursor + 1) % 4;
            else if (dir == 4 || dir == 8)
                mapCursor = (mapCursor + 2) % 4;
            else if (ok || key == -6)
                confirmRoomMap();
            return;
        }
        if (mode == 15) {
            if (net.social.offlineInvite) {
                net.social.popupKey(key, dir, ok);
                return;
            }
            if (key == -7) {
                mode = 10;
                return;
            }
            if (dir == 4 || dir == 1)
                botChoice = (botChoice + BotRoster.COUNT - 1) % BotRoster.COUNT;
            else if (dir == 8 || dir == 2)
                botChoice = (botChoice + 1) % BotRoster.COUNT;
            else if (ok || key == -6)
                chooseRoomBot();
            return;
        }
        if (mode == 13) {
            if (ok || key == -7 || key == -6)
                mode = 10;
            return;
        }
        if (mode == 10) {
            if (key == -7) {
                if (onlineAccount())
                    net.open();
                else
                    openLobby();
                return;
            }
            if (key == 32) {
                toggleRoomControl();
                return;
            }
            if (dir != 0)
                loadout.move(dir, false);
            else if (ok || key == -6)
                roomActivate();
            return;
        }
        if (mode == 11) {
            if (ok || key == -7 || key == -6)
                mode = infoReturnMode;
            return;
        }
        if (mode == 0) {
            if (key == -7) {
                popup.confirmQuit();
                return;
            }
            if (dir != 0)
                moveLobby(dir);
            else if (ok || key == -6)
                activateLobby();
            return;
        }
        if (mode == 6) {
            shop.key(key, dir, ok);
            return;
        }
        if (mode == 4) {
            mode = 1;
            return;
        }
        if (mode == 5) {
            if (offlineTest) {
                if (key == -7 || key == '0')
                    openLobby();
                else if (ok || key == -6)
                    startOfflineTest();
                return;
            }
            net.results.key(key, dir, ok);
            return;
        }
        if ((mode == 1 || mode == 3) && (key == 'b' || key == 'B')) {
            if (mode == 3)
                exitBuffs();
            useProp(5);
            return;
        }
        if (mode == 3) {
            if (key == -7) {
                exitBuffs();
                return;
            }
            if (dir == 4)
                propSelection = (propSelection + 4) % 5;
            else if (dir == 8)
                propSelection = (propSelection + 1) % 5;
            else if (ok)
                useProp(HUD_PROPS[propSelection]);
            return;
        }
        if (key == -7 || key == '0') {
            held = 0;
            game.charging = false;
            popup.pause();
            return;
        }
        if (key == -6) {
            toggleCamera();
            return;
        }
        if (dir != 0) {
            holdBattleDirection(dir);
            return;
        }
        if (ok) {
            if (fireKey == 0) {
                fireKey = key;
                game.charge();
            }
            return;
        }
        int lower = key >= 65 && key <= 90 ? key + 32 : key;
        if (lower == 'v')
            game.pass();
        else if (lower == 'f' && game.input()) {
            int next = game.units[game.active].weapon;
            do {
                next = nextWeapon(next, 1);
            } while ((owned & (1 << next)) == 0);
            try {
                combatWeapons.prepare(1 << next);
            } catch (IOException e) {
                message(e.getMessage());
                return;
            }
            ItemRules.weapon(game.units[game.active], next);
            equipped = next;
            saveSettings();
            message(WEAPON_NAMES[next]);
        }
    }

    void syncBotPow() {
        if (game.botPowQueued && !powShotPending) {
            startPowCutin();
            if (powCutinTicks > 0)
                powShotPending = true;
            else
                game.releaseBotPow();
        }
    }

    void tickPowSequence() {
        if (!powShotPending)
            return;
        if (powCutinTicks > 0)
            powCutinTicks--;
        if (powCutinTicks == 0) {
            powShotPending = false;
            powCutin = null;
            resetPowWorld();
            if (!isLocalTurn())
                game.releaseBotPow();
            else
                game.fire();
        }
    }

    void releaseShot() {
        if (onlineBattle()) {
            net.command(2, 0);
            return;
        }
        if (powShotPending)
            return;
        if (isLocalTurn() && game.pow && game.input()) {
            game.charging = false;
            held = fireKey = 0;
            startPowCutin();
            if (powCutinTicks > 0) {
                powShotPending = true;
                return;
            }
        }
        game.fire();
    }

    protected synchronized void keyReleased(int key) {
        if(sliderHoldKey==key)stopSliderHold();
        if (keyBindings.release(key)) return;
        if (presentation.boot < 2)
            return;
        if (keyBindings.capture >= 0)
            return;
        key = keyBindings.map(key);
        aimKeys.release(direction(key));
        if (freeCamera) {
            cameraHeld &= ~direction(key);
            if (mode == 1)
                return;
        }
        if (onlineBattle()) {
            held &= ~direction(key);
            if (key == fireKey) {
                fireKey = 0;
                net.command(2, 0);
            }
            return;
        }
        if ((mode == 1 || mode == 3) && buffKey(key) >= 0)
            return;
        held &= ~direction(key);
        if (key == fireKey) {
            fireKey = 0;
            if (mode == 1 && game.charging)
                releaseShot();
            else
                game.charging = false;
        }
    }

    protected synchronized void keyRepeated(int key) {
        if(sliderHoldTarget!=0&&sliderHoldKey==key)return;
        if (keyBindings.opened) {
            if (keyBindings.capture < 0 && direction(keyBindings.map(key)) != 0) keyPressed(key);
            return;
        }
        if (presentation.boot < 2)
            return;
        if (typing.active()) {
            if (key == 8 || key == -8 || key == 127)
                keyPressed(key);
            return;
        }
        if ((battleAchievements.opened || mode == 17 || mode == 16 && net.social.opened
                || mode == 0 && net.social.opened
                || net.chat.opened && net.chat.lobby())
                && direction(keyBindings.map(key)) != 0) {
            keyPressed(key);
            return;
        }
        if (mode == 3 && !(key >= '1' && key <= '5')
                && (direction(keyBindings.map(key)) == 4 || direction(keyBindings.map(key)) == 8))
            keyPressed(key);
    }

    void useProp(int id) {
        if (quests.lab.active)
            quests.lab.refill();
        if (BattleProps.propBlocked(game,id)) {
            message(BattleProps.ANGEL_ONLY);
            return;
        }
        if (id == 5 && (game.pow || game.units[game.active].rage < 100)) {
            message(game.pow ? "POW đã kích hoạt" : "POW chưa đầy");
            return;
        }
        if (id == 4 && game.units[game.active].flyCooldown > 0) {
            message("Kỹ năng còn cần " + Math.min(2, game.units[game.active].flyCooldown) + " TURN mới sử dụng được");
            return;
        }
        if (game.units[game.active].energy < Battle.propCost(id)) {
            message("Không đủ thể lực để sử dụng");
            return;
        }
        if (onlineBattle()) {
            net.command(3, id);
            return;
        }
        if (isLocalTurn() && game.prop(id)) {
            if (id < 5) {
                propSelection = id;
                buffFlash = 45;
            }
            if (id == 5 && !game.pow) {
                powCutinTicks = 0;
                powCutin = null;
            }
            message(PROPS[id]);
        } else {
            message(id == 3 ? "Không thể hồi máu: HP đầy hoặc hết lượt hồi" : "Đạo cụ chưa thể sử dụng lúc này");
        }
    }

    // Lobby-only shortcuts: Toolbar keys are contextual; battle bindings are
    // unchanged.
    boolean lobbyShortcuts(int raw, int key) {
        if (presentation.boot != 2 || presentation.settings || net.inBattle || net.social.opened || net.create.opened
                || net.chat.opened || ranking.opened || offlineLobby.chat || offlineLobby.friendsOverlay
                || offlineLobby.searching || offlineDungeon.searching || net.soloSearching() || net.wake.waiting
                || net.chat.roomSpeech.modal())
            return false;
        if (net.matchQueued) {
            if (mode == 16 && net.logged && net.roomId > 0 && net.phase == 0 && (raw == 'n' || raw == 'N')) {
                net.request("leave");
                return true;
            }
            return false;
        }
        boolean home = mode == 0, online = mode == 16 && net.logged && net.phase == 0, legacy = mode == 10,
                expedition = mode == 19 && !offlineDungeon.picker && !dungeon.rewardsOpen;
        if (!(home || online || legacy || expedition) || online && (dungeon.picker || dungeon.rewardsOpen))
            return false;
        boolean localRoom = home && offlineLobby.waiting;
        boolean room = localRoom || legacy || expedition || online && net.roomId > 0;
        if (room && loadout.activeFocus())
            return false;
        int k = raw >= 65 && raw <= 90 ? raw + 32 : raw;
        if (k == 'z' || keyBindings.custom[19] && raw == keyBindings.keys[19]) {
            openShop();
            return true;
        }
        if (k == 'x' || keyBindings.custom[18] && raw == keyBindings.keys[18]) {
            openBag();
            return true;
        }
        if (k == 'b' || keyBindings.custom[20] && raw == keyBindings.keys[20] || key == -9) {
            presentation.settings = true;
            return true;
        }
        if (k == 'v') {
            if (onlineAccount())
                net.social.open(false);
            else if (offlineLobby.available())
                offlineLobby.openFriends();
            else
                return false;
            return true;
        }
        if (k == 'n') {
            if (localRoom) {
                offlineLobby.leaveRoom();
                return true;
            }
            if (expedition) {
                dungeon.leaveWaiting();
                return true;
            }
            if (legacy) {
                openLobby();
                return true;
            }
            if (online) {
                if (net.roomId > 0) {
                    if (net.roomKind == 3)
                        dungeon.leaveWaiting();
                    else
                        net.request("leave");
                } else
                    net.returnHome();
                return true;
            }
            if (home && offlineLobby.browser()) {
                offlineLobby.close();
                return true;
            }
            if (home) {
                popup.confirmQuit();
                return true;
            }
            return false;
        }
        if ((raw == 13 || raw == 10) && !onlineAccount() && offlineLobby.available()) {
            if (localRoom) {
                offlineLobby.roomChat();
                return true;
            }
            if (home) {
                offlineLobby.openChat();
                offlineLobby.chatUI().openCompose();
                return true;
            }
        }
        if ((raw == 13 || raw == 10) && online && net.roomId == 0) {
            net.chat.openCompose();
            return true;
        }
        return false;
    }

    boolean roomKitContext() {
        return !presentation.settings && !net.social.opened && !net.create.opened && !net.chat.opened && !net.inBattle
                && (mode == 10 || mode == 19 || mode == 16 && net.logged && net.roomId > 0 && net.phase == 0
                        && !dungeon.picker && !dungeon.rewardsOpen);
    }

    boolean touchTextDispatch;
    int socialTouch;
    LobbyChat contactTouchChat;
    // Screen-space coordinates avoid jumping between mapped row hitboxes.
    boolean socialTouchPress(int px,int py){
        socialTouch=0;contactTouchChat=null;
        if(presentation.boot<2||presentation.settings||popup.opened||typing.active()||keyBindings.opened||quests.opened||quests.guide.opened||battleAchievements.opened)return false;
        int x=(px-ox)/s,y=(py-oy)/s,mx=(pointerX(px,py)-ox)/s,my=(pointerY(px,py)-oy)/s;
        if(net.social.opened&&net.social.listPress(x,y,mx,my)){socialTouch=1;return true;}
        LobbyChat chat=offlineLobby.localChat!=null&&offlineLobby.localChat.opened?offlineLobby.localChat:net.chat;
        if(!net.social.opened&&chat!=null&&chat.contactPress(x,y,mx,my)){socialTouch=2;contactTouchChat=chat;return true;}
        return false;
    }
    boolean socialTouchMove(int px,int py,boolean release){
        if(socialTouch==0)return false;
        int x=(px-ox)/s,y=(py-oy)/s;
        if(socialTouch==1){if(release)net.social.listRelease(x,y);else net.social.listDrag(x,y);}
        else if(contactTouchChat!=null){if(release)contactTouchChat.contactRelease(x,y);else contactTouchChat.contactDrag(x,y);}
        if(release){socialTouch=0;contactTouchChat=null;}
        return true;
    }
    protected synchronized void pointerPressed(int px,int py){
        stopSliderHold();
        if(typing.nativeActive())return;
        boolean click=!presentation.resultPrelude()&&mode!=1&&mode!=3&&!typing.active()&&px>=0&&py>=0&&px<getWidth()&&py<getHeight();
        touchTextDispatch=true;
        try{pointerPressedBody(px,py);}finally{touchTextDispatch=false;typing.openRequested();presentation.ui.inputFinished(click&&pressTouch!=3);}
    }
    private void pointerPressedBody(int px, int py) {
        if(presentation.resultPrelude())return;
        if (wideLayout!=null && loadout.classicWide().press(px,py)) {repaint();return;}
        if (keyBindings.opened) {
            keyBindings.pointer((px - ox) / s, (py - oy) / s);
            repaint();
            return;
        }
        if (wideLayout != null && (px < 0 || py < 0 || px >= 640 || py >= 360))
            return;
        int rawX=(px-ox)/s,rawY=(py-oy)/s;
        if(mode==0&&arena.opened&&!popup.opened){arena.pointer(rawX,rawY);repaint();return;}
        if(mode==1&&!popup.opened&&!typing.active()&&!presentation.settings&&!net.chat.opened&&pets.battlePointer(rawX,rawY)){repaint();return;}
        if(presentation.settings){presentation.controls.point(wideLayout!=null?rawX:(pointerX(px,py)-ox)/s,wideLayout!=null?rawY:(pointerY(px,py)-oy)/s);repaint();return;}
        if(wideLayout!=null&&(popup.rangeOpen()||popup.opened&&popup.action==QuestInventory.QUANTITY&&!typing.active())){popup.pointer(rawX,rawY);repaint();return;}
        if(socialTouchPress(px,py)){repaint();return;}
        if(wideLayout!=null&&!typing.active()&&!popup.opened){if(net.chat.opened&&net.chat.pointer360(rawX,rawY)){repaint();return;}if(offlineLobby.localChat!=null&&offlineLobby.localChat.opened&&offlineLobby.localChat.pointer360(rawX,rawY)){repaint();return;}}
        // The guided target is expressed in the native N8/E7 coordinates.
        // Consume that touch before bag/forge drag or quest tree remaps it.
        if(wideLayout!=null&&presentation.boot>=2&&!battleAchievements.opened&&quests.guide.tour.pointer(rawX,rawY)){pressTouch=-1;repaint();return;}
        if(presentation.boot>=2&&quests.treePress(rawX,rawY)){repaint();return;}
        if(presentation.boot>=2&&!popup.opened&&!typing.active()&&!quests.opened&&!quests.guide.opened&&!presentation.settings&&!net.social.opened&&!battleAchievements.opened){
            if(mode==8&&bag.touchPress(rawX,rawY)){repaint();return;}
            if(mode==18&&forge.touchPress(rawX,rawY)){repaint();return;}
        }
        if(wideLayout!=null&&battleAchievements.opened&&!popup.opened){battleAchievements.pointer360(rawX,rawY);repaint();return;}
        int mappedX = pointerX(px, py), mappedY = pointerY(px, py);
        px = mappedX;
        py = mappedY;
        if (presentation.boot < 2) {
            presentation.pointer((px - ox) / s, (py - oy) / s);
            repaint();
            return;
        }
        if (net.soloSearching()) {
            int sx = (px - ox) / s, sy = (py - oy) / s;
            if (sx >= 5 && sx < 149) {
                if (sy >= 200 && sy < 212)
                    net.soloBot();
                else if (sy >= 212 && sy < 229)
                    net.cancelSolo();
            }
            return;
        }
        if (typing.pointer((px - ox) / s, (py - oy) / s)) {
            repaint();
            return;
        }
        if (mode == 1 && powShotPending)
            return;
        int x = (px - ox) / s, y = (py - oy) / s;
        if (battleAchievements.opened) {
            battleAchievements.pointer(x, y);
            repaint();
            return;
        }
        if (popup.opened) {
            popup.pointer(x, y);
            return;
        }
        if (mode == 1 && quests.practice.lockBattle() && !quests.guide.opened && !quests.opened && x >= 248 && y < 9
                && fireKey == 0 && pressTouch != 1 && !game.charging) {
            popup.pause();
            return;
        }
        if (quests.guide.opened && quests.guide.manualReplay) {
            quests.pointer(x, y);
            repaint();
            return;
        }
        // The minimap overlaps the practice D shortcut at y=30..42; give its
        // actual map area priority, never the pause/settings header above it.
        if (mode == 1 && miniMapHit(x, y) && !quests.lab.itemsOpen && !quests.guide.opened
                && !quests.opened && !quests.guide.tour.locked() && !presentation.settings
                && !net.chat.opened && !net.chat.roomSpeech.modal() && !emotions.opened
                && !quests.practice.lockBattle()) {
            startMiniMap(x, y);
            return;
        }
        if (quests.lab.pointer(x, y))
            return;
        if (quests.guide.tour.pointer(x, y))
            return;
        if (!quests.practice.allowedTouch(x, y))
            return;
        if (quests.guide.opened || quests.opened || quests.practice.active && mode == 5) {
            quests.pointer(x, y);
            return;
        }
        if (offlineLobby.friendsOverlay) {
            offlineLobby.friendsPointer(x, y);
            return;
        }
        if (mode == 0 && !onlineAccount() && offlineLobby.pointer(x, y))
            return;
        if (mode == 0 && offlineLobby.available() && !presentation.settings && !ranking.opened && x >= 288 && y < 29) {
            offlineLobby.openChat();
            return;
        }
        if (mode == 16 && !net.logged && y >= 220 && x < 170) {
            typing.cancel();
            quests.openNpc(1);
            return;
        }
        if (quests.practice.active && quests.practice.lesson && mode == 1 && game.active == 0 && game.input()
                && quests.guide.coachHit(x, y)) {
            quests.pointer(x, y);
            return;
        }
        if (mode == 16 && net.roomKind == 3 && net.roomId > 0 && dungeon.rewardsOpen && !net.social.opened) {
            dungeon.pointerRewards(x, y);
            return;
        }
        if (roomKitContext() && loadout.groupPointer(x, y, mode != 10))
            return;
        if (presentation.pointer(x, y))
            return;
        if (mode == 0 && net.social.opened) {
            net.social.pointer(x, y);
            return;
        }
        if (mode == 0 && ranking.opened) {
            ranking.pointer(x, y);
            return;
        }
        if (!onlineAccount() && !offlineTest && !quests.practice.active && !entry.offline && mode != 16) {
            net.loginForm(false);
            return;
        }
        if (mode == 0 && !net.chat.opened && home.achievementHit(x, y)) {
            battleAchievements.open();
            return;
        }
        if (mode == 0 && !net.chat.opened && home.modeSwitchHit(x, y)) {
            entry.toggle();
            return;
        }
        if (net.chat.roomSpeech.pointer(x, y))
            return;
        if (net.chat.pointer(x, y))
            return;
        if (mode == 10 && x < 210 && y >= 48 && y < 154)
            y += 28;
        if (mode == 1 && cameraHudHit(x, y)) {
            toggleCamera();
            return;
        }
        if (mode == 1 && freeCamera && !(x >= 248 && y < 9)) {
            if (dialHudHit(x, y)) {
                pressTouch = 2;
                touchDirection(x, y);
            }
            return;
        }
        if (mode == 1 && emotions.opened) {
            emotions.pointer(x, y);
            return;
        }
        if (mode == 19) {
            offlineDungeon.pointer(x, y);
            return;
        }
        if (mode == 18) {
            forge.pointer(x, y);
            return;
        }
        if (mode == 17) {
            maps.pointer(x, y);
            return;
        }
        if (mode == 16) {
            net.pointer(x, y);
            return;
        }
        if ((mode == 1 || mode == 3) && !battleControlsVisible() && !(x >= 248 && y < 9))
            return;
        if (onlineBattle() && (mode == 1 || mode == 3 || mode == 5)) {
            if (mode == 5) {
                net.results.pointer(x, y);
                return;
            }
            if (x >= 248 && y < 9) {
                held = 0;
                popup.pause();
                return;
            }
            if (!isLocalTurn()) {
                message("Đến lượt bạn mới sử dụng được");
                return;
            }
            if (passHit(x, y)) {
                net.command(4, 0);
                return;
            }
            if (x >= 270 && x < 314 && y >= 188) {
                useProp(5);
                return;
            }
            if (x >= 296 && y >= 50 && y < 185) {
                useProp(HUD_PROPS[(y - 50) / 27]);
                return;
            }
            if (x >= 184 && x < 271 && y >= 170 && y < 194) {
                loadout.use((x - 184) / 29);
                return;
            }
            if (x >= 40 && x < 208 && y >= 211) {
                pressTouch = 1;
                net.command(1, 0);
            } else if (dialHudHit(x, y)) {
                pressTouch = 2;
                touchDirection(x, y);
            }
            return;
        }
        if (mode == 9) {
            if(fragmentCheats.opened){fragmentCheats.pointer(x,y);return;}
            if (x >= 40 && x < 280 && y >= cheatTop() && y < cheatTop() + cheatOptions() * CHEAT_STEP
                    && (y - cheatTop()) % CHEAT_STEP < CHEAT_HEIGHT) {
                cheatSelection = (y - cheatTop()) / CHEAT_STEP;
                cheat();
            } else if (y >= cheatCloseY())
                mode = returnMode;
            return;
        }
        if (mode == 8) {
            bag.pointer(x, y);
            return;
        }
        if (mode == 7) {
            if (y >= 30 && y < 182 && ((x >= 15 && x < 145) || (x >= 175 && x < 305))) {
                gender = x < 160 ? 0 : 1;
                createFocus = onlineAccount() ? 2 : 1;
            } else if (x >= 84 && x < 277 && y >= 184 && y < 206 && !onlineAccount()) {
                editName();
            } else if (x >= 102 && x < 218 && y >= 211 && y < 236) {
                enterCharacter();
            }
            return;
        }
        if (mode == 6) {
            shop.pointer(x, y);
            return;
        }
        if (mode == 11) {
            mode = infoReturnMode;
            return;
        }
        if (mode == 0) {
            int hit = lobbyHit(x, y);
            if (hit >= 0) {
                lobbySelection = hit;
                pressTouch = 3;
            } else if (hallRoomHit(x, y)) {
                lobbySelection = 2;
                pressTouch = 3;
            } else { lobbySelection=-1; pressTouch=-1; }
            repaint();
            return;
        }
        if (mode == 14) {
            if (canFinishLoading()) {
                mode = 1;
                releaseLoadingArt();
                vip.retryPackedWingsAfterLoading();
            }
            return;
        }
        if (mode == 12) {
            if (y >= 62 && y < 179 && x >= 28 && x < 278) {
                mapCursor = (y >= 121 ? 2 : 0) + (x >= 168 ? 1 : 0);
                confirmRoomMap();
            } else if (y >= 184)
                confirmRoomMap();
            return;
        }
        if (mode == 15) {
            if (net.social.offlineInvite) {
                net.social.popupPointer(x, y);
                return;
            }
            if (y >= 46 && y < 199) {
                int choice = botChoice / 3 * 3 + (y - 46) / 51;
                if (choice < BotRoster.COUNT) {
                    botChoice = choice;
                    chooseRoomBot();
                }
            } else if (y >= 212)
                mode = 10;
            return;
        }
        if (mode == 13) {
            mode = 10;
            return;
        }
        if (mode == 10) {
            if (x >= 292 && y < 25) {
                roomSelection = 7;
                roomActivate();
                return;
            }
            if (loadout.pointer(x, y, false))
                return;
            int hit = x < 106 && y >= 76 && y < 182 ? 0 : x >= 108 && x < 209 && y >= 76 && y < 182 ? 1 : -1;
            if (hit == 6) {
                roomSelection = 6;
                setRoomControl(x < 65 ? 1 : 2);
            } else if (hit >= 0) {
                roomSelection = hit;
                roomActivate();
            }
            return;
        }

        if (mode == 4) {
            mode = 1;
            return;
        }
        if (mode == 5) {
            if (offlineTest) {
                if (x >= 80 && x < 240 && y >= 150 && y < 175)
                    startOfflineTest();
                else if (x >= 80 && x < 240 && y >= 185 && y < 210)
                    openLobby();
                return;
            }
            net.results.pointer(x, y);
            return;
        }
        if (mode == 3) {
            if (x >= 295 && y >= 50 && y < 185) {
                propSelection = (y - 50) / 27;
                useProp(HUD_PROPS[propSelection]);
            } else
                exitBuffs();
            return;
        }
        if (passHit(x, y)) {
            game.pass();
            return;
        }
        if (x >= 248 && y < 9) {
            held = 0;
            game.charging = false;
            popup.pause();
            return;
        }
        if (x >= 270 && x < 314 && y >= 188 && y < 232) {
            useProp(5);
            return;
        }
        if (cameraHudHit(x, y)) {
            toggleCamera();
            return;
        }
        if (x >= 296 && y >= 50 && y < 185) {
            useProp(HUD_PROPS[(y - 50) / 27]);
            return;
        }
        if (x >= 184 && x < 271 && y >= 170 && y < 194) {
            loadout.use((x - 184) / 29);
            return;
        }
        if (x >= 40 && x < 208 && y >= 211) {
            pressTouch = 1;
            game.charge();
        } else if (dialHudHit(x, y)) {
            pressTouch = 2;
            touchDirection(x, y);
        }
    }

    void touchDirection(int x, int y) {
        int dx = x - 20, dy = y - (HUD_DIAL_Y + 19);
        int direction = Math.abs(dx) > Math.abs(dy) ? (dx < 0 ? 1 : 2) : (dy < 0 ? 4 : 8);
        if (freeCamera)
            cameraHeld = direction;
        else {
            int old = held & 12;
            if (old != 0 && old != direction) aimKeys.release(old);
            held &= direction;
            holdBattleDirection(direction);
        }
    }

    protected synchronized void pointerDragged(int x, int y) {
        if(typing.nativeActive())return;
        if(quests.gifts.quantityPicker.move((x-ox)/s)){repaint();return;}
        if(socialTouchMove(x,y,false)){repaint();return;}
        if(quests.treeDrag((x-ox)/s,(y-oy)/s)||bag.touchDrag((x-ox)/s,(y-oy)/s)||forge.touchDrag((x-ox)/s,(y-oy)/s)){repaint();return;}
        if (wideLayout!=null && loadout.classicWide!=null && loadout.classicWide.drag(x,y)) {repaint();return;}
        if (presentation.settings && !keyBindings.opened) { presentation.controls.move(wideLayout!=null?(x-ox)/s:(pointerX(x,y)-ox)/s,wideLayout!=null?(y-oy)/s:(pointerY(x,y)-oy)/s); repaint(); return; }
        if (pressTouch == 4) {
            if (!miniMapAvailable() || miniDragTurn != game.turn || miniDragActor != game.active) {
                endMiniMap(false);
                return;
            }
            int mx = wideLayout == null ? pointerX(x, y) : x;
            int my = wideLayout == null ? pointerY(x, y) : y;
            moveMiniMap((mx - ox) / s, (my - oy) / s);
            repaint();
            return;
        }
        if (keyBindings.opened) return;
        if (wideLayout != null && (x < 0 || y < 0 || x >= 640 || y >= 360)) {
            if(mode==0&&pressTouch==3)lobbySelection=-1;
            if(net.rooms.toolbarTouch)net.rooms.cancelToolbarHover();
            if(loadout.toolbarTouch)loadout.toolbarHover=-1;
            repaint();return;
        }
        if (presentation.boot < 2)
            return;
        if (popup.rangeOpen())
            return;
        if (battleAchievements.opened) {
            if(wideLayout!=null)battleAchievements.drag360((y-oy)/s);else battleAchievements.drag((pointerY(x, y) - oy) / s);
            repaint();
            return;
        }
        if (net.social.viewing && net.social.opened) {
            if (net.social.infoAchievementView) {
                net.social.dragInfo((pointerY(x, y) - oy) / s);
                repaint();
            }
            return;
        }
        if (wideLayout!=null&&quests.wideBoardInput()&&quests.questScrollDrag){quests.seekQuest360((y-oy)/s);repaint();return;}
        if (quests.opened || quests.guide.opened || quests.guide.tour.locked()) {
            pressTouch = -1;
            held = cameraHeld = fireKey = 0;
            return;
        }
        int mappedX = pointerX(x, y), mappedY = pointerY(x, y);
        x = mappedX;
        y = mappedY;
        if (mode == 16 && !net.logged && net.auth.footerTouch) {
            net.auth.footerDrag((x - ox) / s, (y - oy) / s);
            return;
        }
        if (loadout.toolbarTouch && (mode == 10 || mode == 16 || mode == 19 || mode == 0 && offlineLobby.waiting)) {
            loadout.dragToolbar((x - ox) / s, (y - oy) / s);
            return;
        }
        if ((mode == 16 || mode == 0 && offlineLobby.browser()) && net.rooms.toolbarTouch) {
            net.rooms.drag((x - ox) / s, (y - oy) / s);
            return;
        }
        if (mode == 0 && pressTouch == 3) {
            int hit = lobbyHit((x - ox) / s, (y - oy) / s);
            lobbySelection = hit;
            repaint();
            return;
        }
        if (pressTouch == 2) {
            int tx = (x - ox) / s, ty = (y - oy) / s;
            if (quests.practice.allowedTouch(tx, ty))
                touchDirection(tx, ty);
            else {
                aimKeys.release(held & 12);
                held = 0;
            }
        }
    }

    protected synchronized void pointerReleased(int x,int y){
        if(typing.nativeActive())return;
        touchTextDispatch=true;
        boolean lobbyActivation=mode==0&&pressTouch==3;
        try{pointerReleasedBody(x,y);}finally{touchTextDispatch=false;typing.openRequested();if(lobbyActivation)presentation.ui.inputFinished(false);}
    }
    private void pointerReleasedBody(int x, int y) {
        quests.gifts.quantityPicker.dragging=false;
        if(socialTouchMove(x,y,true)){repaint();return;}
        if(quests.treeRelease((x-ox)/s,(y-oy)/s)||bag.touchRelease((x-ox)/s,(y-oy)/s)||forge.touchRelease((x-ox)/s,(y-oy)/s)){repaint();return;}
        if (wideLayout!=null && loadout.classicWide!=null && loadout.classicWide.releaseTouch(x,y)) {repaint();return;}
        if (presentation.settings && !keyBindings.opened) { presentation.controls.release(); repaint(); return; }
        if (pressTouch == 4) { endMiniMap(true); repaint(); return; }
        if (keyBindings.opened) { pressTouch=-1;held=cameraHeld=fireKey=0;return; }
        if (presentation.boot < 2)
            return;
        if (popup.rangeOpen()) {
            pressTouch = -1;
            held = cameraHeld = 0;
            return;
        }
        if (battleAchievements.opened) {
            battleAchievements.releaseDrag();
            return;
        }
        if (net.social.viewing && net.social.opened) {
            net.social.infoDragY = -1;
            return;
        }
        if(wideLayout!=null)quests.questScrollDrag=false;
        if (quests.opened || quests.guide.opened || quests.guide.tour.locked()) {
            pressTouch = -1;
            held = cameraHeld = fireKey = 0;
            return;
        }
        int mappedX = pointerX(x, y), mappedY = pointerY(x, y);
        x = mappedX;
        y = mappedY;
        if (mode == 16 && !net.logged && net.auth.footerTouch) {
            net.auth.footerRelease((x - ox) / s, (y - oy) / s);
            return;
        }
        if (loadout.toolbarTouch && (mode == 10 || mode == 16 || mode == 19 || mode == 0 && offlineLobby.waiting)) {
            loadout.releaseToolbar((x - ox) / s, (y - oy) / s);
            return;
        }
        if ((mode == 16 || mode == 0 && offlineLobby.browser()) && net.rooms.toolbarTouch) {
            net.rooms.release((x - ox) / s, (y - oy) / s);
            return;
        }
        if (mode == 0 && pressTouch == 3) {
            pressTouch = -1;
            int hit=lobbyHit((x - ox) / s, (y - oy) / s);
            if (hit>=0 && hit == lobbySelection) activateLobby();
            else lobbySelection=-1;
            repaint();
            return;
        }
        aimKeys.release(held & 12);
        cameraHeld = held = 0;
        if (pressTouch == 1 && mode == 1 && (onlineBattle() || game.charging))
            releaseShot();
        pressTouch = -1;
    }
}
