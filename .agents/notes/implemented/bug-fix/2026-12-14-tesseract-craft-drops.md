# Agent Note: 超立方体批量合成按成品上限分堆交付

Status: implemented

## Problem

Fabric 26.4 的超立方体一次合成并丢出 512 块白桦木板时，服务端已经扣掉 128 根原木，地面却只有一个数量为 512 的实体。保存时物品数量超出编码范围，同一实体下次加载时只剩空气。连续八次各丢 64 块能完整保存。频道装不下且背包已满时，余量也可能一次落地。

## Decision

[菜单](../../../../targets/fabric-26.4/src/main/java/committee/nova/mods/avaritia/common/menu/TesseractMenu.java)仍按原有配方份数扣料一次，交付量只取实际完成的份数乘单份产量。频道只转交未接收的余量。[分堆函数](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TesseractOutput.java)按成品自身的堆叠上限，从原样板独立复制每堆，保留标签或组件。背包仍先补主栏，再补快捷栏，最后仅丢出剩余物品。

三个 Fabric 目标、Forge 1.20.1 和 NeoForge 1.21.1 原先都将多份产物合成一堆落地，现共用上述逻辑。NeoForge 1.21.11、26.1.2 和 26.3 已按配方逐份交付，保留各自的合成循环。

## Alternatives considered

固定按 64 切分会超过低上限物品的容量。按每堆重新请求合成会重复取整，例如每份三件时，八次请求 64 件会多扣材料。仅在保存时截断会损失已扣料的成品。

## Consequences

一批产物可能产生多个实体。既有存档格式不变，已丢失的物品没有足够信息恢复。[分堆回归](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/common/menu/TesseractOutputTest.java)覆盖整堆、尾堆、不可堆叠和零产出。专服另需比较一次 512 和八次 64，延迟保存并换进程核对实体、组件及频道余量。
