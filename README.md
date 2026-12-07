# Piglin Trade Tweak

**作者：** Tamamo_Official
**Minecraft：** 1.21.1 · **NeoForge：** 21.1.268

重做原版猪灵以物易物，共三处改动。

## 改动内容

### 1. 幼年猪灵不再囤积金锭
幼年猪灵不会再从地上捡起金锭，因此也不会出现“端详一阵然后把金锭凭空吞掉”的情况，金锭会原样留在地上。

它们仍然可以用命令塞入金锭——原版猪灵从没把它的 8 格背包暴露给 `/item`，本模组补上了这个能力：

```
/item replace entity @e[type=piglin,limit=1] container.0 with gold_ingot 16
```

`container.0` … `container.7` 对应猪灵背包；原版装备槽（`weapon`、`weapon.offhand`、`armor.*`）行为不变。

### 2. 成年猪灵整组交易
成年猪灵一次捡起整组金锭（上限 64，即一堆掉落物的量），并握在副手上端详。

产出规则是**每持有 1 块金锭，独立抽取 1 次猪灵交易战利品表**，数据来自真正的
`minecraft:gameplay/piglin_bartering` 战利品表：

| 拾取锭数 | 产出次数 |
| --- | --- |
| 1 | 1 |
| 20 | 20 |
| 64 | 64 |

金锭本身会被消耗消失——和原版一致，不会进入猪灵背包。

### 3. 交易期间原地不动
原版猪灵端详金锭时会四处走动，交易结束后又立刻走开。本模组下它会在整个 6 秒端详期间完全静止，
之后再原地停留 **2 秒**才恢复游走尝试。

## 配置

`config/piglintradetweak-common.toml`，改动即时生效，无需重启：

| 键 | 默认值 | 含义 |
| --- | --- | --- |
| `babies.ignoreGoldIngots` | `true` | 幼年猪灵不捡金锭 |
| `adults.maxIngotsPerPickup` | `64` | 单次从一堆掉落物中拾取的上限（1–64） |
| `adults.oneRollPerIngot` | `true` | 每锭一次产出；`false` 则恢复原版单次产出 |
| `adults.admireTicks` | `119` | 端详时长（刻），119 = 6 秒 |
| `movement.standStillWhileBartering` | `true` | 交易时原地不动 |
| `movement.wanderLockTicks` | `40` | 交易后静止时长（刻），40 = 2 秒 |

## 游戏内配置与热重载

三种修改方式，全部**即时生效**，无需重启：

1. **模组列表界面** —— 本模组有 `Config` 按钮（NeoForge 内置配置界面，支持简体中文与英文）。
2. **命令** —— `/piglintweak` 查看当前值，`/piglintweak adults maxIngotsPerPickup 16` 修改并保存，
   例如 `/piglintweak babies ignoreGold false`。
3. **直接改 TOML** —— `config/piglintradetweak-common.toml`。NeoForge 自带的文件监视器会在保存后读取新值，
   日志中会打印生效后的配置。

## 构建

需要 JDK 21。

```
./gradlew build
```

产物位于 `build/libs/piglintradetweak.jar`。

## 测试记录

在 1.21.1 / NeoForge 21.1.268 专用服务器上通过 RCON 实测：

- 幼年猪灵面对 10 块掉落金锭 → 背包为 `[]`，金锭仍在地上
- `/item replace entity <幼年猪灵> container.0 with gold_ingot 16` → 背包为 `[{count:16, id:"gold_ingot"}]`
- 成年猪灵一次捡起 20 块金锭，副手持有 `{count:20, id:"gold_ingot"}`
- 端详持续 **6.00 秒**，期间坐标完全不变
- 20 锭 → 20 次产出，64 锭 → 64 次产出（用单物品测试战利品表验证）
- 金锭消耗后位置再静止 **2.03 秒**，之后恢复游走
- `maxIngotsPerPickup = 16` 时，剩余 48 块金锭留在地上
- `oneRollPerIngot = false` 恢复原版单次产出
