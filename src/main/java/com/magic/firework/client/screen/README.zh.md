# com.magic.firework.client.screen

[English](README.md) | 中文

## Summary

编辑器界面渲染所用的文本与几何：固定布局、把页面变成槽位列表的步骤表，以及显示在台子上方的属性行。与服务端共享，因此两侧对一页包含什么的理解一致。

## Configuration

没有配置字段。每个槽位位置与每个标签都是本包里的常量或翻译键。

## Semantics

- 布局是数据而不是绘制：界面读取它，测试不需要窗口就能断言一个槽位。
- 所有玩家可见字符串都是翻译键，键值里带显示数值或 id 的 `%s` 槽。

## Extension Points

- 新页面或新槽位从 `EditorLayout` 与 `EditorSteps` 开始；客户端源集里的绘制代码消费它们。

## Limitations

- 包名与 `src/client/java` 共享：渲染器与界面类在那里，这一半必须与它们保持无关。

## Model Experience

编辑器的布局一半；绘制一半是客户端源集里同名的目录，agent 需要确认自己打开的是哪一个。
