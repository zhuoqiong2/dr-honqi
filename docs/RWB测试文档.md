# RWB产出计算与司机晋升系统 - 测试文档

## 一、RWB计算公式

### 1.1 每日RWB产出计算（RWB_DAILY_OUTPUT任务）

```
计算日期：昨日 (例如：2026-03-30)

里程挖矿RWB = 当日行驶里程(km) × 单位里程RWB × 等级倍率 × 质素系数
POS交易挖矿RWB = 当日POS交易额(HKD) × 交易返佣比例 × 等级倍率 × 质素系数
换电站奖励RWB = 当日换电次数 × 单次换电奖励RWB
成就奖励RWB = 所有已完成成就的RWB奖励之和（一次性，不重复计算）

当日总产出RWB = 里程挖矿RWB + POS交易挖矿RWB + 换电站奖励RWB
当日总收益RWB = 当日总产出RWB + 成就奖励RWB
```

### 1.2 计算参数默认值

| 参数 | 默认值 | 说明 |
|------|--------|------|
| 单位里程RWB | 0.30 | 每公里产出0.30 RWB |
| 交易返佣比例 | 2% | POS交易额的2% |
| 单次换电奖励 | 5 RWB | 每次换电奖励5 RWB |
| 连续工作加成 | 10% | 连续工作4小时以上获得10%加成 |

### 1.3 等级倍率

| 等级 | 等级倍率 | 说明 |
|------|----------|------|
| Tier 1 (Level 1) | 1.0 | 见习龙骑士 |
| Tier 2 (Level 2) | 1.1 | 正式龙骑士 |
| Tier 3 (Level 3) | 1.2 | 资深龙骑士 |
| Tier 4 (Level 4) | 1.3 | 精英龙骑士 |
| Tier 5 (Level 5) | 1.4 | 首席龙骑士 |

**计算公式：等级倍率 = 1.0 + (等级 - 1) × 0.1**

### 1.4 质素系数

根据综合评分（车厢环境评分 + 安全驾驶评分的平均值）确定：

| 综合评分 | 质素系数 | 说明 |
|----------|----------|------|
| ≥90分 | 1.3 | 优秀 |
| ≥80分 | 1.2 | 良好 |
| ≥70分 | 1.1 | 标准 |
| ≥60分 | 1.0 | 待提升 |
| <60分 | 0.9 | 警告 |

---

## 二、司机晋升规则

### 2.1 等级晋升条件（每月评估）

晋升到更高等级需要满足以下所有条件：

| 目标等级 | 累计里程要求 | 累计POS要求 | 月数要求 |
|----------|--------------|-------------|----------|
| Tier 2 | ≥3,000 km | ≥8,000 HKD | ≥1个月 |
| Tier 3 | ≥8,000 km | ≥20,000 HKD | ≥2个月 |
| Tier 4 | ≥15,000 km | ≥40,000 HKD | ≥3个月 |
| Tier 5 | ≥25,000 km | ≥60,000 HKD | ≥4个月 |

### 2.2 等级维持（降级风险）

- 每个月评估一次
- 如果当月未达到当前等级的维持条件，下个月降一级
- 降至Tier 1后不再降级

---

## 三、测试数据（driver_id = 22）

### 3.1 基础数据

```sql
-- 司机信息
driver_id: 22
username: test1
phone: 13800138000
level: 1 (Tier 1 见习龙骑士)
mileage_total: 8000 km (累计里程)
pos_amount_total: 20000 HKD (累计POS)
account_status: 1 (正常)
```

### 3.2 2026-03-30 当日数据

**订单数据（22个订单）**
```sql
-- 里程：每个订单364km，总计 364 × 22 = 8,008 km
-- POS：每个订单909 HKD，总计 909 × 22 = 19,998 HKD
```

**换电记录（31次）**
```sql
-- 换电次数：31次
```

**质素评分**
```sql
safe_driving_score: 100 (安全驾驶评分)
car_environment_score: 80 (车厢环境评分)
综合评分: (100 + 80) / 2 = 90
质素系数: 1.3 (≥90分)
```

**成就进度（已完成）**
```sql
SWAP_BEGINNER: 目标10次，已完成31次，奖励50 RWB
PURE_SWAP_STAR: 目标10次，已完成12次，奖励100 RWB
DIGITAL_BEGINNER: 目标50次，已完成92次，奖励80 RWB
成就奖励总计: 50 + 100 + 80 = 230 RWB
```

---

## 四、预期计算结果

### 4.1 RWB_DAILY_OUTPUT 计算结果

**输入参数：**
- 等级：1 (Tier 1)
- 等级倍率：1.0
- 质素系数：1.3（综合评分90分）
- 里程：8,008 km
- POS：19,998 HKD
- 换电次数：31次
- 成就奖励：230 RWB

**计算过程：**

```
里程挖矿RWB = 8008 × 0.30 × 1.0 × 1.3 = 3,123.12 → 3123 RWB

POS交易挖矿RWB = 19998 × 0.02 × 1.0 × 1.3 = 519.948 → 520 RWB

换电站奖励RWB = 31 × 5 = 155 RWB

成就奖励RWB = 230 RWB

总产出RWB = 3123 + 520 + 155 = 3,798 RWB

总收益RWB = 3798 + 230 = 4,028 RWB
```

**预期结果（driver_rwb_daily）：**
| 字段 | 值 |
|------|-----|
| calculate_date | 2026-03-30 |
| mileage | 8008 |
| pos_amount | 19998 |
| battery_swap_count | 31 |
| level_multiplier | 1.0 |
| quality_coefficient | 1.3 |
| mileage_mining_rwb | 3123 |
| pos_mining_rwb | 520 |
| battery_swap_reward_rwb | 155 |
| achievement_reward_rwb | 230 |
| total_rwb | 4028 |

### 4.2 RWB_SETTLEMENT 计算结果

RWB_SETTLEMENT 读取 driver_rwb_daily 的数据，更新到 driver_rwb_summary

**预期结果（driver_rwb_summary）：**
| 字段 | 值 |
|------|-----|
| calculate_date | 2026-03-30 |
| mileage_mining_rwb | 3123 |
| pos_mining_rwb | 520 |
| battery_swap_reward_rwb | 155 |
| achievement_reward_rwb | 230 |
| total_output_rwb | 3798 |
| total_income_rwb | 4028 |
| level_multiplier | 1.0 |
| quality_coefficient | 1.3 |
| settle_status | 1 (已结算) |
| issue_status | 1 (已发放) |

---

## 五、测试步骤

### 5.1 准备测试数据

```bash
# 执行SQL脚本
source sql/20260330.sql
```

### 5.2 运行定时任务

1. **运行 RWB_DAILY_OUTPUT** - 计算2026-03-30的每日RWB产出
2. **运行 RWB_SETTLEMENT** - 结算昨日RWB到汇总表
3. **运行 DRIVER_LEVEL_PROMOTION** - 评估司机等级晋升

### 5.3 验证结果

```sql
-- 1. 检查driver_rwb_daily数据
SELECT * FROM driver_rwb_daily WHERE driver_id = 22 AND calculate_date = '2026-03-30';

-- 2. 检查driver_rwb_summary数据
SELECT * FROM driver_rwb_summary WHERE driver_id = 22 AND calculate_date = '2026-03-30';

-- 3. 检查司机等级
SELECT id, level, mileage_total, pos_amount_total FROM driver_user WHERE id = 22;
```

---

## 六、定时任务执行顺序

| 顺序 | 任务名称 | 任务类型 | 说明 |
|------|----------|----------|------|
| 1 | QUALITY_SCORE | 质素评分计算 | 计算前一天的质素评分和质素系数 |
| 2 | RWB_DAILY_OUTPUT | 每日RWB产出计算 | 计算前一天RWB产出，存入driver_rwb_daily |
| 3 | RWB_SETTLEMENT | RWB产出结算 | 读取driver_rwb_daily，更新driver_rwb_summary |
| 4 | DRIVER_LEVEL_PROMOTION | 司机等级晋升 | 评估司机等级晋升或降级 |

---

## 七、相关表结构

### 7.1 driver_rwb_daily（每日RWB产出）
```sql
CREATE TABLE driver_rwb_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    driver_id BIGINT NOT NULL,
    calculate_date DATE NOT NULL,
    mileage DECIMAL(10,2),          -- 当日行驶里程
    pos_amount DECIMAL(12,2),      -- 当日POS交易额
    pos_count INT,                 -- 当日POS笔数
    battery_swap_count INT,        -- 当日换电次数
    level_multiplier DECIMAL(4,2),-- 等级倍率
    quality_coefficient DECIMAL(5,2), -- 质素系数
    mileage_mining_rwb DECIMAL(10,2), -- 里程挖矿RWB
    pos_mining_rwb DECIMAL(10,2),  -- POS交易挖矿RWB
    battery_swap_reward_rwb DECIMAL(10,2), -- 换电奖励RWB
    achievement_reward_rwb DECIMAL(10,2), -- 成就奖励RWB
    total_rwb DECIMAL(10,2),       -- 当日总RWB
    composite_score DECIMAL(5,2), -- 综合评分
    create_time DATETIME,
    update_time DATETIME,
    UNIQUE KEY uk_driver_date (driver_id, calculate_date)
);
```

### 7.2 driver_rwb_summary（RWB汇总）
```sql
CREATE TABLE driver_rwb_summary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    driver_id BIGINT NOT NULL,
    driver_name VARCHAR(50),
    driver_phone VARCHAR(20),
    calculate_date DATE NOT NULL,  -- 计算日期
    mileage_mining_rwb INT,        -- 里程挖矿RWB
    pos_mining_rwb INT,           -- POS交易挖矿RWB
    battery_swap_reward_rwb INT,  -- 换电站奖励RWB
    achievement_reward_rwb INT,   -- 成就奖励RWB
    continuous_work_bonus_rwb INT, -- 连续工作加成RWB
    total_output_rwb DECIMAL(10,2), -- 当月总产出RWB
    total_income_rwb DECIMAL(10,2),  -- 当月总收益RWB
    level_multiplier DECIMAL(4,2),-- 等级倍率
    quality_coefficient DECIMAL(5,2), -- 质素系数
    settle_status INT DEFAULT 0,  -- 结算状态：0-未结算 1-已结算
    issue_status INT DEFAULT 0,   -- 发放状态：0-未发放 1-已发放
    rank_in_company INT,          -- 公司内排名
    rank_percentage DECIMAL(5,2), -- 排名百分比
    rwb VARCHAR(10),              -- RWB趋势：上升/下降/持平
    last_day_rwb DECIMAL(10,2),  -- 昨日总RWB
    create_time DATETIME,
    update_time DATETIME,
    UNIQUE KEY uk_driver_date (driver_id, calculate_date)
);
```

---

## 八、成就配置

| 成就代码 | 成就名称 | 分类 | 目标值 | RWB奖励 |
|----------|----------|------|--------|---------|
| SWAP_BEGINNER | 换电新手 | 换电站 | 10次 | 50 |
| SWAP_REGULAR | 换电达人 | 换电站 | 30次 | 150 |
| PURE_SWAP_STAR | 换电之星 | 换电忠诚 | 10次 | 100 |
| MILEAGE_LEGEND | 里程传奇 | 里程 | 5000km | 200 |
| DIGITAL_BEGINNER | 数码先锋 | 数码先锋 | 50次 | 80 |