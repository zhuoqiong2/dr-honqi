# RWB（骑行积分）产出计算详解

## 一、概述

RWB（Ride Work Bonus）是司机通过日常运营获得的骑行积分奖励，每日结算一次。

---

## 二、数据来源

### 2.1 核心数据表

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| driver_vehicle_order | 订单表 | driving_mileage（行驶里程）, pos_money_total（POS交易额） |
| vehicle_charge | 换电记录表 | charge_start_time（换电时间） |
| driver_quality_score_summary | 质素评分表 | safe_driving_score, car_environment_score |
| driver_user | 司机信息表 | level（等级） |
| achievement_progress | 成就进度表 | achievement_code, status |
| achievement_config | 成就配置表 | rwb_reward |
| driver_rwb_calc_rule_config | RWB计算规则配置 | mileage_rwb_rate, pos_commission_rate, battery_swap_reward |

### 2.2 计算日期
- 定时任务计算**昨日**的RWB产出
- 例如：2026-03-31 执行的任务，计算 2026-03-30 的数据

---

## 三、计算公式

### 3.1 四大产出项

```
当日总收益RWB =
  里程挖矿RWB + POS交易挖矿RWB + 换电奖励RWB + 成就奖励RWB
```

### 3.2 详细公式

| 产出项 | 计算公式 | 参数说明 |
|--------|----------|----------|
| 里程挖矿 | 里程 × 单位里程RWB × 等级倍率 × 质素系数 | 单位里程RWB = 0.30 |
| POS挖矿 | POS交易额 × 返佣比例 × 等级倍率 × 质素系数 | 返佣比例 = 2% |
| 换电奖励 | 换电次数 × 单次奖励 | 单次奖励 = 5 RWB |
| 成就奖励 | 所有已完成成就的RWB奖励之和 | 一次性，不重复计算 |

### 3.3 参数配置

**等级倍率：**
| 等级 | 倍率 |
|------|------|
| Tier 1（见习龙骑士） | 1.0 |
| Tier 2（正式龙骑士） | 1.1 |
| Tier 3（资深龙骑士） | 1.2 |
| Tier 4（精英龙骑士） | 1.3 |
| Tier 5（首席龙骑士） | 1.4 |

**质素系数：**
| 综合评分 | 质素系数 |
|----------|----------|
| ≥90分 | 1.20 |
| ≥80分 | 1.10 |
| ≥70分 | 1.00 |
| ≥60分 | 0.90 |
| <60分 | 0.80 |

> 综合评分 = (安全驾驶评分 + 车厢环境评分) ÷ 2

---

## 四、计算流程（定时任务 RWB_DAILY_OUTPUT）

### 步骤1：获取基础数据
```
输入：driver_id, calculate_date
查询：
  - 订单表：当日行驶里程总和、当日POS交易额总和
  - 换电表：当日换电次数
  - 质素评分表：安全驾驶评分、车厢环境评分
  - 司机信息表：等级
  - 成就进度表：已完成成就列表
```

### 步骤2：计算各项RWB
```
1. 综合评分 = (安全驾驶评分 + 车厢环境评分) / 2
2. 质素系数 = 根据综合评分查表获得
3. 等级倍率 = 根据司机等级查表获得
4. 里程挖矿 = 里程 × 0.30 × 等级倍率 × 质素系数
5. POS挖矿 = POS金额 × 2% × 等级倍率 × 质素系数
6. 换电奖励 = 换电次数 × 5
7. 成就奖励 = 所有status=1的成就的rwb_reward之和
```

### 步骤3：汇总并持久化
```
当日总RWB = 里程挖矿 + POS挖矿 + 换电奖励 + 成就奖励

保存到 driver_rwb_daily 表
保存到 driver_rwb_summary 表（汇总）
同步到司机钱包余额
```

---

## 五、完整示例（Test1 司机）

### 5.1 输入数据（2026-03-30）

| 数据项 | 值 | 来源 |
|--------|-----|------|
| 司机等级 | 1（Tier 1 见习龙骑士） | driver_user.level |
| 行驶里程 | 8,000 km | driver_vehicle_order.SUM(driving_mileage) |
| POS交易额 | 20,000 HKD | driver_vehicle_order.SUM(pos_money_total) |
| 换电次数 | 31次 | vehicle_charge COUNT |
| 安全驾驶评分 | 100分 | driver_quality_score_summary |
| 车厢环境评分 | 80分 | driver_quality_score_summary |
| 已完成成就 | 3个（换电新手50 + 纯换电新星100 + 数码先锋50） | achievement_progress |

### 5.2 计算过程

**Step 1: 综合评分**
```
综合评分 = (100 + 80) / 2 = 90分
```

**Step 2: 查表得参数**
```
质素系数 = 1.20（90分及以上）
等级倍率 = 1.0（Tier 1）
```

**Step 3: 各项计算**

| 产出项 | 计算过程 | 结果 |
|--------|----------|------|
| 里程挖矿 | 8,000 × 0.30 × 1.0 × 1.20 | **2,880** |
| POS挖矿 | 20,000 × 2% × 1.0 × 1.20 | **480** |
| 换电奖励 | 31 × 5 | **155** |
| 成就奖励 | 50 + 100 + 50 | **200** |

**Step 4: 汇总**
```
总产出RWB = 2,880 + 480 + 155 = 3,515
总收益RWB = 3,515 + 200 = 3,715
```

### 5.3 最终结果

```
┌─────────────────────────────────────────┐
│         RWB 日产出计算结果               │
├─────────────────────────────────────────┤
│  司机：test1 (driver_id=22)            │
│  日期：2026-03-30                       │
│  等级：Tier 1 见习龙骑士                 │
├─────────────────────────────────────────┤
│  里程挖矿：     2,880 RWB               │
│  POS挖矿：       480 RWB               │
│  换电奖励：       155 RWB               │
│  成就奖励：       200 RWB               │
├─────────────────────────────────────────┤
│  【总收益】    3,715 RWB               │
└─────────────────────────────────────────┘
```

### 5.4 数据库记录

**driver_rwb_daily 表：**
```sql
mileage: 8000.00
pos_amount: 20000.00
battery_swap_count: 31
level_multiplier: 1.00
quality_coefficient: 1.20
composite_score: 90.00
mileage_mining_rwb: 2880.00
pos_mining_rwb: 480.00
battery_swap_reward_rwb: 155.00
achievement_reward_rwb: 200.00
total_rwb: 3715.00
```

**driver_rwb_summary 表：**
```sql
total_output_rwb: 3715.03
total_income_rwb: 3715.03
```

---

## 六、成就奖励说明

成就奖励是**一次性**奖励，完成即发放，不重复计算。

### 6.1 测试数据中的成就

| 成就代码 | 成就名称 | 完成条件 | RWB奖励 | 状态 |
|----------|----------|----------|---------|------|
| SWAP_BEGINNER | 换电新手 | 累计换电≥10次 | 50 | 已完成 |
| PURE_SWAP_STAR | 纯换电新星 | 连续7天纯换电 | 100 | 已完成 |
| DIGITAL_BEGINNER | 数码先锋 | 单月POS占比≥50% | 50 | 已完成 |

**成就奖励总计：200 RWB**

---

## 七、定时任务说明

| 任务名称 | 执行时间 | 功能 |
|----------|----------|------|
| RWB_DAILY_OUTPUT | 每日凌晨 | 计算昨日RWB产出，保存到driver_rwb_daily |
| RWB_SETTLEMENT | 每日凌晨 | 将driver_rwb_daily汇总到driver_rwb_summary |
| DRIVER_LEVEL_PROMOTION | 每月初 | 评估司机等级晋升 |

---

## 八、总结

RWB计算逻辑清晰、公式简单：
1. **里程挖矿**是主要来源，与行驶里程成正比
2. **POS挖矿**与交易额成正比
3. **换电奖励**是固定金额
4. **成就奖励**是额外加成

通过合理的参数配置和定时任务，实现每日自动结算司机收益。