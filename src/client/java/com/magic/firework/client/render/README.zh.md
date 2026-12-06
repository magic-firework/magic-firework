# com.magic.firework.client.render

[English](README.md) | 中文

## Summary

实体渲染器：把火箭画成它所来自的物品，这让实体在有理由之前保持没有模型。

## Configuration

没有配置字段。贴图是选定的原版物品贴图。

## Semantics

- 渲染器读取实体携带的物品堆叠；它不模拟也不预测运动。

## Extension Points

- 新的视觉表现是客户端入口里注册的新渲染器，而不是这个类里的分支。

## Limitations

- 没有实体模型，因此会动的火箭需要第二个渲染器。
- 仅客户端，并由客户端入口注册。

## Model Experience

一个渲染器类；它需要的注册在客户端入口里，因此 agent 在那边添加渲染器而不是在这里。
