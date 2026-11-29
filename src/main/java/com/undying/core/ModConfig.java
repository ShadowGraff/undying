package com.undying.core;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue MASTER_TOGGLE;
    public static final ForgeConfigSpec.BooleanValue DEATH_LOCK;
    public static final ForgeConfigSpec.BooleanValue KILL_BLOCKER;
    public static final ForgeConfigSpec.BooleanValue GAMEMODE_LOCK;
    public static final ForgeConfigSpec.BooleanValue CHEAT_PERMS;
    public static final ForgeConfigSpec.BooleanValue TOTEM_PROTECT;
    public static final ForgeConfigSpec.BooleanValue VOID_RESCUE;
    public static final ForgeConfigSpec.BooleanValue PERMA_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue HIDDEN_GEAR;
    public static final ForgeConfigSpec.BooleanValue DEATH_AURA;
    public static final ForgeConfigSpec.BooleanValue DAMAGE_BOOST;
    public static final ForgeConfigSpec.BooleanValue SPAWN_PROTECT;   // Spawn protection (brief invulnerability on entering the world)
    public static final ForgeConfigSpec.IntValue SPAWN_PROTECT_TICKS; // Spawn protection duration in ticks (20 = 1 second)
    public static final ForgeConfigSpec.BooleanValue OP_LOCK;         // OP level 4 cannot be revoked
    public static final ForgeConfigSpec.BooleanValue ANTI_TAMPER;     // Anti-tamper (harmful effects / experience)
    public static final ForgeConfigSpec.BooleanValue INTEGRITY_GUARD; // Integrity guard (runtime self-check)

    // ── Self protection (the mod protects itself from being silently removed) ──
    //    Design principle (set by the user): the mechanism itself is neutral; what matters
    //    is [declaring it up front + letting the player decide whether to use it].
    public static final ForgeConfigSpec.BooleanValue SELF_PROTECTION;          // entire self-protection switch (off by default)
    public static final ForgeConfigSpec.BooleanValue SELF_PROTECTION_ASKED;

    // ── Sentinel (V3.7): optional out-of-loader watcher. See D-044. ──
    public static final ForgeConfigSpec.BooleanValue SENTINEL_VERIFY;
    public static final ForgeConfigSpec.BooleanValue SENTINEL_DETECT;
    public static final ForgeConfigSpec.BooleanValue SENTINEL_REARM;
    public static final ForgeConfigSpec.BooleanValue SENTINEL_FORENSICS;
    public static final ForgeConfigSpec.BooleanValue SENTINEL_AGENT;    // whether the player has been shown the explanation yet

    // ── Save snapshot ("rollback": periodic snapshots, restored from backup on death/destruction) ──
    //    This layer deliberately does [NOT] go through the vanilla method chain such as
    //    hurt/setHealth/die/kill. It exists specifically to handle coremods / agent-style
    //    external implementations that rewrite those methods.
    public static final ForgeConfigSpec.BooleanValue SAVE_SNAPSHOT;         // master switch
    public static final ForgeConfigSpec.BooleanValue SAVE_SNAPSHOT_RESTORE; // auto-restore on detected death / destruction
    public static final ForgeConfigSpec.IntValue SAVE_SNAPSHOT_INTERVAL;    // snapshot interval in ticks (20 = 1 second)

    // ── Threat scan (coarse scan for hostile mods, report only, take no action) ──
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN;          // master switch, off by default
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_BLACKLIST; // blacklist matching, on by default
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_NAME;     // name-pattern matching, on by default
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_JAR;      // jar heuristic scan, off by default (relatively slow)
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_BEHAVIOR; // behaviour analysis, off by default
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_RESOURCE_OVERRIDE; // vanilla resource override scan, on by default
    public static final ForgeConfigSpec.BooleanValue THREAT_SCAN_ASKED;    // whether the one-time in-game prompt has been shown
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLISTED_MODS;

    // ── Domain (repel mobs that are not on the allow-list) ──
    public static final ForgeConfigSpec.BooleanValue DOMAIN_ENABLED;
    public static final ForgeConfigSpec.IntValue DOMAIN_RANGE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DOMAIN_ALLOW_CATEGORIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DOMAIN_ALLOW_ENTITIES;

    // ── Inventory guard (watch for inventory changes the player did not cause) ──
    public static final ForgeConfigSpec.BooleanValue INVENTORY_GUARD;
    public static final ForgeConfigSpec.BooleanValue TELEPORT_GUARD;

    // ── Flight (double-tap jump while immortal) ──
    //    Immortality that leaves the player unable to cross a ravine is a strange kind of
    //    immortality. It is a movement convenience, not a protection, so it has its own switch.
    public static final ForgeConfigSpec.BooleanValue FLIGHT;

    // ── Quick controls (time / weather / game mode from the config screen) ──
    public static final ForgeConfigSpec.BooleanValue QUICK_CONTROLS;

    // ── Command audit (show every executed command, translated) ──

    // ── Glow (see creatures through walls) ──
    public static final ForgeConfigSpec.BooleanValue GLOW;
    public static final ForgeConfigSpec.ConfigValue<String> GLOW_TARGET;
    public static final ForgeConfigSpec.IntValue GLOW_RANGE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GLOW_CATEGORIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GLOW_ENTITIES;
    public static final ForgeConfigSpec.BooleanValue GLOW_HITBOX;
    public static final ForgeConfigSpec.IntValue GLOW_MAX;

    // ── Damage ceiling ──
    public static final ForgeConfigSpec.BooleanValue CLAMP_DAMAGE;

    // ── World backup (save rescue) ──
    public static final ForgeConfigSpec.BooleanValue WORLD_BACKUP;
    public static final ForgeConfigSpec.IntValue WB_DEPTH;
    public static final ForgeConfigSpec.IntValue WB_LIMIT_MB;
    public static final ForgeConfigSpec.BooleanValue WB_ASKED;

    // ── World guard (kick / ban / forced shutdown) ──
    public static final ForgeConfigSpec.BooleanValue WORLD_GUARD;
    public static final ForgeConfigSpec.BooleanValue WORLD_GUARD_ASKED;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("undying");

        // 注释一律「英文在前，中文在后」。Forge 的 TOML 注释没有本地化机制，
        // 所以双语只能写死在注释里，而不是像 GUI 那样走语言文件。
        MASTER_TOGGLE = b.comment("Master toggle: off=normal, on=immortal",
                        "总开关：关闭=普通模式，开启=不朽模式")
                .define("masterToggle", true);
        DEATH_LOCK = b.comment("Prevent death", "防止死亡").define("deathLock", true);
        CLAMP_DAMAGE = b.comment(
                "Cap every single hit at (current health - 1), so no damage value can cross the",
                "floor. Answers /kill, whose damage is Float.MAX_VALUE - the largest float there",
                "is, and health is a float too, so \"health above the damage\" cannot be expressed.",
                "Off = the old all-or-nothing behaviour (a lethal hit is refused entirely, so the",
                "bar never moves). On = the bar falls honestly and stops at one heart.",
                "把每一次伤害都钳在（当前血量 - 1），任何数值都跨不过下限。",
                "这就是对 /kill 的答案：它的伤害是 Float.MAX_VALUE——float 能表示的最大值，",
                "而血量也是 float，所以「血量大于伤害」在 float 里写不出来。",
                "关闭 = 旧行为（致命一击整次拒绝，血条完全不动）。",
                "开启 = 血条如实下降，停在最后一格。")
                .define("clampDamage", true);
        KILL_BLOCKER = b.comment("Block /kill command", "拦截 /kill 指令").define("killBlocker", true);
        GAMEMODE_LOCK = b.comment("Lock game mode", "锁定游戏模式").define("gameModeLock", true);
        CHEAT_PERMS = b.comment("Auto-grant OP", "自动授予 OP").define("cheatPerms", true);
        TOTEM_PROTECT = b.comment("Totem protection + invisible offhand",
                        "图腾保护 + 隐形副手")
                .define("totemProtect", true);
        VOID_RESCUE = b.comment("Void rescue teleport", "虚空救援传送").define("voidRescue", true);
        PERMA_EFFECTS = b.comment("Perma buffs (absorption / regeneration / resistance / fire resistance)",
                        "常驻增益（伤害吸收 / 生命恢复 / 抗性提升 / 抗火）")
                .define("permaEffects", true);
        HIDDEN_GEAR = b.comment("Auto-equip a second set of netherite gear into hidden slots",
                        "自动把一整套下界合金装备塞进隐藏槽位")
                .define("hiddenGear", true);
        DEATH_AURA = b.comment("Death aura instakill", "死亡光环：秒杀周围敌对生物")
                .define("deathAura", false);
        DAMAGE_BOOST = b.comment("Damage boost to Float.MAX", "伤害提升到 Float.MAX")
                .define("damageBoost", false);
        SPAWN_PROTECT = b.comment("Spawn protection: brief invulnerability after entering world",
                        "出生保护：进入世界后短暂无敌")
                .define("spawnProtect", true);
        SPAWN_PROTECT_TICKS = b.comment("Spawn protection duration in ticks (20=1 second)",
                        "出生保护时长（tick，20 = 1 秒）")
                .defineInRange("spawnProtectTicks", 120, 0, 6000);
        OP_LOCK = b.comment("OP4 lock: prevent OP from being revoked",
                        "OP4 锁定：防止 OP 被撤销")
                .define("opLock", true);
        ANTI_TAMPER = b.comment("Anti-tamper: block harmful effects / XP drain",
                        "反篡改：拦截有害状态效果与大额经验扣除")
                .define("antiTamper", true);
        INTEGRITY_GUARD = b.comment("Integrity guard: runtime self-check and auto-repair",
                        "完整性守卫：运行时自检与自动修复")
                .define("integrityGuard", true);

        // ── Self protection (on by default, can be turned off in the config) ──
        //    History: originally designed as an opt-in dialog (the player had to tick a box);
        //    the dialog was never implemented, and in practice the first-join chat notice
        //    proved clear enough, so it now defaults to enabled. On the first world entry it
        //    explains once, in chat, in full.
        b.comment("=== Self protection ===",
                  "自身保护",
                  "This mod protects ITSELF from being silently removed/disabled by other mods.",
                  "本模组保护「它自己」不被其他模组悄悄摘掉或关掉。",
                  "Enabled by default. Set false to turn the whole thing off.",
                  "默认开启。设为 false 可整块关闭。",
                  "On the FIRST world you join, the full list of what it does (and does not do)",
                  "is printed to chat once. It only reads state; it never modifies other mods",
                  "and never hides itself.",
                  "首次进入世界时，会在聊天框完整说明它做什么、不做什么，只说明一次。",
                  "它只读取状态，不修改其他模组，也从不隐藏自己。")
                .push("selfProtection");
        SELF_PROTECTION = b.comment("Master switch.", "总开关。")
                .define("enabled", true);
        SELF_PROTECTION_ASKED = b.comment("Whether the one-time explanation has been shown.",
                        "是否已经展示过那一次说明。")
                .define("explained", false);
        b.pop();

        // ── Sentinel ──
        // Five independent switches, and every one of them defaults to off. Turning any of them on
        // makes the mod load a second class loader at startup; turning them all off means the code
        // path does not exist at all. Changes take effect on the next client launch - the sentinel
        // lives in the start-up phase, and a watcher that can be switched off mid-session is not
        // much of a watcher.
        b.comment("=== Sentinel (optional, experimental) ===",
                        "=== 哨兵（可选，实验性）===")
                .push("sentinel");
        SENTINEL_VERIFY = b.comment(
                "Check the sentinel payload's fingerprint before loading it.",
                "加载前校验哨兵载荷的指纹。",
                "Takes effect on the next client launch.",
                "下次启动客户端生效。")
                .define("verifyPayload", false);
        SENTINEL_DETECT = b.comment(
                "Every 40 ticks, count how many of the death-lock interception points are still",
                "installed. A cancelled mixin does not crash anything - it just stops being called.",
                "每 40 tick 数一次死亡锁拦截点还剩几个。被取消的 mixin 不会崩，只是不再被调用。")
                .define("detect", false);
        SENTINEL_REARM = b.comment(
                "When detection reports a missing guard, push the state back (rebuild hidden slots,",
                "re-capture the baseline, re-open the gates). Requires detection.",
                "检测到守卫缺失时把状态压回去（重建隐藏槽、重捕基线、重开守卫）。依赖检测。")
                .define("rearm", false);
        SENTINEL_FORENSICS = b.comment(
                "Write a hash-chained log of what the sentinel saw, so a later edit cannot hide it.",
                "把哨兵看到的东西写进哈希链日志，事后改动会露馅。")
                .define("forensics", false);
        SENTINEL_AGENT = b.comment(
                "EXPERIMENTAL. Accept observations from undying-agent, if it was attached at launch",
                "with -javaagent. The switch alone does nothing without that parameter.",
                "Only worth turning on when every other protection has already failed.",
                "实验性。只有启动时用 -javaagent 挂了 undying-agent 才有效；光开这个开关没有作用。",
                "只有在其它防护已经全部失效时才值得开。")
                .define("agent", false);
        b.pop();

        // ── Save snapshot ("rollback") ──
        // Handles coremods / agent-style external implementations that rewrite vanilla
        // methods such as hurt/setHealth/die/kill. Snapshots and restores [never] go through
        // those methods; they use a separate channel: periodic sampling plus direct writes to
        // the underlying fields.
        b.comment("=== Save snapshot (undo-death backup) ===", "=== 状态回滚（死亡撤销备份）===")
                .push("saveSnapshot");
        SAVE_SNAPSHOT = b.comment(
                "Master switch. Periodically snapshot player state to the world folder",
                "总开关。定期把玩家状态快照到世界目录",
                "(_undying_backup/<uuid>.dat) and restore it when the player is killed",
                "（_undying_backup/<uuid>.dat），并在玩家被绕过伤害链的方式杀死时还原。",
                "by something that bypasses the normal damage chain.",
                "This layer deliberately does NOT go through hurt/setHealth/die/kill,",
                "这一层刻意不经过 hurt/setHealth/die/kill，",
                "so it still works against coremods that rewrite those methods.",
                "所以即使有 coremod 重写了这些方法，它照样生效。")
                .define("enabled", true);
        SAVE_SNAPSHOT_RESTORE = b.comment(
                "Auto-restore when health<=0 / dead / removed. Turn off to only keep backups.",
                "血量 <=0 / 已死亡 / 已被移除时自动还原。关闭则只保留备份、不自动还原。")
                .define("autoRestore", true);
        SAVE_SNAPSHOT_INTERVAL = b.comment(
                "Snapshot interval in ticks (20=1 second). Lower = safer, more disk IO.",
                "快照间隔（tick，20 = 1 秒）。越小越安全，磁盘写入越多。")
                .defineInRange("intervalTicks", 100, 20, 1200);
        b.pop();

        // ── Threat scan ──
        // The main mod only [reports]; it never takes action. Any handling is performed by the companion mod.
        b.comment("=== Threat scan (report only, no action) ===",
                        "=== 威胁扫描（只报告，不处置）===")
                .push("threatScan");
        THREAT_SCAN = b.comment(
                "Master switch. When off, no scanning happens at all.",
                "总开关。关闭时完全不扫描。")
                .define("enabled", false);
        THREAT_SCAN_BLACKLIST = b.comment(
                "Match loaded mods against the blacklist below.",
                "把已加载模组与下面的黑名单比对。")
                .define("blacklist", true);
        THREAT_SCAN_NAME = b.comment(
                "Match loaded mods against suspicious name keywords.",
                "把已加载模组与可疑名称关键词比对。")
                .define("namePatterns", true);
        THREAT_SCAN_JAR = b.comment(
                "Inspect mod jar files (size / class-name heuristics).",
                "Slower on startup - disabled by default.",
                "检查模组 jar 文件（体积 / 类名启发式）。启动更慢，默认关闭。")
                .define("jarHeuristics", false);
        THREAT_SCAN_BEHAVIOR = b.comment(
                "Behavioural heuristics (registry tampering, forced kills, etc).",
                "Experimental - disabled by default.",
                "行为启发式（篡改注册表、强制击杀等）。实验性，默认关闭。")
                .define("behaviorAnalysis", false);
        THREAT_SCAN_RESOURCE_OVERRIDE = b.comment(
                "Detect mod jars that ship resources under assets/minecraft/, i.e. mods that",
                "检测 jar 内带有 assets/minecraft/ 资源的模组，也就是那些",
                "REPLACE vanilla sounds / gui textures / shaders rather than adding new ones.",
                "替换（而非新增）原版音效 / GUI 贴图 / 着色器的模组。",
                "Aggregated per mod by category. Read-only zip scan; no file is modified.",
                "按模组聚合、按类别分类。只读 zip 扫描，不修改任何文件。")
                .define("resourceOverrides", true);
        THREAT_SCAN_ASKED = b.comment(
                "Whether the player has already been asked, in game, whether to enable the scan.",
                "Set automatically; do not edit unless you want the prompt to appear again.",
                "是否已在游戏内询问过玩家要不要启用扫描。自动写入；",
                "除非你想让弹窗再出现一次，否则不要手改。")
                .define("asked", false);
        BLACKLISTED_MODS = b.comment(
                "Mod ids considered hostile. Reported on world join.",
                "被视为敌对的模组 id，进入世界时报告。")
                .defineList("blacklistedMods", Arrays.asList(), o -> o instanceof String);
        b.pop();

        // ── Domain ──
        b.comment("=== Domain (mobs outside the allow-list cannot approach) ===",
                        "=== 领域（不在放行名单内的生物无法靠近）===")
                .push("domain");
        DOMAIN_ENABLED = b.comment(
                "Master switch. Mobs are pushed away, never killed: nothing dies and no drops appear.",
                "总开关。生物只会被推开，永远不会被杀死：不掉血、不掉落。",
                "Runs alongside the aura, which is the one that clears hostile mobs.",
                "与死亡光环并存，清除敌对生物是光环负责的事。")
                .define("enabled", false);
        DOMAIN_RANGE = b.comment("Radius in blocks. Anything closer than this is pushed out.",
                        "半径（格）。比这更近的一律被推开。")
                .defineInRange("range", 8, 1, 32);
        DOMAIN_ALLOW_CATEGORIES = b.comment(
                "Mob categories that may approach. Defaults are the vanilla friendly ones.",
                "允许靠近的生物类别。默认是原版的友好类别。",
                "MONSTER is absent on purpose: it also covers neutral mobs such as endermen.",
                "MONSTER 是有意不在默认值里的：它同时包含末影人这类中立生物。")
                .defineList("allowedCategories",
                        new ArrayList<>(DomainFilter.DEFAULT_ALLOWED_CATEGORIES),
                        o -> o instanceof String);
        DOMAIN_ALLOW_ENTITIES = b.comment(
                "Exact entity ids allowed as well, e.g. minecraft:cow. Case-insensitive.",
                "额外放行的具体实体 id，例如 minecraft:cow。不区分大小写。")
                .defineList("allowedEntities", new ArrayList<>(), o -> o instanceof String);
        b.pop();

        // ── Inventory guard ──
        b.comment("=== Inventory guard (ask before accepting a suspicious bulk change) ===",
                        "=== 物品栏快照（发现可疑的大额变动时先问一句）===")
                .push("inventoryGuard");
        INVENTORY_GUARD = b.comment(
                "Watches the inventory for bulk changes with no visible cause (no open container,",
                "监视物品栏：一次 5 格以上变动、且看不到合理原因（没开容器、",
                "no drop, no pickup) and asks whether to roll them back. Nothing is blocked:",
                "没丢弃、没拾取）时，询问是否回滚。它什么都不拦——",
                "the change is accepted first, and only reverted if the player says so.",
                "变动先被接受，只有玩家确认才还原。",
                "An unanswered prompt does nothing.",
                "不作答就等于什么都不做。")
                .define("enabled", true);
        b.pop();

        // ── Teleport guard ──
        b.comment("=== Teleport guard (stop and ask before any teleport) ===",
                        "=== 传送校验（任何传送都先停下来问一句）===")
                .push("teleportGuard");
        TELEPORT_GUARD = b.comment(
                "Every teleport that moves the player to a position is cancelled and turned into",
                "a question showing the destination. The game pauses while it is unanswered.",
                "This includes a /tp the player typed themselves: the earlier attempt to let",
                "those through judged a real player command to be a mod's doing, so the rule is",
                "now uniform rather than occasionally wrong.",
                "Not hooked: ender pearls, chorus fruit, portals and respawn — they use other",
                "paths, so they never prompt.",
                "任何把玩家移动到某个坐标的传送都会被取消，弹窗显示目的地并暂停游戏询问。",
                "玩家自己敲的 /tp 也会问：早先想放行它的判据把一次真实玩家命令误判成了模组行为，",
                "所以改成一律询问——确定无误比偶尔聪明更重要。",
                "不在拦截范围：末影珍珠、紫颂果、传送门、重生（走的是别的路径，不会弹窗）。")
                .define("enabled", true);
        b.pop();

        // ── Flight ──
        b.comment("=== Flight (double-tap jump) ===",
                        "=== 飞行（双击空格起飞）===")
                .push("flight");
        FLIGHT = b.comment(
                "While immortal mode is on, double-tap jump to fly, double-tap again to land.",
                "Not applied in creative (vanilla already flies) or spectator (cannot be affected).",
                "Survival flight is granted through the ordinary abilities packet, so nothing",
                "else in the game has to know about it.",
                "不朽模式开启时，双击空格起飞，再双击落地。",
                "创造模式（原版本来就能飞）与旁观者（无法影响）不处理。",
                "飞行由原版的 abilities 封包授予，游戏里其它部分不需要知道这件事。")
                .define("enabled", true);
        b.pop();

        // ── Quick controls ──
        b.comment("=== Quick controls (time / weather / game mode) ===",
                        "=== 快捷控制（时间 / 天气 / 游戏模式）===")
                .push("quickControls");
        QUICK_CONTROLS = b.comment(
                "Enables the quick-control page in the config screen: set and freeze the time of",
                "day, lock the weather, and switch game mode.",
                "Time and weather are frozen together with being set, because a setting that",
                "drifts back is worse than no setting. Each group has an explicit resume action.",
                "Not behind the immortal-mode switch: wanting daylight while playing normally is",
                "a reasonable thing to want. It is behind the single-player gate, like everything",
                "else here.",
                "在配置界面里开启快捷控制页：设置并冻结时间、锁定天气、切换游戏模式。",
                "时间与天气在设定的同时被冻结——一个会自己漂回去的设置，比没有这个设置更糟。",
                "每一组都有明确的「恢复」操作。",
                "不受不朽模式开关限制：普通游玩时想要白天也是合理的。但和本项目其它功能一样，",
                "只在单人世界生效。")
                .define("enabled", true);
        b.pop();

        // ── Glow ──
        b.comment("=== Glow (see creatures through walls) ===",
                        "=== 透视（隔墙看见生物轮廓）===")
                .push("glow");
        GLOW = b.comment(
                "Enables the glow page. It uses vanilla's glowing effect, so the outline is drawn",
                "by the game itself: occlusion, distance and shaders all behave normally.",
                "The duration is chosen in the panel each time it is switched on.",
                "启用透视页。用的是原版发光效果，轮廓由游戏自己绘制，遮挡、距离、光影都正常。",
                "每次开启时在面板里选择持续时间。")
                .define("enabled", true);
        GLOW_TARGET = b.comment(
                "all / hostile / friendly / custom.",
                "There is no \"neutral\" option because Minecraft has no such category: the only",
                "dependable marker is the Enemy interface (actively hostile). Use custom and list",
                "what you want if you need something in between.",
                "all / hostile / friendly / custom。",
                "没有「中立」这一档，因为 Minecraft 没有这个分类——可靠的标记只有 Enemy 接口",
                "（会主动敌对）。需要中间地带就用 custom 自己列。")
                .define("target", "all");
        GLOW_RANGE = b.comment("Radius in blocks.", "半径（格）")
                .defineInRange("range", 48, 8, 128);
        GLOW_CATEGORIES = b.comment(
                "Only used when target = custom. Mob category names, e.g. monster, creature,",
                "ambient, water_creature.",
                "仅当 target = custom 时生效。生物类别名，如 monster / creature / ambient。")
                .defineList("categories", new ArrayList<>(), o -> o instanceof String);
        GLOW_ENTITIES = b.comment(
                "Only used when target = custom. Exact entity ids, e.g. minecraft:cow.",
                "仅当 target = custom 时生效。具体实体 id，如 minecraft:cow。")
                .defineList("entities", new ArrayList<>(), o -> o instanceof String);
        GLOW_HITBOX = b.comment(
                "Draw the collision box of every glowing creature. Client-side only.",
                "This is also the fallback when a shader pack swallows the vanilla outline.",
                "画出每个发光生物的碰撞箱。仅客户端。",
                "光影包吞掉原版发光轮廓时，这是唯一还看得见的通道。")
                .define("showHitbox", false);
        GLOW_MAX = b.comment(
                "Upper bound on how many creatures are marked, nearest first.",
                "Every marked creature costs an extra render pass on the client, so the cost",
                "grows with the number of creatures, not with the radius. This caps it.",
                "Raise it only if you want the far ones too and can afford the frames.",
                "同时标记的生物数量上限，按距离从近到远取。",
                "每个被标记的生物都会让客户端多渲染一遍，开销随「数量」涨，不随半径涨。",
                "这里就是那道闸。除非你确实想连远处的都看见、并且不在乎帧数，否则别调大。")
                .defineInRange("maxTargets", 32, 1, 400);
        b.pop();

        // ── World backup ──
        b.comment("=== World backup (save rescue) ===",
                        "=== 世界备份（存档救援）===")
                .push("worldBackup");
        WORLD_BACKUP = b.comment(
                "Copies changed world files aside so the save can be rolled back to a moment.",
                "This is the only feature that writes to disk on its own; it stays off until the",
                "player says yes on first join. Removing the mod does not damage the world.",
                "把改动过的世界文件另存一份，之后可以把存档回滚到某一刻。",
                "这是唯一会自己写盘的功能，首次进世界问过之后才启用。",
                "移除模组不会损坏世界。")
                .define("enabled", false);
        WB_DEPTH = b.comment(
                "How many copies to keep per file (oldest is pruned first).",
                "Lower = less disk, less history. 7 is about two hours of normal play.",
                "每个文件保留几份副本（超了从最旧的删）。",
                "越小越省盘、历史越短。7 份大约相当于两小时的正常游玩。")
                .defineInRange("depth", 7, 1, 50);
        WB_LIMIT_MB = b.comment(
                "Total size limit for the backup folder, in MB. 0 = no limit.",
                "When the limit is reached the oldest copies are pruned; the last copy of any",
                "file is never deleted, and the run is skipped instead.",
                "备份目录的总大小上限（MB）。0 = 不限。",
                "达到上限时从最旧的副本开始清理；任何文件的最后一份永不删除，放不下就跳过本次。")
                .defineInRange("limitMb", 1536, 0, 200_000);
        WB_ASKED = b.comment(
                "Whether the first-join question has been asked. Written automatically.",
                "是否已在游戏内问过。自动写入，不要手改。")
                .define("asked", false);
        b.pop();

        // ── World guard ──
        b.comment("=== World guard (kick / ban / forced shutdown) ===",
                        "=== 世界守卫（踢出 / 封禁 / 强制关闭）===")
                .push("worldGuard");
        WORLD_GUARD = b.comment(
                "When a mod tries to disconnect the player or stop the integrated server, the game",
                "pauses and asks first, showing who asked and what reason they gave.",
                "On by default since 1.9.2: a protection that guards against somebody else ending",
                "your session is worthless switched off. The player's own quit is unaffected -",
                "QuitIntent tells the two apart, so saving and quitting is still one click.",
                "当模组试图把玩家踢出世界、或强制关闭内部服务器时，游戏暂停并先问一句，",
                "同时显示是谁发起的、给的什么理由。",
                "1.9.2 起默认开启：拦的是「别人结束你的会话」，默认关着等于没有。",
                "玩家自己的退出不受影响——QuitIntent 能把两者区分开，保存并退出仍是一次点击。")
                .define("enabled", true);
        WORLD_GUARD_ASKED = b.comment(
                "Whether the one-time in-game question has been shown. Written automatically.",
                "是否已在游戏内问过一次。自动写入，不要手改。")
                .define("asked", false);
        b.pop();

        b.pop();
        SPEC = b.build();
    }

    /**
     * Check the blacklist at startup: report any loaded "isolated mods".
     *
     * Warning, added 2026-09-19: the original implementation only wrote, never read - the
     * ISOLATE logic recorded mods into blacklistedMods, but no code ever read that list on
     * the next startup, so the promise of a "next-startup warning" was empty. This adds the
     * reading side.
     */
    public static void warnBlacklistedMods() {
        try {
            List<String> list = new ArrayList<>();
            for (Object o : BLACKLISTED_MODS.get()) list.add(String.valueOf(o));
            if (list.isEmpty()) return;

            List<String> loaded = new ArrayList<>();
            for (net.minecraftforge.forgespi.language.IModInfo info
                    : net.minecraftforge.fml.ModList.get().getMods()) {
                if (list.contains(info.getModId())) loaded.add(info.getModId());
            }
            if (loaded.isEmpty()) return;

            UndyingMod.LOGGER.warn("[protection] blacklisted mods still loading at startup: {}", loaded);
        } catch (Throwable t) {
            ModLog.swallowed("ModConfig.warnBlacklistedMods", t);
        }
    }

    /** Persist the config to disk */
    public static void save() {
        try {
            net.minecraftforge.fml.config.ConfigTracker.INSTANCE.configSets()
                    .get(net.minecraftforge.fml.config.ModConfig.Type.COMMON).stream()
                    .filter(c -> c.getModId().equals(UndyingMod.MODID))
                    .findFirst()
                    .ifPresent(net.minecraftforge.fml.config.ModConfig::save);
        } catch (Exception t) {
            ModLog.swallowed("ModConfig.save", t);
        }
    }
}
