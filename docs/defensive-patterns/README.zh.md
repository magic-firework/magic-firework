# README.zh.md

[English](README.md) | 中文

本目录收录本仓库真实交付过的缺陷类别，写成评审可以直接套用到 diff 上的形式。

## 为什么有这些规则

四条习惯贯穿后面的规则，也约束新规则：把正确性写进结构，而不是事后补偿；每份契约只声明一次；为每一份被丢弃的输入记账；要求评审能复跑的证据。

## 改什么先读什么

| 改动 | 先读 |
|---|---|
| 内容解析、网络边界或持久化边界 | [general.md](general.zh.md) |
| 物品标签、蓝图或配方 | [general.md](general.zh.md)、[docs/content-format.md](../content-format.zh.md) |
| 运行时生命周期或 tick 预算 | [general.md](general.zh.md)、[docs/architecture.md](../architecture.zh.md) |
| 其余改动 | [general.md](general.zh.md) |

## 一条规则包含什么

每条规则固定六段，顺序不变：祈使句规则名、它阻止的缺陷类别、评审时套用的判据、什么不算违规与谁能批准例外、正例、带症状与复现条件的反例。

## 什么样的规则可以进来

只有同类缺陷在本仓库至少发生过一次，且首次发生处能引用 `docs/postmortem/YYYY-MM-DD-<topic>.md` 里记录它的事故复盘时，规则才可以进来；没有这条证据的规则删除，不放宽。

## 新增一条规则

把规则连同六段写进 `general.md`，并在同一次改动里落地本页的配对文件。判据套不到 diff 上的规则不进来。

能由门禁判定的规则写进 `scripts/verify-*.ts`；规则原文留在这里，门禁文件头引用它。
