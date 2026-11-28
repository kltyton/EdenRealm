# Blockbench 实体结构命名转换

离线、双向切换 `.bbmodel` 的结构名称，只用于编辑器工程交接；不接入 Java、运行时、构建或 DataGen。

## 文件

- `rename_entity_project.py`：转换 CLI，Python >=3.13，仅标准库。
- `ice_crystal_pegasus.profile.json`：冰晶独角天马的 UUID 命名档案。

## 正式路径

- 生产工程：`G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\ice_crystal_pegasus.bbmodel`
- 画师工程：`G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\artist\冰晶独角天马.bbmodel`
- 命名档案：`G:\weituo\code\26.2\Eden Realm\tools\blockbench\naming\ice_crystal_pegasus.profile.json`

正式批次负责创建 `artist` 目录并生成两个版本；本 CLI 只写指定的单个文件，不创建目录。

## 用法

在仓库根目录执行：

```bat
cd /d "G:\weituo\code\26.2\Eden Realm"

uv run --python 3.13 python -m tools.blockbench.naming.rename_entity_project --profile "G:\weituo\code\26.2\Eden Realm\tools\blockbench\naming\ice_crystal_pegasus.profile.json" --to artist "G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\ice_crystal_pegasus.bbmodel" "G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\artist\冰晶独角天马.bbmodel"

uv run --python 3.13 python -m tools.blockbench.naming.rename_entity_project --profile "G:\weituo\code\26.2\Eden Realm\tools\blockbench\naming\ice_crystal_pegasus.profile.json" --to runtime "G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\artist\冰晶独角天马.bbmodel" "G:\weituo\code\26.2\Eden Realm\build\artwork\ice_crystal_pegasus\ice_crystal_pegasus.bbmodel"
```

也可使用 `python -m tools.blockbench.naming.rename_entity_project ...`。`--to artist` 输出画师原名或中文名；`--to runtime` 输出生产英文名。输入和输出必须是不同路径；输出已存在时会覆盖，回写正式路径前确认内容。

## 转换范围

只修改这些实际名称字段：

- `groups[].name`
- `elements[].name`
- `outliner` 中带 `name` 的节点（兼容旧式内联分组；当前原生 UUID outliner 通常没有该字段；旧式节点仍须带 `uuid`，否则报错）
- `animations[].name`
- 骨骼动画器 `animations[].animators[uuid].name`

UUID、父子顺序、枢轴、关键帧、Molang、贴图与内嵌 base64、UV 及其他未知字段均保持不变。`effect` 等非骨骼动画器原样保留。不会在任意 JSON 文本中做全局替换。

## Profile 规则

档案按 UUID 索引，不按名称反查，因此同名的重复元素也能正确往返：

```json
{
  "format": 1,
  "entity": "ice_crystal_pegasus",
  "groups": {
    "4df2e2df-6ceb-d143-79b9-f2902384a321": {
      "runtime": "body",
      "artist": "Body"
    }
  },
  "elements": {},
  "animations": {}
}
```

示例省略了其余条目；实际档案必须覆盖输入中的全部分组、元素和动画。

- `runtime` 必须是生产英文 ASCII 名称。
- `artist` 保留原工程名称；新增眼睛或辅助骨骼使用明确中文名。
- 每个输入中的分组、元素和动画都必须有对应 UUID 条目。
- 骨骼动画器键必须是对应分组 UUID。
- 画师新增眨眼动画、辅助分组或元素时，先按 UUID 在 Profile 补上 `runtime`（英文）和 `artist`（原名或中文）条目，再执行 `--to runtime`；未知映射会报错并在写文件前停止。
- 缺少或未知映射时直接报错并列出位置，不写出半成品，不会把画师名称泄漏进运行时版本。

## 注意

- 不创建备份或临时文件；转换前请自行确认输出路径。
- 当前档案只包含 `ice_crystal_pegasus`；其他实体复制档案并替换条目。
- 本工具只写指定输出文件，不就地修改输入工程，也不生成游戏运行资源。
