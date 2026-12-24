/** Fixed-point artillery rules for CLDC 1.1. No desktop or Android APIs. */
final class Battle {
    static final int W = 600, H = 330, MAXHP = 2000;

    static int mapCoordinate(int nativeValue) {
        return nativeValue * 5 / 4;
    }

    static final int AIM_RADIUS = 60;
    static final int AIM_RAY_LENGTH = 78;
    static final int THROW_WINDUP = 6;
    // 45 simulation ticks at 33 ms: 1485 ms between successive volleys.
    static final int BURST_INTERVAL_TICKS = 45;
    static final int FLIGHT_SUBSTEPS = 5;
    // PvP uses the same collision-checked physics cadence as dungeons.
    // Preserve substep cadence, collision, damage and render timing.
    static final int PVP_FLIGHT_SUBSTEPS = FLIGHT_SUBSTEPS;

    int flightSubsteps() {
        return dungeonStage == 0 ? PVP_FLIGHT_SUBSTEPS : FLIGHT_SUBSTEPS;
    }

    static boolean isThrown(int weapon) {
        return weapon == 1 || weapon == 2 || weapon == 3 || weapon == 4 || weapon == 5 || weapon == 7 || weapon == 8
                || weapon == 10 || weapon == 13 || weapon == 14 || weapon == 15 || weapon == 16 || weapon == 18
                || weapon == 19;
    }

    // Provisional Java ME tuning, not recovered original-client weapon data.
    static int weaponMinAngle(int weapon) {
        return weapon == 5 ? 0
                : weapon == 4 ? 15
                        : weapon == 2 ? 20
                                : weapon == 7 ? 10 : weapon == 1 ? 15 : weapon == 3 ? 10 : weapon == 9 ? 15 : 20;
    }

    static int weaponMaxAngle(int weapon) {
        return weapon == 3 || weapon == 5 || weapon == 8 || weapon == 9 ? 90
                : weapon == 4 ? 70 : weapon == 2 ? 75 : weapon == 7 ? 80 : weapon == 1 ? 60 : 65;
    }

    static int projectileSize(int weapon) {
        return weapon == 4 || weapon == 5 ? 32 : 16;
    }

    static boolean nativeWeapon(int weapon) {
        return WeaponCatalog.valid(weapon);
    }

    // Visual-only: age counts physics substeps, not rendered frames.
    // Keep the atlas' 16 directions and the original animation rows/physics.
    static boolean directionalProjectile(int weapon, boolean powered) {
        return weapon == 11 || weapon == 12 || weapon == 16 || weapon == 17 || weapon == 19 && powered || weapon == 9
                || weapon == 2 || weapon == 8 && !powered || powered && weapon == 0;
    }

    static int projectileSpinStep(int weapon, boolean powered) {
        // Pháo and Giỏ đồ (both modes); POW Lu gạch, Tủ lạnh and Thương Cổ.
        return weapon == 1 || weapon == 7 || weapon == 13 || weapon == 14 || weapon == 15
                || powered && (weapon == 3 || weapon == 4 || weapon == 8) ? 10 : 2;
    }

    static int visualFrame(Ball b) {
        if (!b.nuclear && b.angel == 0 && !nativeWeapon(b.weapon))
            return ballFrame(b);
        if (!b.nuclear && b.angel == 0 && !directionalProjectile(b.weapon, b.powered)) {
            int frame = b.age / projectileSpinStep(b.weapon, b.powered) % 16;
            return b.vx < 0 ? (16 - frame) % 16 : frame;
        }
        int best = 0;
        long score = Long.MIN_VALUE;
        for (int i = 0; i < 16; i++) {
            int angle = i * 360 / 16;
            long dot = (long) b.vx * cos(angle) - (long) b.vy * sin(angle);
            if (dot > score) {
                score = dot;
                best = i;
            }
        }
        return best;
    }

    // The ordinary medicine sprite points up-left in its zero-degree atlas cell;
    // the scissors (POW) and other directional art already point right.
    static int projectileAtlasFrame(Ball b, int rows) {
        int direction = visualFrame(b);
        if (b.weapon == 2 && !b.powered)
            direction = (direction + 11) % 16;
        // Keep the open scissors sprite stable instead of flashing between
        // open, closed and glowing source rows while travelling.
        int row = b.weapon == 2 && b.powered ? 0 : b.age / 2 % Math.max(1, rows);
        return direction + row * 16;
    }

    // The radius byte has a spare high bit; older clients only use it as visual
    // metadata.
    static int blastWireRadius(Blast b) {
        return b.radius | (b.powered ? 128 : 0);
    }

    static void readBlastRadius(Blast b, int wire) {
        b.radius = wire & 127;
        b.powered = (wire & 128) != 0;
    }

    interface Ground {
        boolean solid(int x, int y);

        int surface(int x, int from);

        void crater(int x, int y, int r);
    }

    interface SpawnGround extends Ground {
        int[] spawnPoints();
    }

    final Ground ground;
    int spawnFloor, spawnPlaced, spawnMirror = -1;
    int[] spawnPlan;

    void resetSpawns() {
        spawnPlaced = 0;
        spawnPlan = null;
        spawnMirror = -1;
    }

    void spawn(int actor, int side, int count) {
        Unit u = units[actor];
        u.x = MapSpawns.choose(this, actor, side, count);
        u.y = spawnFloor;
        spawnPlaced |= 1 << actor;
    }

    interface ShotObserver {
        void beforeShot();
    }

    ShotObserver shotObserver;

    interface AngelSpending {
        boolean consume(int actor, int id);
    }

    AngelSpending angelSpending;

    interface CombatObserver {
        void reset();

        void turn(int actor);

        void endTurn();

        void fire();

        void volley(int first, int count);

        void direct(Ball ball);

        void hit(Ball ball, int target, int received, boolean critical, int hpBefore);

        void resolved(Ball ball);

        void tick();

        void strike(int owner, int target, int received, boolean critical, int hpBefore);
    }

    CombatObserver combatObserver;

    void trackProjectile(Ball ball) {
        if (combatObserver != null)
            combatObserver.direct(ball);
    }

    static final int MAX_UNITS = 14;
    final Unit[] units = new Unit[MAX_UNITS];
    int unitCount = 2;
    boolean teams;
    boolean petsDisabled; // Arena only; equipped account pets are never modified.
    boolean laboratory, lessonRules;
    int lessonStep;
    boolean explicitHumans;

    boolean humanTurn() {
        return explicitHumans ? units[active].human : teams ? units[active].human : hotseat || active == 0;
    }

    int enemyOf(int actor) {
        if (TribalRules.active(this))
            return TribalRules.target(this, actor);
        if (dungeonStage == 2 && units[actor].npc == 3) {
            int target = raidTarget(actor);
            if (target >= 0)
                return target;
        }
        int best = actor == 0 ? 1 : 0, distance = 99999;
        for (int i = 0; i < unitCount; i++)
            if (i != actor && units[i].hp > 0 && (!teams || units[i].team != units[actor].team)) {
                int d = Math.abs(units[i].x - units[actor].x);
                if (d < distance) {
                    distance = d;
                    best = i;
                }
            }
        return best;
    }

    static int targetY(Unit u) {
        return u.y - (u.npc >= TribalRules.SULAN ? 30 : u.npc == 3 ? 42 : u.npc > 0 ? 16 : 12);
    }

    static boolean hitsUnit(Unit u, int x, int y) {
        int dx = x - u.x, dy = y - targetY(u);
        if (u.npc == 0)
            return dx * dx + dy * dy < 70;
        int rx = u.npc >= TribalRules.SULAN ? 22 : u.npc == 3 ? 25 : 16,
                ry = u.npc >= TribalRules.SULAN ? 31 : u.npc == 3 ? 43 : 15;
        if (Math.abs(dx) > rx || Math.abs(dy) > ry)
            return false;
        return dx * dx * ry * ry + dy * dy * rx * rx <= rx * rx * ry * ry;
    }

    static int gravity(Ball b) {
        return (b.weapon == TribalRules.SPIRIT_SHOT || b.weapon == TribalRules.SPEAR_SHOT
                                || b.weapon == TribalRules.CHIEF_SHOT || b.weapon == TribalRules.FIRE_SHOT)
                                        ? 20
                                        : TribalRules.payload(b.weapon) ? 6
                                                : b.weapon == 4 ? 14
                                                                : b.weapon == 2 ? 10 : b.weapon == 7 ? 12 : 11;
    }

    static int windStep(int wind, Ball b) {
        return b.weapon == AntCaveRules.QUEEN_ARROW || TribalRules.payload(b.weapon) ? 0
                : wind / (b.fly || b.freeze ? 7
                        : b.weapon == 4 ? 11 : b.weapon == 2 ? 5 : b.weapon == 7 ? 8 : b.weapon == 1 ? 9 : 7);
    }

    // PC-inspired calibration. 1 distance unit = 32 logical pixels. 30-degree
    // reference table (VNG 2011), plus the 95/80 and 100/81 super-high anchors.
    // Integer-only lookup; no allocations, floating point or extra network data.
    static final int[] PC_SPEED = { 120, 120, 120, 138, 184, 230, 276, 323, 369, 415, 461, 507, 553, 599, 645, 697, 745,
            790, 833, 874, 912, 960, 1005, 1048, 1089, 1131, 1176, 1220, 1262, 1304, 1347, 1390, 1431, 1472, 1513, 1553,
            1593, 1635, 1675, 1715, 1755, 1794, 1833, 1871, 1909, 1947, 1985, 2022, 2059, 2096, 2132, 2169, 2206, 2242,
            2279, 2315, 2350, 2384, 2417, 2453, 2488, 2523, 2557, 2589, 2615, 2642, 2673, 2716, 2754, 2786, 2819, 2850,
            2882, 2900, 2917, 2933, 2950, 2966, 2982, 2999, 3015, 3031, 3047, 3062, 3078, 3094, 3109, 3125, 3140, 3156,
            3171, 3186, 3201, 3216, 3231, 3246, 3281, 3315, 3349, 3382, 3415 };
    static final int TRIPLE_SPREAD = 2;

    boolean pcProjectile(Ball b) {
        return WeaponCatalog.valid(b.weapon) && units[b.owner].npc == 0;
    }

    static int pcSpeed(int power, int g) {
        int v = PC_SPEED[clamp(power, 0, 100)];
        // Preserve each weapon's gravity while matching its reference range.
        return g == 10 ? v * 976 / 1024 : g == 12 ? v * 1070 / 1024 : g == 14 ? v * 1155 / 1024 : v;
    }

    int windDelta(Ball b, int from, int to) {
        if (!pcProjectile(b))
            return windStep(wind, b) * (to - from);
        // Wind is stored in tenths. Fractional acceleration, accumulated by
        // projectile age, is symmetric and deterministic for both peers.
        int rate = gravity(b) * wind * 35;
        return to * rate / 10000 - from * rate / 10000;
    }

    void accelerateBall(Ball b) {
        b.vx += windDelta(b, b.age - 1, b.age);
        b.vy += gravity(b);
    }

    void advanceBallistic(Ball b) {
        b.age++;
        accelerateBall(b);
        b.x += b.vx / 4;
        b.y += b.vy / 4;
    }

    // Four-substep coarse sample for Bot search; exact velocity and midpoint
    // displacement, with only a small position-rounding approximation.
    void advanceAimSample(Ball b) {
        int delta = windDelta(b, b.age, b.age + 4), g = gravity(b);
        b.x += b.vx + delta * 5 / 8;
        b.y += b.vy + g * 5 / 2;
        b.vx += delta;
        b.vy += g * 4;
        b.age += 4;
    }

    static int baseDamage(int weapon){return ItemRules.weaponDamage(weapon);}

    static int baseRadius(int weapon) {
        return weapon == 0 ? 15 : weapon == 1 ? 10 : weapon == 2 ? 10 : weapon == 4 ? 17 : weapon == 7 ? 14 : 12;
    }

    void configureTeam(int ally) {
        resetSpawns();
        teams = true;
        unitCount = 4;
        hotseat = false;
        int roster = rand(4);
        for (int i = 0; i < 4; i++) {
            Unit u = units[i];
            for (int k = 0; k < u.weaponForge.length; k++)
                u.weaponForge[k] = 0;
            u.forgeWeaponBonus = 0;
            u.clothBase = u.hatDefense = u.glassLuck = u.suitBase = -1;
            u.wingHp = 0;
            u.npc = 0;
            u.team = i % 2;
            u.human = i == 0 || i == 2 && ally == 2;
            u.maxHp = MAXHP;
            u.maxEnergy = 240;
            u.attackBonus = u.defense = u.luck = u.experience = u.forgeAttack = u.forgeDefense = u.forgeLuck = 0;
            u.statsEnabled = false;
            u.hp = MAXHP;
            u.energy = 240;
            u.rage = 0;
            u.heals = 5;
            u.dead = false;
            u.vy = u.walk = u.attackTicks = u.slope = u.flashTicks = u.landingTicks = u.deathX = u.deathY = u.lastBuff = 0;
            u.angle = 45;
            u.power = 65;
            u.lastPower = u.pendingPower = -1;
            spawn(i, i, 4);
            u.face = u.x < W / 2 ? 1 : -1;
            u.botStyle = (roster + i) % 4;
            u.weapon = new int[] { 0, 3, 5, 9 }[(roster + i) % 4];
            refreshAim(u);
        }
    }

    void configureOnlineTeam() {
        configureTeam(1);
        resetSpawns();
        unitCount = 6;
        for (int i = 0; i < 6; i++) {
            Unit u = units[i];
            for (int k = 0; k < u.weaponForge.length; k++)
                u.weaponForge[k] = 0;
            u.forgeWeaponBonus = 0;
            u.clothBase = u.hatDefense = u.glassLuck = u.suitBase = -1;
            u.wingHp = 0;
            u.npc = 0;
            u.team = i % 2;
            u.human = true;
            u.maxHp = MAXHP;
            u.maxEnergy = 240;
            u.attackBonus = u.defense = u.luck = u.experience = u.forgeAttack = u.forgeDefense = u.forgeLuck = 0;
            u.statsEnabled = false;
            u.hp = MAXHP;
            u.energy = 240;
            u.rage = 0;
            u.heals = 5;
            u.dead = false;
            u.vy = 0;
            u.angle = 45;
            u.power = 65;
            u.lastPower = u.pendingPower = -1;
            spawn(i, i, 6);
            u.face = u.x < W / 2 ? 1 : -1;
            refreshAim(u);
        }
    }

    void completeTurn() {
        pendingNext = false;
        boolean deferred = deferNext;
        deferNext = false;
        next();
        deferNext = deferred;
    }

    final Ball[] balls = new Ball[20];
    final Blast[] blasts = new Blast[16];

    static final class DamagePopup {
        static final byte STYLE_NORMAL = 0, STYLE_SPECIAL = 1, STYLE_BPOW = 2;
        int x, y, value, age;
        byte style;
    }

    final DamagePopup[] damagePopups = new DamagePopup[20];
    int damagePopupCount;

    void showDamage(Unit u, int value, boolean special) {
        showDamage(u, value, special, false);
    }

    void showDamage(Unit u, int value, boolean special, boolean bpow) {
        if (value <= 0)
            return;
        DamagePopup popup = new DamagePopup();
        popup.x = u.x;
        popup.y = u.y - 34;
        popup.value = value;
        popup.style = (byte) (special ? DamagePopup.STYLE_SPECIAL
                : (bpow ? DamagePopup.STYLE_BPOW : DamagePopup.STYLE_NORMAL));
        if (damagePopupCount == damagePopups.length) {
            for (int i = 1; i < damagePopupCount; i++)
                damagePopups[i - 1] = damagePopups[i];
            damagePopupCount--;
        }
        damagePopups[damagePopupCount++] = popup;
    }

    // Bounded visual-only history; no per-frame particle allocation on CLDC.
    static final int TRAIL_CAPACITY = 192;
    final int[] trailX = new int[TRAIL_CAPACITY], trailY = new int[TRAIL_CAPACITY],
            trailWeapon = new int[TRAIL_CAPACITY], trailFrame = new int[TRAIL_CAPACITY],
            trailAge = new int[TRAIL_CAPACITY], trailLife = new int[TRAIL_CAPACITY];
    final boolean[] trailPowered = new boolean[TRAIL_CAPACITY];
    int trailCount;
    int windLimit = 30;
    int ballCount, blastCount, active, turn, wind, lastWind, countdown, bursts, burstDelay, settle, botWait;
    boolean sulanExternalClock;
    int sulanLine, sulanSpeaker, sulanTalk, sulanStory, sulanStoryClock, sulanFireCount;
    final int[] sulanFireX = new int[9], sulanFireLife = new int[9], sulanBurn = new int[7];
    int tribalOutcome = -1, tribalGoal;
    int tribalRound, tribalPhase, tribalWave, tribalState, tribalClock, tribalFx, tribalDead1, tribalDead3;
    boolean tribalBeanSaved;
    int turnLimit = 600, dungeonDifficulty, dungeonStage, queenShots, lastDungeonAlly;
    boolean deferNext, pendingNext;
    final int[] damage = new int[MAX_UNITS], kills = new int[MAX_UNITS];
    final int[] pvpTurnDamage = new int[MAX_UNITS];
    int extra, boost, weapon, shotSerial, hitSerial, winSerial;
    int selectedWeapon, usedProps, usedPropCount, angelShot;
    boolean angelFired;
    final int[] usedPropHistory = new int[16];
    int viewX = -25, viewY = -10000, viewWidth = W + 50, viewHeight = H + 10035;
    boolean sequentialAttack;
    boolean botActing, deferBotPow, botPowQueued;
    int botBlocked, botPhase, botTargetAngle, botTargetPower,botSupportTarget=-1;

    void releaseBotPow() {
        if (!botPowQueued)
            return;
        botPowQueued = false;
        if (humanTurn() || !pow || over || busy())
            return;
        botActing = true;
        try {
            fire();
        } finally {
            botActing = false;
        }
    }

    boolean piercingShot, nuclearShot;
    boolean freezeShot, triple, pow, fly, charging, over, hotseat, cheatAim;
    int chargeDir = 1;
    int winner = -1;
    int seed = 37183;
    // HF29: one stable random target for each boss per turn (no retarget every
    // tick).
    final int[] raidTargetTurn = new int[MAX_UNITS], raidTargets = new int[MAX_UNITS];

    int raidTarget(int actor) {
        int old = raidTargets[actor];
        if (raidTargetTurn[actor] == turn && old >= 0 && old < unitCount && units[old].hp > 0
                && units[old].team != units[actor].team && units[old].npc == 0)
            return old;
        int count = 0;
        for (int i = 0; i < unitCount; i++)
            if (units[i].hp > 0 && units[i].npc == 0 && units[i].team != units[actor].team)
                count++;
        if (count == 0)
            return -1;
        int pick = rand(count);
        for (int i = 0; i < unitCount; i++)
            if (units[i].hp > 0 && units[i].npc == 0 && units[i].team != units[actor].team && pick-- == 0) {
                raidTargetTurn[actor] = turn;
                raidTargets[actor] = i;
                return i;
            }
        return -1;
    }

    static final int[] SIN = new int[91];
    static {
        for (int i = 0; i <= 90; i++)
            SIN[i] = (int) (Math.sin(i * Math.PI / 180) * 1024);
    }
    static final int[] ITEM_COST = { 50, 150, 170, 150, 120, 120, 0, 90, 50, 110, 150, 150, 150, 100, 150, 100 };
    static final String[] ITEM_NAMES = { "Tàng hình", "Đạn băng", "Hồi máu nhóm", "Tàng hình nhóm", "Dẫn đường",
            "Kích nộ", "Ô trống", "Xuyên giáp", "Đảo gió", "Nguyên tử", "Thiên sứ thánh", "Thiên sứ khiết",
            "Thiên sứ sát", "Khiên phòng hộ", "Thiên sứ hồi sinh", "Khiên Aegis" };
    static final int EMPTY_ITEM = 6;

    static boolean validKit(int a, int b, int c) {
        return (a == EMPTY_ITEM || BattleProps.valid(a)) && (b == EMPTY_ITEM || BattleProps.valid(b))
                && (c == EMPTY_ITEM || BattleProps.valid(c)) && (a == EMPTY_ITEM || a != b && a != c)
                && (b == EMPTY_ITEM || b != c);
    }

    static boolean validKit(int[] kit) {
        return kit != null && kit.length == 3 && validKit(kit[0], kit[1], kit[2]);
    }

    static final class Unit {
        int jewelAttack,jewelDefense,jewelAgility,jewelLuck,jewelHp;
        PetCombat.Data pet;
        final int[] angelCounts = new int[AngelRules.COUNT];
        int angelHolding, angelShield, angelHoly, angelSlay;
        boolean angelSlayActive;
        int armorBuff, armorTurns, attackBuff, armorItem, propHeal, aegisHits, aegisTicks, guardTicks;
        boolean aegisGuard, aegisLeft;
        int clothBase = -1, hatDefense = -1, glassLuck = -1, suitBase = -1;
        int wingHp;
        final int[] weaponForge = new int[WeaponCatalog.COUNT];
        int forgeWeaponBonus;
        int npc;
        int maxHp = MAXHP, maxEnergy = 240, attackBonus, defense, luck, experience, forgeAttack, forgeDefense,
                forgeLuck, wornMask = 3;
        boolean god, statsEnabled;
        final int[] kit = { 0, 1, 2 };
        int auxiliary=-1;final int[] propCooldown=new int[ITEM_COST.length];
        int itemUsed, frozen, freezeTurns, invisible, flyCooldown;
        boolean assist, flightAim;
        int team, botStyle = -1;
        boolean human;
        int x, y, vy, hp = MAXHP, energy = 240, rage, angle = 45, power = 60, face = 1, walk, weapon, attackTicks,
                slope, heals = 5, deathX, deathY, lastPower = -1, pendingPower = -1, flashTicks, landingTicks, lastBuff;
        boolean dead;
    }

    static final class Ball {
        int x, y, vx, vy, owner, age, damage, radius, weapon;
        int petSkill;
        int sulanVictim = -1;
        int angel;
        boolean guided, freeze, fly, homing, powered, pierce, nuclear;
        int titleAction, titleRay = -1, titleVolley = -1, titleHits, titleLaunchVx, launchSerial = -1;
        boolean titleResolved;
    }

    static final class Blast {
        int angel;
        boolean freeze, powered, nuclear;
        int x, y, radius, time, damage, owner, weapon,petSkill;
    }

    Battle(Ground ground) {
        this.ground = ground;
        for (int i = 0; i < units.length; i++)
            units[i] = new Unit();
    }

    int rand(int n) {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 1) % n;
    }

    int rollWind() {
        int cap = clamp(windLimit, 0, 30);
        return rand(cap * 2 + 1) - cap;
    }

    int dungeonParty = 1;

    void start(boolean two) {
        petsDisabled = false;
        laboratory = false;
        for(int p=0;p<units.length;p++){units[p].pet=null;units[p].jewelAttack=units[p].jewelDefense=units[p].jewelAgility=units[p].jewelLuck=units[p].jewelHp=0;}
        BattleProps.reset(this);
        AngelRules.reset(this);
        resetSpawns();
        for (int i = 0; i < raidTargetTurn.length; i++) {
            raidTargetTurn[i] = -1;
            raidTargets[i] = -1;
        }
        explicitHumans = false;
        deferNext = pendingNext = false;
        teams = false;
        unitCount = 2;
        active = 0;
        turn = 1;
        over = false;
        hotseat = two;
        winner = -1;
        ballCount = blastCount = bursts = settle = trailCount = 0;
        dungeonStage = queenShots = 0;
        dungeonParty = 1;
        lastDungeonAlly = 4;
        for (int i = 0; i < units.length; i++) {
            damage[i] = kills[i] = pvpTurnDamage[i] = 0;
            Unit u = units[i];
            u.itemUsed = u.frozen = u.freezeTurns = u.invisible = u.flyCooldown = u.hp = u.npc = 0;
            u.dead = false;
            u.god = false;
            u.assist = false;
            u.auxiliary=-1;for(int item=0;item<u.propCooldown.length;item++)u.propCooldown[item]=0;
            u.kit[0] = 0;
            u.kit[1] = 1;
            u.kit[2] = 2;
        }
        damagePopupCount = 0;
        for (int i = 0; i < damagePopups.length; i++)
            damagePopups[i] = null;
        shotSerial = hitSerial = winSerial = 0;
        wind = rollWind();
        lastWind = 0;
        countdown = turnLimit;
        botWait = 0;
        selectedWeapon = 0;
        for (int i = 0; i < unitCount; i++) {
            Unit u = units[i];
            for (int k = 0; k < u.weaponForge.length; k++)
                u.weaponForge[k] = 0;
            u.forgeWeaponBonus = 0;
            u.clothBase = u.hatDefense = u.glassLuck = u.suitBase = -1;
            u.wingHp = 0;
            u.npc = 0;
            u.botStyle = -1;
            spawn(i, i, 2);
            u.vy = 0;
            u.maxHp = MAXHP;
            u.maxEnergy = 240;
            u.attackBonus = u.defense = u.luck = u.experience = u.forgeAttack = u.forgeDefense = u.forgeLuck = 0;
            u.statsEnabled = false;
            u.hp = MAXHP;
            u.energy = 240;
            u.rage = 0;
            u.angle = 45;
            u.power = 65;
            u.lastPower = u.pendingPower = -1;
            u.face = u.x < W / 2 ? 1 : -1;
            u.walk = 0;
            u.attackTicks = 0;
            u.slope = 0;
            u.heals = 5;
            u.flashTicks = u.landingTicks = 0;
            u.dead = false;
            u.deathX = u.deathY = 0;
            refreshAim(u);
        }
        clear();
        if (combatObserver != null)
            combatObserver.reset();
    }

    void clear() {
        angelShot = 0;
        angelFired = false;
        for (int i = 0; i < units.length; i++)
            units[i].angelHolding = 0;
        piercingShot = nuclearShot = false;
        for (int i = 0; i < 6; i++)
            units[i].flightAim = false;
        freezeShot = false;
        botPhase = 0;
        botPowQueued = false;
        sequentialAttack = false;
        usedProps = usedPropCount = 0;
        extra = boost = 0;
        triple = pow = fly = charging = false;
    }

    // HF42: winner is latched only when the current action and death scene are
    // finished.
    // Reuse existing winner/settle snapshot fields, preserving wire layout.
    static final int RESULT_DELAY_TICKS = 61;

    boolean ending() {
        return !over && winner >= 0;
    }

    void finishMatch(int side) {
        if (over || ending())
            return;
        if (combatObserver != null)
            combatObserver.endTurn();
        finishPower();
        winner = side;
        charging = pendingNext = false;
        settle = RESULT_DELAY_TICKS;
    }

    boolean busy() {
        return ballCount > 0 || bursts > 0 || settle > 0 || ending() || dungeonStage == 2 && AntCaveRules.dying(this);
    }

    boolean input() {
        return units[active].hp > 0 && !units[active].dead && !(TribalRules.active(this) && tribalFx > 0) && units[active].frozen != 2 && !over && !pendingNext
                && !busy() && !PetCombat.waiting(this) && !PetSpecialSkills.blocked(units[active])
                && !AntCaveRules.dying(this) && !AntCaveRules.introducing(this) && !AntCaveRules.summoning(this)
                && (humanTurn() || botActing);
    }

    static int clamp(int value, int low, int high) {
        return Math.max(low, Math.min(high, value));
    }

    static int sin(int angle) {
        angle %= 360;
        if (angle < 0)
            angle += 360;
        return angle <= 90 ? SIN[angle]
                : angle <= 180 ? SIN[180 - angle] : angle <= 270 ? -SIN[angle - 180] : -SIN[360 - angle];
    }

    static int cos(int angle) {
        return sin(90 + angle);
    }

    static int minLocalAngle(Unit u) {
        return u.flightAim || u.angelHolding > 0 ? 0 : weaponMinAngle(u.weapon);
    }

    static int maxLocalAngle(Unit u) {
        return u.flightAim || u.angelHolding > 0 ? 90 : weaponMaxAngle(u.weapon);
    }

    static int minAimAngle(Unit u) {
        return minLocalAngle(u) + u.slope * u.face;
    }

    static int maxAimAngle(Unit u) {
        return maxLocalAngle(u) + u.slope * u.face;
    }

    static int aimAngle(Unit u, int local) {
        return clamp(local, minLocalAngle(u), maxLocalAngle(u)) + u.slope * u.face;
    }

    static int aimAngle(Unit u) {
        return aimAngle(u, u.angle);
    }

    static int aimCos(Unit u) {
        return cos(aimAngle(u)) * u.face;
    }

    static int aimSin(Unit u) {
        return sin(aimAngle(u));
    }

    static int launchBaseY(Unit u) {
        if (u.angelHolding > 0)
            return u.y - 14;
        return u.y - (u.npc == 3 ? 59 : isThrown(u.weapon) ? (u.weapon == 3 ? 11 : 6) : 14);
    }

    // Face-local anchor: recompute from the unit, never from screen coordinates.
    static int guideOriginX(Unit u) {
        return u.x + u.face * 6;
    }

    static int guideOriginY(Unit u) {
        return u.y - 16;
    }

    static int aimPointX(Unit u, int distance) {
        return guideOriginX(u) + aimCos(u) * distance / 1024;
    }

    static int aimPointY(Unit u, int distance) {
        return guideOriginY(u) - aimSin(u) * distance / 1024;
    }

    void refreshAim(Unit u) {
        if (ground.solid(u.x - 2, u.y + 1) || ground.solid(u.x + 2, u.y + 1)) {
            int left = ground.surface(u.x - 6, Math.max(0, u.y - 18)),
                    right = ground.surface(u.x + 6, Math.max(0, u.y - 18));
            // Do not interpret a missing ledge or a different floor as a slope.
            if (left < H && right < H && Math.abs(left - u.y) <= 20 && Math.abs(right - u.y) <= 20) {
                int rise = left - right, dy = Math.abs(rise), best = 0, error = 999999;
                for (int angle = 0; angle <= 65; angle++) {
                    int cross = Math.abs(dy * SIN[90 - angle] - 12 * SIN[angle]);
                    if (cross < error) {
                        error = cross;
                        best = angle;
                    }
                }
                u.slope = rise < 0 ? -best : best;
            }
        }
        u.angle = clamp(u.angle, minLocalAngle(u), maxLocalAngle(u));
    }

    void adjustAngle(int delta) {
        if (TribalRules.active(this) && units[active].npc == 0 && TribalRules.alive(this, TribalRules.CHAIN))
            return;
        Unit u = units[active];
        refreshAim(u);
        u.angle = clamp(u.angle + delta, minLocalAngle(u), maxLocalAngle(u));
    }

    int guideDistance(Unit u) {
        for (int distance = 4; distance <= AIM_RAY_LENGTH; distance++)
            if (ground.solid(aimPointX(u, distance), aimPointY(u, distance)))
                return distance;
        return AIM_RAY_LENGTH;
    }

    boolean minorNpc(Unit u) {
        return dungeonStage > 0
                && (u.npc == 1 || u.npc == 2 || u.npc == TribalRules.SPEAR || u.npc == TribalRules.JAVELIN);
    }

    boolean blockedStep(int from, int to, int except, int radius) {
        for (int i = 0; i < unitCount; i++)
            if (i != except && units[i].hp > 0) {
                if (minorNpc(units[except]) && units[i].npc > 0 && units[i].team == units[except].team)
                    continue;
                int before = Math.abs(from - units[i].x), after = Math.abs(to - units[i].x);
                if (after < radius && after <= before)
                    return true;
            }
        return false;
    }

    boolean occupied(int x, int except, int radius) {
        for (int i = 0; i < unitCount; i++)
            if (i != except && units[i].hp > 0 && Math.abs(x - units[i].x) < radius)
                return true;
        return false;
    }

    void move(int dir) {
        if (!input())
            return;
        Unit u = units[active];
        u.face = dir;
        refreshAim(u);
        if(PetCombat.movingBlocked(u))return;
        int nx = u.x + dir;
        if (u.energy < 2 || nx < 12 || nx >= W - 12 || (u.pet==null||u.pet.full.phaseLeft<=0)&&blockedStep(u.x, nx, active, 20))
            return;
        int rise = 0;
        while ((u.pet==null||u.pet.full.phaseLeft<=0)&&rise < 6 && (ground.solid(nx - 2, u.y - rise - 1) || ground.solid(nx + 2, u.y - rise - 1)))
            rise++;
        if (rise >= 6)
            return;
        u.x = nx;
        PetCombat.moved(u);
        u.y -= rise;
        u.energy -= 2;
        u.walk++;
        refreshAim(u);
        if (SulanRules.active(this))
            SulanRules.updateFacing(this);
    }

    static int propCost(int id) {
        return id == 0 || id == 1 ? 110 : id == 2 ? 90 : id == 3 || id == 4 ? 150 : 0;
    }

    boolean prop(int id) {
        if (!input() || id < 0 || id > 5 || BattleProps.propBlocked(this,id))
            return false;
        Unit u = units[active];
        int cost = propCost(id);
        if (id==4&&PetSpecialSkills.noFly(u))return false;
        if (u.energy < cost || freezeShot && (id == 0 || id == 1 || id == 2 || id == 4 || id == 5))
            return false;
        if (id == 0) {
            if (extra > 2)
                return false;
            extra += 2;
            fly = false;
        } else if (id == 1) {
            if (triple)
                return false;
            triple = true;
            fly = false;
        } else if (id == 2) {
            if (boost >= 100)
                return false;
            boost += 50;
            fly = false;
        } else if (id == 3) {
            if (u.hp == u.maxHp || u.heals <= 0)
                return false;
            u.hp = Math.min(u.maxHp, u.hp + DungeonBalance.heal10(u));
            u.heals--;
        } else if (id == 4) {
            if (u.flyCooldown > 0 || piercingShot || nuclearShot)
                return false;
            u.flyCooldown = 3;
            freezeShot = false;
            extra = boost = 0;
            triple = pow = false;
            fly = true;
        } else if (id == 5) {
            if (pow || nuclearShot || u.rage < 100 || PetFullCombat.noPow(u))
                return false;
            u.rage = 0;
            pow = true;
            fly = false;
        } else if (id == 6) {
            if (extra > 2)
                return false;
            extra++;
            fly = false;
        } else if (id >= 7 && id <= 10) {
            int amount = (11 - id) * 10;
            if (boost + amount > 100)
                return false;
            boost += amount;
            fly = false;
        } else
            return false;
        u.energy -= cost;PetSpecialSkills.usedItem(u);
        u.flightAim = fly;
        refreshAim(u);
        if (id != 5 || pow) {
            u.flashTicks = 36;
            u.lastBuff = id;
        }
        if (id == 5 && !pow) {
            usedProps &= ~(1 << 5);
            for (int i = usedPropCount - 1; i >= 0; i--)
                if (usedPropHistory[i] == 5) {
                    for (int j = i; j < usedPropCount - 1; j++)
                        usedPropHistory[j] = usedPropHistory[j + 1];
                    usedPropCount--;
                    break;
                }
        } else {
            usedProps |= 1 << id;
            if (usedPropCount < usedPropHistory.length)
                usedPropHistory[usedPropCount++] = id;
        }
        return true;
    }

    boolean changeWeapon(int id) {
        if (!input() || charging || !WeaponCatalog.valid(id) || BattleProps.exclusiveUsed(this)) return false;
        ItemRules.weapon(units[active],id); return true;
    }

    boolean ally(int actor, int other) {
        return actor == other || teams && units[actor].team == units[other].team;
    }

    boolean item(int slot) {
        if (!input() || charging || slot < 0 || slot >= 4)
            return false;
        Unit u = units[active];
        int id = slot==3?u.auxiliary:u.kit[slot];
        if (!BattleProps.valid(id) || (u.itemUsed & (1 << slot)) != 0 || u.energy < ITEM_COST[id]
                || BattleProps.blocked(this, active, id) != null)
            return false;
        int stockIndex = -1;
        if (AngelRules.stock(id) && !AngelRules.is(id) && id != BattleProps.NUCLEAR) {
            stockIndex = AngelRules.index(id);
            if (angelSpending != null && !angelSpending.consume(active, id))
                return false;
        }
        if (id == 0) {
            if (u.invisible > 0)
                return false;
            u.invisible = 2;
        } else if (id == 1) {
            if (freezeShot || fly || bursts > 0 || piercingShot || nuclearShot || u.attackBuff > 0)
                return false;
            freezeShot = true;
            extra = boost = 0;
            triple = pow = false;
            u.assist = false;
        } else if (id == 2) {
            boolean hurt = false;
            for (int i = 0; i < unitCount; i++)
                if (units[i].hp > 0 && ally(active, i) && units[i].hp < units[i].maxHp)
                    hurt = true;
            if (!hurt)
                return false;
            for (int i = 0; i < unitCount; i++)
                if (units[i].hp > 0 && ally(active, i)) {
                    units[i].hp = Math.min(units[i].maxHp, units[i].hp + DungeonBalance.heal10(units[i]));
                    if (units[i].npc == TribalRules.BEAN) {
                        units[i].flashTicks = 36;
                        units[i].lastBuff = 13;
                    }
                }
        } else if (id == 3) {
            boolean visible = false;
            for (int i = 0; i < unitCount; i++)
                if (units[i].hp > 0 && ally(active, i) && units[i].invisible == 0)
                    visible = true;
            if (!visible)
                return false;
            for (int i = 0; i < unitCount; i++)
                if (units[i].hp > 0 && ally(active, i))
                    units[i].invisible = Math.max(2, units[i].invisible);
        } else if (id == 4) {
            if (u.assist || fly || freezeShot)
                return false;
            u.assist = true;
        } else if (id == 5) {
            if (u.rage >= 100)
                return false;
            u.rage = Math.min(100, u.rage + 50);
        } else if (!BattleProps.apply(this, id))
            return false;
        if (stockIndex >= 0)
            u.angelCounts[stockIndex]--;
        if (id != BattleProps.HOLY)
            u.propHeal = 0;
        u.energy -= ITEM_COST[id];PetSpecialSkills.usedItem(u);
        u.itemUsed |= 1 << slot;
        if(AngelRules.stock(id))u.propCooldown[id]=2;
        // Activation flash is distinct from the later impact effect (21..26).
        u.flashTicks = 36;
        u.lastBuff = id >= 10 ? 40 + id : 11 + id;
        usedProps |= 1 << (11 + id);
        if (usedPropCount < usedPropHistory.length)
            usedPropHistory[usedPropCount++] = 11 + id;
        return true;
    }

    void charge() {
        if (input() && !charging) {
            refreshAim(units[active]);
            charging = true;
            chargeDir = 1;
            units[active].power = 0;
        }
    }

    void fire() {
        if (!input())
            return;
        int shotItem = angelShot > 0 ? angelShot : nuclearShot ? BattleProps.NUCLEAR : 0;
        if (shotItem > 0 && !angelFired) {
            int index = AngelRules.index(shotItem);
            if (units[active].angelCounts[index] < 1
                    || angelSpending != null && !angelSpending.consume(active, shotItem))
                return;
            units[active].angelCounts[index]--;
            angelFired = true;
        }
        refreshAim(units[active]);
        if (combatObserver != null)
            combatObserver.fire();
        if (shotObserver != null)
            shotObserver.beforeShot();
        charging = false;
        PetCombat.fired(this);
        units[active].pendingPower = units[active].power;
        sequentialAttack = extra > 0;
        bursts = 1 + extra;
        if(units[active].pet!=null&&units[active].pet.full.bonusShots>0){bursts=Math.max(bursts,units[active].pet.full.bonusShots);units[active].pet.full.bonusShots=0;}
        burstDelay = angelShot > 0 || freezeShot || isThrown(units[active].weapon) ? THROW_WINDUP : 0;
        if (pow)
            units[active].rage = 0;
        else
            units[active].rage = Math.min(100, units[active].rage + 10);
    }

    void pass() {
        if (input()) {
            PetFullPassiveRules.pass(units[active]);
            next();
        }
    }

    void tickVisuals() {
        PetCombat.tick(this);
        for (int i = 0; i < unitCount; i++) {
            if (units[i].attackTicks > 0)
                units[i].attackTicks--;
            if (units[i].flashTicks > 0)
                units[i].flashTicks--;
            if (units[i].landingTicks > 0)
                units[i].landingTicks--;
            if (units[i].aegisTicks > 0)
                units[i].aegisTicks--;
            if (units[i].guardTicks > 0)
                units[i].guardTicks--;
        }
        for (int i = damagePopupCount - 1; i >= 0; i--)
            if (++damagePopups[i].age >= 42) {
                for (int j = i + 1; j < damagePopupCount; j++)
                    damagePopups[j - 1] = damagePopups[j];
                damagePopups[--damagePopupCount] = null;
            }
        for (int i = blastCount - 1; i >= 0; i--) {
            blasts[i].time++;
            if (blasts[i].time > PetProjectileData.lifetime(blasts[i].petSkill)) {
                blasts[i] = blasts[--blastCount];
                blasts[blastCount] = null;
            }
        }
    }

    void tick() {
        if (combatObserver != null)
            combatObserver.tick();
        ageTrails();
        tickVisuals();
        if (over || pendingNext)
            return;
        if(PetCombat.advance(this))return;
        if (ending()) {
            if (--settle <= 0) {
                settle = 0;
                over = true;
                winSerial++;
            }
            return;
        }
        if (TribalRules.active(this) && tribalFx > 0) {
            TribalRules.tickEffect(this);
            return;
        }
        if (SulanRules.active(this) && !sulanExternalClock)
            SulanRules.ambient(this);
        if (AntCaveRules.antOpening(this)) {
            if (++botPhase >= AntCaveRules.ANT_INTRO_END)
                botPhase = 0;
            return;
        }
        if (AntCaveRules.introducing(this)) {
            AntCaveRules.tickQueenIntro(this);
            return;
        }
        if (AntCaveRules.summoning(this)) {
            AntCaveRules.tickReinforcements(this);
            return;
        }
        if (AntCaveRules.dying(this)) {
            if (++botPhase >= AntCaveRules.DEATH_END)
                finishMatch(AntCaveRules.firstAlly(this) >= 0 ? 0 : 2);
            return;
        }
        if (!busy() && units[active].frozen == 2
                && !(dungeonStage > 0 && units[active].npc > 0 && units[active].npc < 3)) {
            if (--countdown <= 0)
                next();
            return;
        }
        for (int n = 0; n < unitCount; n++) {
            Unit u = units[n];
            if (u.hp <= 0 || TribalRules.active(this) && TribalRules.perched(this, u))
                continue;
            if (!ground.solid(u.x - 2, u.y + 1) && !ground.solid(u.x + 2, u.y + 1)) {
                u.vy += 44;
                int dy = Math.max(1, u.vy / 256), surface = ground.surface(u.x, u.y + 1);
                u.y = Math.min(surface, u.y + dy);
                if (u.y == surface)
                    u.vy = 0;
                if (u.y > H + 20) {
                    if (u.god) {
                        spawn(n, n, unitCount > 6 ? 6 : unitCount);
                        u.vy = 0;
                    } else {
                        u.hp = 0;
                        markFallen(u);
                    }
                }
            } else
                u.vy = 0;
            refreshAim(u);
        }
        boolean wasBusy = busy();
        cancelDeadVolley();
        if (bursts > 0 && --burstDelay <= 0) {
            // Reserve space for the complete volley, never silently lose a ray.
            if (ballCount + (triple ? 3 : 1) <= balls.length) {
                emit();
                bursts--;
                burstDelay = BURST_INTERVAL_TICKS;
            } else
                burstDelay = 1;
        }
        for (int sub = 0, steps = flightSubsteps(); sub < steps; sub++)
            for (int i = ballCount - 1; i >= 0; i--) {
                Ball b = balls[i];
                if (sub == 0 && !b.fly && !b.freeze)
                    stampTrail(b);
                b.age++;
                if (b.homing && (units[enemyOf(b.owner)].hp <= 0 || ally(b.owner, enemyOf(b.owner))))
                    b.homing = false;
                if (b.petSkill==1297) {
                    // Straight beam retains the launch direction and crosses terrain.
                } else if (b.homing) {
                    Unit target = units[enemyOf(b.owner)];
                    int dx = target.x * 256 - b.x, dy = targetY(target) * 256 - b.y;
                    int len = Math.max(1, (int) Math.sqrt((double) dx * dx + (double) dy * dy));
                    b.vx = dx * 1800 / len;
                    b.vy = dy * 1800 / len;
                } else {
                    accelerateBall(b);
                    if (b.guided)
                        guide(b);
                }
                int oldX = b.x, oldY = b.y;
                b.x += b.vx / 4;
                b.y += b.vy / 4;
                int shield = AegisRules.intercept(this, b, oldX, oldY);
                if (shield >= 0) {
                    impact(b, shield);
                    removeBall(i);
                    continue;
                }
                int x = b.x / 256, y = b.y / 256;
                boolean hit = b.petSkill!=1297&&!b.homing && ground.solid(x, y);
                if(PetSpecialSkills.cloneHit(this,b,x,y))hit=true;
                if (!b.fly)
                    for (int n = 0; n < unitCount; n++) {
                        Unit u = units[n];
                        if ((u.hp > 0 || b.angel == 14 && u.dead && u.npc == 0) && (n != b.owner || b.age > 24)
                                && !(TribalRules.active(this) && TribalRules.payload(b.weapon) && units[b.owner].npc > 0
                                        && u.team == units[b.owner].team)
                                && (u.hp > 0 ? hitsUnit(u, x, y)
                                        : (x - u.deathX) * (x - u.deathX)
                                                + (y - u.deathY + 12) * (y - u.deathY + 12) < 100))
                            hit = true;
                    }
                if (hit) {
                    impact(b);
                    removeBall(i);
                } else if ((sequentialAttack && b.weapon != AntCaveRules.QUEEN_ARROW
                        && (x < viewX || x >= viewX + viewWidth || y < viewY || y >= viewY + viewHeight)) || x < -25
                        || x > W + 25 || y > H + 35 || b.age > 1600) {
                    if (b.sulanVictim >= 0)
                        impact(b);
                    else
                        PetCombat.missedPoint(this,b,x,y);
                    removeBall(i);
                }
            }
        // An impact may kill the shooter during this tick. Cancel only shots not yet launched.
        cancelDeadVolley();
        if (wasBusy && ballCount == 0 && bursts == 0 && settle <= 0) {
            settle = 24;
            for (int i = 0; i < damagePopupCount; i++)
                settle = Math.max(settle, 43 - damagePopups[i].age);
        }
        if (wasBusy)
            check();
        if (settle > 0) {
            if (--settle == 0) {
                check();
                if (over || ending() || pendingNext || TribalRules.active(this) && tribalFx > 0
                        || AntCaveRules.dying(this))
                    return;
                if (!SulanRules.npcTurn(this)) {
                    next();
                    return;
                }
            }
            if (!SulanRules.npcTurn(this))
                return;
        }
        if (busy()) {
            if (SulanRules.npcTurn(this))
                SulanRules.tickAI(this);
            return;
        }
        check();
        if (over || ending() || pendingNext || TribalRules.active(this) && tribalFx > 0 || AntCaveRules.dying(this))
            return;
        if ((dungeonStage == 0 && !laboratory || TribalRules.active(this)
                || dungeonStage > 0 && units[active].npc == 0)
                && (units[active].hp <= 0 || units[active].dead)) {
            next();
            return;
        }
        if (dungeonStage > 0 && !TribalRules.active(this) && units[active].hp <= 0 && units[active].npc > 0) {
            int peer = AntCaveRules.firstAnt(this, units[active].npc);
            if (peer < 0) {
                next();
                return;
            }
            active = peer;
        }
        if (!humanTurn()) {
            if (TribalRules.active(this) && units[active].npc > 0)
                TribalRules.tickAI(this);
            else
                botTurn();
            return;
        }
        if (charging) {
            Unit u = units[active];
            u.power += chargeDir;
            if (u.power >= 100) {
                u.power = 100;
                chargeDir = -1;
            } else if (u.power <= 0) {
                u.power = 0;
                charging = false;
                next();
            }
            return;
        }
        if (--countdown <= 0)
            next();
    }

    static int ballFrame(Ball b) {
        if (nativeWeapon(b.weapon)) {
            if (directionalProjectile(b.weapon, b.powered)) {
                int direction = visualFrame(b);

                if (b.weapon == 2)
                    direction = (direction + 11) % 16;

                return direction / 2;
            }

            int frame = projectileSpinStep(b.weapon, b.powered) == 10
                    ? b.age / 10 % 16 / 2
                    : b.age / 8 % 8;

            return b.vx < 0 ? (8 - frame) % 8 : frame;
        }

        if (b.weapon != 6)
            return b.age / 8 % 8;

        int ax = Math.abs(b.vx), ay = Math.abs(b.vy);

        if (ax > ay * 2)
            return b.vx > 0 ? 0 : 4;

        if (ay > ax * 2)
            return b.vy < 0 ? 2 : 6;

        return b.vx > 0
                ? (b.vy < 0 ? 1 : 7)
                : (b.vy < 0 ? 3 : 5);
    }

    void guide(Ball b) {
        int best = -1;
        long distance = 100L * 100 * 256 * 256;
        for (int i = 0; i < unitCount; i++)
            if (units[i].hp > 0 && !ally(b.owner, i)) {
                long dx = units[i].x * 256L - b.x, dy = targetY(units[i]) * 256L - b.y, d = dx * dx + dy * dy;
                if (d < distance) {
                    distance = d;
                    best = i;
                }
            }
        if (best < 0)
            return;
        Unit t = units[best];
        int dx = t.x * 256 - b.x, dy = targetY(t) * 256 - b.y,
                len = Math.max(1, (int) Math.sqrt((double) dx * dx + (double) dy * dy));
        int speed = Math.max(500, (int) Math.sqrt((double) b.vx * b.vx + (double) b.vy * b.vy));
        b.vx += (dx * speed / len - b.vx) / 12;
        b.vy += (dy * speed / len - b.vy) / 12;
    }

    void stampTrail(Ball b) {
        if (b.fly || b.freeze || b.nuclear || b.angel > 0)
            return;
        if (trailCount == TRAIL_CAPACITY)
            return;
        int i = trailCount++;
        trailX[i] = b.x;
        trailY[i] = b.y;
        trailWeapon[i] = b.weapon;
        trailFrame[i] = b.weapon == AntCaveRules.QUEEN_ARROW ? 0 : visualFrame(b);
        trailPowered[i] = b.powered;
        trailAge[i] = 0;
        // Original particle lifetimes: brick 0.2s, dart/electric/grenade 0.5s.
        // Sample once per 30Hz game tick; retained positions follow the real arc.
        trailLife[i] = b.weapon == 3 ? 6 : 15;
    }

    void ageTrails() {
        int count = 0;
        for (int i = 0; i < trailCount; i++)
            if (++trailAge[i] < trailLife[i]) {
                if (count != i) {
                    trailX[count] = trailX[i];
                    trailY[count] = trailY[i];
                    trailWeapon[count] = trailWeapon[i];
                    trailFrame[count] = trailFrame[i];
                    trailAge[count] = trailAge[i];
                    trailLife[count] = trailLife[i];
                    trailPowered[count] = trailPowered[i];
                }
                count++;
            }
        trailCount = count;
    }

    void removeBall(int i) {
        if (combatObserver != null)
            combatObserver.resolved(balls[i]);
        balls[i] = balls[--ballCount];
        balls[ballCount] = null;
    }

    Ball make(int angle, int power) {
        return make(angle, power, 0);
    }

    Ball make(int angle, int power, int rayOffset) {
        Unit u = units[active];
        angle = aimAngle(u, angle) + rayOffset;
        int cs = cos(angle) * u.face, sn = sin(angle);
        Ball b = new Ball();
        b.x = u.x * 256 + cs * 4;
        b.y = launchBaseY(u) * 256 - sn * 4;
        if (angelShot > 0 || freezeShot || isThrown(u.weapon)) {
            b.x = u.x * 256;
            b.y = launchBaseY(u) * 256;
        }
        b.angel = angelShot;
        b.owner = active;
        b.fly = fly;
        b.homing = cheatAim && active == 0 && !fly && !freezeShot;
        b.guided = u.assist && !fly && !freezeShot;
        b.freeze = freezeShot;
        b.powered = pow;
        b.pierce = piercingShot;
        b.nuclear = nuclearShot;
        b.weapon = u.npc == 3 ? AntCaveRules.QUEEN_ARROW : u.weapon;
        b.radius = pow ? Math.max(20, baseRadius(u.weapon) + 5) : baseRadius(u.weapon);
        int speed = pcProjectile(b) ? pcSpeed(power, gravity(b)) : (25 + power * 2) * 256 / 24;
        b.vx = cs * speed / 1024;
        b.vy = -sn * speed / 1024;
        if (b.weapon == AntCaveRules.QUEEN_ARROW) {
            Unit target = units[enemyOf(active)];
            int steps = 420;
            b.vx = (target.x * 256 - b.x) * 4 / steps;
            b.vy = (targetY(target) * 256 - b.y) * 4 / steps - gravity(b) * (steps + 1) / 2;
        }
        if (b.nuclear)
            b.radius = 60;
        if (b.angel > 0) {
            b.radius = 32;
            b.homing = b.guided = false;
        }
        int base = baseDamage(u.weapon) + u.attackBonus + u.attackBuff + (u.angelSlayActive?Math.min(1000,Math.max(0,baseDamage(u.weapon)+u.attackBonus)/2):0);
        b.damage = CombatBalance.projectileDamage(base, boost, triple, extra, pow, dungeonStage == 0 && u.statsEnabled);
        if (b.guided)
            b.damage = b.damage / 2;
        b.damage=PetCombat.outgoing(this,active,b.damage);
        PetCombat.projectile(this,b);
        return b;
    }

    private void cancelDeadVolley() {
        Unit u = units[active];
        if (u.hp > 0 && !u.dead) return;
        bursts = burstDelay = 0;
        charging = botPowQueued = false;
        u.attackTicks = 0;
    }

    void emit() {
        int first = ballCount;
        Unit u = units[active];
        refreshAim(u);
        u.attackTicks = 8;
        for (int n = triple ? -1 : 0; n <= (triple ? 1 : 0); n++)
            if (ballCount < balls.length)
                balls[ballCount++] = (u.npc == 0 && !fly && !freezeShot ? make(u.angle, u.power, n * TRIPLE_SPREAD)
                        : make(u.angle + n * 7, u.power));
        for (int i = first; i < ballCount; i++)
            balls[i].launchSerial = shotSerial + 1;
        if (combatObserver != null)
            combatObserver.volley(first, ballCount - first);
        shotSerial++;
    }

    void impact(Ball b) { impact(b, -1); }

    void impact(Ball b, int shieldActor) {
        int x = b.x / 256, y = b.y / 256;
        if (b.angel > 0) {
            AngelRules.impact(this, b);
            return;
        }
        if (b.fly) {
            int surface = ground.surface(x, Math.max(0, y - 18));
            if (surface < H && x > 12 && x < W - 12) {
                units[b.owner].x = x;
                units[b.owner].y = surface;
                units[b.owner].vy = 0;
                units[b.owner].landingTicks = 32;
                if (SulanRules.active(this))
                    SulanRules.updateFacing(this);
            }
            return;
        }
        if (b.freeze) {
            PetCombat.impactPoint(this,b,x,y);
            if (SulanRules.active(this))
                SulanRules.extinguish(this, x, y);
            Blast ice = new Blast();
            ice.freeze = true;
            ice.x = x;
            ice.y = y;
            ice.weapon = b.weapon;
            if (blastCount < blasts.length)
                blasts[blastCount++] = ice;
            boolean aegisVisual = shieldActor >= 0;
            for (int i = 0; i < unitCount; i++) {
                Unit u = units[i];
                int dx = x - u.x, dy = y - targetY(u);
                if (i != shieldActor && u.hp > 0 && !ally(b.owner, i) && dx * dx + dy * dy < 31 * 31) {
                    if (AegisRules.block(u, b, x)) {
                        if (!aegisVisual) aegisVisual = AegisRules.outsideBlast(ice, b, u);
                        continue;
                    }
                    if(PetCombat.statusImmune(u))continue;
                    u.freezeTurns = 2;
                    u.frozen = 1;
                }
            }
            hitSerial++;
            return;
        }
        if(b.petSkill==91||b.petSkill==92)b.damage=PetCombat.seedAmount(b);
        trackProjectile(b);
        // HF29: a Sulan party salvo assigns one or more missiles to every living
        // player.
        // Apply that missile once to its assigned victim; no collateral double-hit on
        // nearby allies.
        int assigned = b.sulanVictim;
        if (assigned >= 0 && shieldActor < 0) {
            if (assigned >= unitCount)
                return;
            x = units[assigned].x;
            y = targetY(units[assigned]);
        }
        PetCombat.impactPoint(this,b,x,y);
        Blast fx = new Blast();
        fx.x = x;
        fx.y = y;
        fx.radius = b.radius;
        fx.powered = b.powered;
        fx.nuclear = b.nuclear;
        fx.owner = b.owner;
        fx.petSkill=b.petSkill;
        fx.weapon = b.weapon == AntCaveRules.QUEEN_ARROW ? 9 : b.weapon;
        if (blastCount < blasts.length)
            blasts[blastCount++] = fx;
        boolean aegisVisual = shieldActor >= 0;
        for (int i = 0; i < unitCount; i++) {
            Unit u = units[i];
            int dx = x - u.x, dy = y - targetY(u), dist = dx * dx + dy * dy, r = b.radius + (u.npc == 3 ? 45 : 23);
            if (i != shieldActor && u.hp > 0 && (assigned >= 0 ? i == assigned : dist < r * r)
                    && !(TribalRules.active(this) && units[b.owner].npc > 0 && u.team == units[b.owner].team)) {
                if(PetCombat.allyHit(this,b,i))continue;
                if (b.damage > 0 && AegisRules.block(u, b, x)) {
                    if (!aegisVisual) aegisVisual = AegisRules.outsideBlast(fx, b, u);
                    continue;
                }
                int damage = assigned >= 0 ? b.damage : b.damage * (100 - (int) Math.sqrt(dist) * 65 / r) / 100;
                boolean special = CombatBalance.special(this, b.owner, i, damage, b.x, b.y, b.age, b.launchSerial);
                damage = CombatBalance.damage(this, b.owner, i, damage, b.x, b.y, b.age, b.launchSerial, b.pierce);
                if(b.petSkill>0&&b.petSkill!=1297){special=true;int rawPet=b.damage*(100-(int)Math.sqrt(dist)*65/r)/100;damage=CombatBalance.critical(CombatBalance.mitigate(rawPet,CombatBalance.targetDefense(this,i),units[b.owner].luck),units[b.owner].luck);}
                if(b.petSkill==1297){special=false;int distance=Math.abs(x-units[b.owner].x);damage=CombatBalance.mitigate(b.damage*Math.max(0,100-distance*5/100)/100,CombatBalance.targetDefense(this,i),units[b.owner].luck);}
                damage=PetCombat.incoming(this,b.owner,i,damage,special);
                if (SulanRules.active(this))
                    damage = SulanRules.damage(this, b, i, damage);
                if (u.god)
                    damage = 0;
                if (damage > 0 && lightBotDamage(b.owner, i))
                    damage = Math.min(60, Math.max(1, damage / 10));
                if (u.freezeTurns > 0) {
                    u.freezeTurns = u.frozen = 0;
                    damage = damage / 2;
                }
                damage = CombatBalance.limitTurnDamage(this, b.owner, i, damage);
                BattleProps.guard(u, damage);
                damage = AngelRules.absorb(u, damage);
                if (lessonRules) {
                    if (i == 1 && lessonStep < 6)
                        damage = Math.min(damage, Math.max(0, u.hp - 350));
                    if (i == 0)
                        damage = Math.min(damage, Math.min(Math.max(1, u.maxHp / 5), Math.max(0, u.hp - 1)));
                }
                int hpBefore = u.hp;
                int received = Math.min(u.hp, damage);
                u.hp = Math.max(0, u.hp - damage);
                markFallen(u);
                PetCombat.received(this,b.owner,i,received);
                if (SulanRules.active(this))
                    SulanRules.hit(this, i, received);
                if (u.hp > 0 && u.npc >= 4) {
                    u.flashTicks = 24;
                    u.lastBuff = 0;
                }
                if (u.hp > 0 && u.npc == 3) {
                    botPhase = AntCaveRules.QUEEN_HIT;
                    u.flashTicks = 24;
                }
                if (!ally(b.owner, i)) {
                    this.damage[b.owner] += received;
                    if (u.hp == 0)
                        kills[b.owner]++;
                }
                u.rage = Math.min(100, u.rage + (received * 100 + u.maxHp - 1) / u.maxHp);
                fx.damage = damage;
                showDamage(u, damage, special, b.powered);
                if (combatObserver != null)
                    combatObserver.hit(b, i, received, special, hpBefore);
            }

        }
        if (SulanRules.active(this) && b.weapon == TribalRules.FIRE_SHOT)
            SulanRules.ignite(this, x);
        if (b.weapon == AntCaveRules.QUEEN_ARROW && fx.damage > 0)
            botPhase = AntCaveRules.QUEEN_SUCCESS;
        if (b.petSkill==0 && !lessonRules && !TribalRules.active(this) && !TribalRules.payload(b.weapon) && !unsafeBotLanding(b, x, y))
            ground.crater(x, y, Math.max(1, b.radius * 9 / 10));
        hitSerial++;
        if (combatObserver != null)
            combatObserver.resolved(b);
    }

    boolean lightBotDamage(int owner, int target) {
        Unit bot = units[owner];
        return dungeonStage > 0 && !bot.human && bot.team == 0 && units[target].team == 0
                && units[target].npc != TribalRules.BEAN;
    }

    boolean unsafeBotLanding(Ball b, int x, int y) {
        for (int i = 0; i < 6; i += 2) {
            Unit u = units[i];
            if (u.hp > 0 && lightBotDamage(b.owner, i) && Math.abs(x - u.x) < b.radius + 10
                    && Math.abs(y - u.y) < b.radius + 20)
                return true;
        }
        return false;
    }

    void markFallen(Unit u) {
        if (u.hp > 0 || u.dead || u.maxHp <= 0 || (TribalRules.active(this) && u.npc > 0)) return;
        u.hp = 0;
        u.dead = true;
        u.deathX = clamp(u.x, 12, W - 12);
        u.deathY = clamp(u.y, 40, H - 4);
    }

    void check() {
        if (laboratory)
            return;
        for (int i = 0; i < unitCount; i++)
            if (units[i].god && units[i].hp > 0 && !units[i].dead)
                units[i].hp = units[i].maxHp;
        if (over || ending())
            return;
        if (TribalRules.active(this)) {
            TribalRules.check(this);
            return;
        }
        boolean left = false, right = false;
        for (int i = 0; i < unitCount; i++) {
            Unit u = units[i];
            if (u.hp <= 0 && !u.dead && (dungeonStage == 0 || u.maxHp > 0)) {
                u.dead = true;
                u.deathX = clamp(u.x, 12, W - 12);
                u.deathY = clamp(u.y, 40, H - 4);
            }
            if (u.hp > 0) {
                if ((teams ? u.team : i) == 0)
                    left = true;
                else
                    right = true;
            }
        }
        // Allow already launched projectiles and impact settle to finish.
        // A dead shooter cannot launch further volleys (cancelled in tick).
        if (busy())
            return;
        if ((dungeonStage == 1 || dungeonStage == 2 && units[1].hp > 0) && turn > 200) {
            finishMatch(1);
            return;
        }
        if (dungeonStage == 2 && units[1].hp <= 0) {
            if (!AntCaveRules.dying(this)) {
                charging = pendingNext = false;
                botPhase = AntCaveRules.QUEEN_DEATH;
            }
            return;
        }
        // Ant waves are refilled by Dungeon780; only the actual kill goal is victory.
        if (dungeonStage == 1 && left && !right) {
            pendingNext = true;
            charging = false;
            return;
        }
        if (!left || !right)
            finishMatch(!left ? (!right ? 2 : 1) : 0);
    }

    void finishPower() {
        Unit u = units[active];
        if (u.pendingPower >= 0) {
            u.lastPower = u.pendingPower;
            u.pendingPower = -1;
        }
    }

    void next() {
        check();
        if (over || ending() || busy() || pendingNext || TribalRules.active(this) && tribalFx > 0
                || AntCaveRules.dying(this))
            return;
        if(PetCombat.deferAction(this))return;
        if (combatObserver != null && (units[active].pet==null||units[active].pet.endTurn!=turn))
            combatObserver.endTurn();
        PetCombat.end(this);
        if(PetCombat.waiting(this))return;
        check();if(over||ending())return;
        finishPower();
        if (deferNext) {
            pendingNext = true;
            charging = false;
            return;
        }
        Unit previous = units[active];
        if (previous.invisible > 0)
            previous.invisible--;
        if (previous.frozen == 2) {
            previous.freezeTurns = Math.max(0, previous.freezeTurns - 1);
            previous.frozen = previous.freezeTurns > 0 ? 1 : 0;
        }
        int next = active;
        if (TribalRules.active(this))
            next = TribalRules.nextActor(this, active);
        else if (dungeonStage > 0)
            next = AntCaveRules.nextActor(this, active);
        else
            do {
                next = (next + 1) % unitCount;
            } while (units[next].hp <= 0 || units[next].dead);
        beginTurn(PetFullCombat.nextActor(this,next));
    }

    void beginTurn(int actor) {
        botSupportTarget=-1;
        AngelRules.turn(this, actor);
        BattleProps.turn(this, actor);
        active = actor;
        turn++;
        if (combatObserver != null)
            combatObserver.turn(actor);
        for (int i = 0; i < pvpTurnDamage.length; i++)
            pvpTurnDamage[i] = 0;
        Unit u = units[active];
        PetCombat.turn(this,actor);
        u.energy = u.maxEnergy;PetFullCombat.energy(u);
        if (u.flyCooldown > 0)
            u.flyCooldown--;
        u.assist = false;
        if (u.frozen == 1)
            u.frozen = 2;
        countdown = u.frozen == 2 ? 30 : turnLimit;
        botWait = settle = 0;
        lastWind = wind;
        wind = rollWind();
        clear();
        if (TribalRules.active(this))
            TribalRules.beginTurn(this);
    }

    int error(int angle, int power) {
        Ball b = make(angle, power);
        Unit t = units[enemyOf(active)];
        int best = 999999;
        // Four-substep coarse samples for the AI; gameplay checks every substep.
        for (int n = 0; n < 360; n++) {
            advanceAimSample(b);
            int x = b.x / 256, y = b.y / 256, dx = x - t.x, dy = y - targetY(t);
            int distance = dx * dx + dy * dy;
            if (distance < best)
                best = distance;
            if (ground.solid(x, y)) {
                if (unsafeBotLanding(b, x, y))
                    return 999999;
                break;
            }
            if (x < 0 || x >= W || y > H + 20)
                break;
        }
        return best;
    }

    void aim() {
        Unit u = units[active];
        u.face = units[enemyOf(active)].x < u.x ? -1 : 1;
        refreshAim(u);
        int best = 999999, ba = u.angle, bp = 65;
        for (int a = minLocalAngle(u); a <= maxLocalAngle(u); a += 6)
            for (int p = 10; p <= 100; p += 5) {
                int score = error(a, p);
                if (score < best) {
                    best = score;
                    ba = a;
                    bp = p;
                }
            }
        int coarseA = ba, coarseP = bp;
        for (int a = Math.max(minLocalAngle(u), coarseA - 3); a <= Math.min(maxLocalAngle(u), coarseA + 3); a++)
            for (int p = Math.max(1, coarseP - 3); p <= Math.min(100, coarseP + 3); p++) {
                int score = error(a, p);
                if (score < best) {
                    best = score;
                    ba = a;
                    bp = p;
                }
            }
        u.angle = clamp(ba + (dungeonStage > 0 ? 0 : rand(3) - 1), minLocalAngle(u), maxLocalAngle(u));
        u.power = Math.max(1, Math.min(100, bp + (dungeonStage > 0 ? 0 : rand(3) - 1)));
    }

    int botPositionScore(int x, int y) {
        Unit enemy = units[enemyOf(active)];
        int distance = Math.abs(x - enemy.x);
        return Math
                .abs(distance
                        - (units[active].botStyle >= 0
                                ? (units[active].botStyle == 0 ? 220
                                        : units[active].botStyle == 1 ? 125 : units[active].botStyle == 2 ? 185 : 205)
                                : 170))
                + Math.max(0, y - enemy.y) * 2 + (distance < 65 ? 400 : 0) + (x < 30 || x > W - 30 ? 120 : 0);
    }

    boolean botFlight() {
        Unit u = units[active];
        if (u.energy < 150)
            return false;
        int best = botPositionScore(u.x, u.y) - 25, angle = u.angle, power = u.power, face = u.face;
        boolean found = false, oldFly = fly;
        fly = true;
        for (int direction = -1; direction <= 1; direction += 2) {
            u.face = direction;
            for (int a = minLocalAngle(u); a <= maxLocalAngle(u); a += 6)
                for (int p = 32; p <= 96; p += 8) {
                    Ball b = make(a, p);
                    int landingX = -1, landingY = 0;
                    for (int step = 0; step < 1200; step++) {
                        advanceBallistic(b);
                        int x = b.x / 256, y = b.y / 256;
                        if (x < 12 || x >= W - 12 || y > H + 20)
                            break;
                        if (ground.solid(x, y)) {
                            int floor = ground.surface(x, Math.max(0, y - 18));
                            if (floor < H && !occupied(x, active, 35)) {
                                landingX = x;
                                landingY = floor;
                            }
                            break;
                        }
                    }
                    if (landingX >= 0 && Math.abs(landingX - u.x) > 35) {
                        int score = botPositionScore(landingX, landingY);
                        if (score < best) {
                            best = score;
                            angle = a;
                            power = p;
                            face = direction;
                            found = true;
                        }
                    }
                }
        }
        fly = oldFly;
        u.face = face;
        if (!found)
            return false;
        if (!prop(4))
            return false;
        u.angle = angle;
        u.power = power;
        return true;
    }

    void npcTurn() {
        Unit u = units[active], enemy = units[enemyOf(active)];
        botWait++;
        botActing = true;
        try {
            if (u.npc == 3 && dungeonStage == 2 && botWait == 1 && queenShots >= 2) {
                queenShots = 0;
                botPhase = AntCaveRules.REINFORCEMENTS;
                return;
            }
            if (u.npc == 3)
                botPhase = botWait >= 24 && botWait < 65 ? AntCaveRules.QUEEN_THREAT : 0;
            else if (botWait < 44)
                botPhase = dungeonStage == 2 ? AntCaveRules.GUARD_LINES[(turn + active) % 3]
                        : dungeonStage == 1 && turn == 1 && botWait <= 30 ? AntCaveRules.QUEEN_WARNING
                                : AntCaveRules.ANT_LINES[(turn + active / 2) % 3];
            else
                botPhase = 0;
            if (u.npc < 3 && dungeonStage > 0) {
                antGroupTurn(u.npc);
                return;
            }
            if (u.npc < 3 && botWait < 45 && Math.abs(u.x - enemy.x) > 28)
                move(enemy.x < u.x ? -1 : 1);
            if (botWait == 46 && u.npc < 3) {
                u.face = enemy.x < u.x ? -1 : 1;
                if (Math.abs(u.x - enemy.x) < 40 && Math.abs(u.y - enemy.y) < 24)
                    u.attackTicks = 18;
                else
                    next();
            } else if (u.npc < 3 && botWait == 56 && u.attackTicks > 0) {
                if (Math.abs(u.x - enemy.x) < 40 && Math.abs(u.y - enemy.y) < 24) {
                    int raw = Math.max(1, baseDamage(u.weapon) + u.attackBonus), target = enemyOf(active);
                    boolean special = CombatBalance.special(this, active, target, raw, enemy.x, enemy.y, 0);
                    int hit = CombatBalance.damage(this, active, target, raw, enemy.x, enemy.y, 0);
                    int hpBefore = enemy.hp;
                    BattleProps.guard(enemy, hit);
                    hit = AngelRules.absorb(enemy, hit);
                    enemy.hp = Math.max(0, enemy.hp - hit);
                    markFallen(enemy);
                    showDamage(enemy, hit, special);
                    if (combatObserver != null)
                        combatObserver.strike(active, target, Math.min(hpBefore, hit), special, hpBefore);
                    damage[active] += hit;
                    if (enemy.hp == 0)
                        kills[active]++;
                }
            } else if (u.npc < 3 && botWait >= 64) {
                next();
            } else if (botWait == 46) {
                if (u.npc == 3) {
                    u.angle = maxLocalAngle(u);
                    u.power = 85;
                    u.face = enemy.x < u.x ? -1 : 1;
                } else
                    aim();
                charging = true;
            }
            if (botWait >= 65 && charging) {
                charging = false;
                queenShots++;
                fire();
            }
        } finally {
            botActing = false;
        }
    }

    void antGroupTurn(int color) {
        if (botWait >= 64) {
            next();
            return;
        }
        for (int i = 0; i < unitCount; i++) {
            Unit ant = units[i];
            if (ant.npc != color || ant.hp <= 0)
                continue;
            if (ant.frozen > 0) {
                if (botWait == 63) {
                    ant.freezeTurns = Math.max(0, ant.freezeTurns - 1);
                    ant.frozen = ant.freezeTurns > 0 ? 1 : 0;
                }
                continue;
            }
            int target = enemyOf(i);
            Unit enemy = units[target];
            if (enemy.hp <= 0 || ally(i, target))
                continue;
            int dx = enemy.x - ant.x;
            ant.face = dx < 0 ? -1 : 1;
            if (botWait < 45 && Math.abs(dx) > 35)
                stepAnt(i);
            if (botWait == 46 && antInRange(ant, enemy))
                ant.attackTicks = 18;
            if (botWait == 56 && ant.attackTicks > 0 && antInRange(ant, enemy)) {
                int raw = Math.max(1, baseDamage(ant.weapon) + ant.attackBonus);
                boolean special = CombatBalance.special(this, i, target, raw, enemy.x, enemy.y, 0);
                int hit = Math.min(enemy.hp, CombatBalance.damage(this, i, target, raw, enemy.x, enemy.y, 0));
                BattleProps.guard(enemy, hit);
                hit = AngelRules.absorb(enemy, hit);
                int hpBefore = enemy.hp;
                enemy.hp = Math.max(0, enemy.hp - hit);
                markFallen(enemy);
                showDamage(enemy, hit, special);
                damage[i] += hit;
                if (combatObserver != null)
                    combatObserver.strike(i, target, hit, special, hpBefore);
                if (enemy.hp == 0)
                    kills[i]++;
            }
        }
    }

    boolean antInRange(Unit ant, Unit enemy) {
        return Math.abs(ant.x - enemy.x) < 40 && Math.abs(ant.y - enemy.y) < 24;
    }

    void stepAnt(int actor) {
        Unit ant = units[actor];
        int x = ant.x + ant.face;
        if (x < 12 || x >= W - 12 || blockedStep(ant.x, x, actor, 23))
            return;
        int y = ground.surface(x, Math.max(0, ant.y - 5));
        if (y >= H || y - ant.y > 8)
            return;
        ant.x = x;
        ant.y = y;
        ant.walk++;
        refreshAim(ant);
    }

    static void botKit(Unit u, int id) {
        for (int a = 0; a < AngelRules.COUNT; a++)
            u.angelCounts[a] = 1;
        for (int k = 0; k < 3; k++)
            u.kit[k] = BotRoster.item(id, k);
    }

    static int botDifficulty(Unit u) {
        return u.botStyle==4?4:clamp((Progression.level(u.experience) - 1) / 15, 0, 4);
    }

    boolean botItem(int id, int reserve) {
        Unit u = units[active];
        if (u.energy < ITEM_COST[id] + reserve)
            return false;
        for (int k = 0; k < 4; k++)
            if ((k==3?u.auxiliary:u.kit[k]) == id && item(k))
                return true;
        return false;
    }

    void botSupport() {
        if(BotSupportAI.support(this))return;
        Unit u = units[active], enemy = units[enemyOf(active)];
        int rank = botDifficulty(u), style = Math.max(0, u.botStyle);
        boolean hurt = false;
        for (int i = 0; i < unitCount; i++)
            if (ally(active, i) && units[i].hp > 0 && units[i].hp < units[i].maxHp * 2 / 3)
                hurt = true;
        if (u.hp < u.maxHp / 2 && botItem(BattleProps.HOLY, 30))
            return;
        if (hurt && botItem(2, 30))
            return;
        if (u.hp < u.maxHp * 2 / 3 && (turn + active) % 3 == 0) {
            if (!botItem(BattleProps.PURITY, 80))
                botItem(BattleProps.SHIELD, 90);
        }
        if (wind * u.face < -8 && (turn + active) % 3 == 1)
            botItem(BattleProps.WIND, 90);
        if (u.rage >= 100) {
            prop(5);
            return;
        }
        if (u.rage >= 50 && rank > 0 && botItem(5, 90))
            return;
        if (rank > 0 && !pow && enemy.hp > enemy.maxHp / 3 && (turn + active + style) % 4 == 1)
            botItem(1, 40);
    }

    void botAttackItems() {
        Unit u = units[active], enemy = units[enemyOf(active)];
        int rank = botDifficulty(u), style = Math.max(0, u.botStyle);
        if (u.rage >= 100 && !pow)
            prop(5);
        if (!freezeShot && !pow) {
            boolean danger = u.hp < u.maxHp / 2 || Math.abs(u.x - enemy.x) < 120;
            boolean stealth = danger && (turn + active + style) % 4 == 0;
            if (stealth && u.invisible == 0) {
                if (!botItem(0, 90) && teams)
                    botItem(3, 90);
            } else if (rank > 0 && (turn + active + style) % 3 == 1)
                botItem(4, 90);
        }
        if (freezeShot)
            return;
        if (!fly) {
            if (rank > 1 && (turn + active + style) % 3 == 0 && !pow)
                botItem(BattleProps.NUCLEAR, 80);
            if (enemy.defense + enemy.armorBuff > 40)
                botItem(BattleProps.PIERCE, 60);
            if (rank > 1 && (turn + active + style) % 3 == 2)
                botItem(BattleProps.SLAY, 60);
        }
        int tactic = enemy.hp < 450 ? 2 : (turn + active + style) % 3;
        if (tactic == 0) {
            prop(0);
            if (rank > 0)
                prop(2);
        } else if (tactic == 1) {
            prop(1);
            if (rank > 0)
                prop(2);
        } else {
            prop(2);
            if (rank >= 2)
                prop(2);
        }
    }

    static final int DUNGEON_ALLY_GAP = 44;

    // Only player-like dungeon bots use formation spacing. NPCs and human input stay unchanged.
    int dungeonAllySpacing(int x) {
        int penalty = 0;
        Unit u = units[active];
        for (int i = 0; i < unitCount; i++) {
            Unit other = units[i];
            if (i == active || other.hp <= 0 || other.dead || other.npc != 0 || other.team != u.team)
                continue;
            int gap = Math.max(0, DUNGEON_ALLY_GAP - Math.abs(x - other.x));
            penalty += gap * gap;
        }
        return penalty;
    }

    boolean dungeonBotStep(int dir) {
        Unit u = units[active];
        int nx = u.x + dir;
        if (nx < 12 || nx >= W - 12 || (u.pet==null||u.pet.full.phaseLeft<=0)&&blockedStep(u.x, nx, active, 20))
            return false;
        int floor = ground.surface(nx, Math.max(0, u.y - 18));
        if (floor >= H || floor > u.y + 6)
            return false;
        // Match move()'s actual collision footprint before choosing a retreat.
        if (ground.solid(nx - 2, u.y - 6) || ground.solid(nx + 2, u.y - 6))
            return false;
        for (int i = 0; i < unitCount; i++) {
            Unit other = units[i];
            if (i == active || other.hp <= 0 || other.dead || other.npc != 0 || other.team != u.team)
                continue;
            int before = Math.abs(u.x - other.x), after = Math.abs(nx - other.x);
            if (after < DUNGEON_ALLY_GAP && after <= before)
                return false;
        }
        return true;
    }

    int dungeonBotDirection(int preferred) {
        if (dungeonStage <= 0 || units[active].npc != 0 || units[active].team != 0)
            return preferred;
        Unit u = units[active];
        int current = dungeonAllySpacing(u.x);
        // If already crowded (e.g. a teammate walked closer), only step to improve separation.
        if (current > 0) {
            int best = 0, score = current;
            for (int dir = -1; dir <= 1; dir += 2) {
                if (!dungeonBotStep(dir)) continue;
                int next = dungeonAllySpacing(u.x + dir);
                if (next < score || (best != 0 && next == score && dir == preferred)) {
                    best = dir;
                    score = next;
                }
            }
            return best;
        }
        // Do not oscillate or push against an ally when the route is blocked.
        return preferred != 0 && dungeonBotStep(preferred) ? preferred : 0;
    }

    void botTurn() {
        if (units[active].npc > 0) {
            npcTurn();
            return;
        }
        if (botPowQueued)
            return;
        botActing = true;
        try {
            Unit u = units[active], enemy = units[enemyOf(active)];
            botWait++;
            if (botWait == 1) {
                botBlocked = 0;
                if (u.hp <= (dungeonStage == 0 ? u.maxHp * 2 / 5 : u.maxHp - DungeonBalance.heal10(u)) && u.heals > 0)
                    prop(3);
            }
            if (botWait == 13) {
                BotSupportAI.skill(this);
                // In dungeons, spend full rage before optional exclusive support items.
                if (dungeonStage > 0 && u.rage >= 100)
                    prop(5);
                else
                    botSupport();
            }
            if (botWait <= 12 && u.energy >= (dungeonStage == 0 ? 112 : 92)) {
                int distance = Math.abs(u.x - enemy.x), toward = enemy.x < u.x ? -1 : 1,
                        near = u.botStyle == 1 ? 65 : u.botStyle == 0 ? 145 : 95,
                        far = u.botStyle == 1 ? 160 : u.botStyle == 0 ? 260 : 220,
                        direction = distance < near ? -toward : distance > far ? toward : 0;
                if (direction == 0) {
                    int left = ground.surface(u.x - 10, Math.max(0, u.y - 18)),
                            right = ground.surface(u.x + 10, Math.max(0, u.y - 18));
                    if (left + 4 < right)
                        direction = -1;
                    else if (right + 4 < left)
                        direction = 1;
                }
                direction = dungeonBotDirection(direction);
                if (direction != 0) {
                    int before = u.x, nx = u.x + direction, floor = ground.surface(nx, Math.max(0, u.y - 18));
                    if (nx >= 12 && nx < W - 12 && floor < H && floor <= u.y + 6)
                        move(direction);
                    if (u.x == before)
                        botBlocked++;
                }
            }
            if (botWait == 14 && angelShot>0) {BotSupportAI.aim(this,botSupportTarget);}
            if (botWait == 14 && angelShot==0) {
                int oldAngle = u.angle;
                aim();
                if (dungeonStage > 0 && error(u.angle, u.power) > 3600) {
                    next();
                    return;
                }
                boolean badPosition = Math.abs(u.x - enemy.x) < 85 || u.y - enemy.y > 35 || botBlocked >= 6
                        || error(u.angle, u.power) > 1600;
                if (badPosition && dungeonStage == 0 && !pow && !freezeShot)
                    botFlight();
                botTargetAngle = u.angle;
                botTargetPower = u.power;
                u.angle = clamp(oldAngle, minLocalAngle(u), maxLocalAngle(u));
                u.power = 0;
                if (!fly && dungeonStage == 0) {
                    int spread = 7 - botDifficulty(u) * 3 / 2;
                    botTargetAngle = clamp(botTargetAngle + rand(spread * 2 + 1) - spread, minLocalAngle(u),
                            maxLocalAngle(u));
                    botTargetPower = clamp(botTargetPower + rand(spread * 2 + 1) - spread, 1, 100);
                }
            }
            if (botWait == 21 && !fly) {
                // Player-like allies use the same item and energy rules in PvP and dungeons.
                botAttackItems();
                if (angelShot > 0) {
                    if(botSupportTarget<0){botSupportTarget=BotSupportAI.target(this,angelShot);BotSupportAI.aim(this,botSupportTarget);}
                } else if (dungeonStage > 0 && error(botTargetAngle, botTargetPower) > 3600) {
                    // POW, nuclear and other items can change the shot's safe landing.
                    int oldAngle = u.angle;
                    aim();
                    if (error(u.angle, u.power) > 3600) {
                        next();
                        return;
                    }
                    botTargetAngle = u.angle;
                    botTargetPower = u.power;
                    u.angle = clamp(oldAngle, minLocalAngle(u), maxLocalAngle(u));
                    u.power = 0;
                }
            }
            if (botWait >= 22) {
                if (botPhase == 0) {
                    botPhase = 1;
                    charging = true;
                }
                if (botPhase == 1) {
                    int difference = botTargetAngle - u.angle;
                    if (botWait % 2 == 0)
                        u.angle += clamp(difference, -1, 1);
                    if (u.angle == botTargetAngle && botWait >= 52) {
                        botPhase = 2;
                        u.power = 0;
                    }
                } else if (botPhase == 2) {
                    if (botWait % 2 == 0)
                        u.power = Math.min(botTargetPower, u.power + 2);
                    if (u.power >= botTargetPower) {
                        botPhase = 3;
                        charging = false;
                        if (pow && deferBotPow)
                            botPowQueued = true;
                        else
                            fire();
                    }
                }
            }
        } finally {
            botActing = false;
        }
    }
}
