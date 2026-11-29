# CurseForge 上传填表参考

## 项目基本信息

| 字段 | 填写内容 |
|---|---|
| Project name | `Minimap Train Overlay` |
| Summary（一句话） | `Draws Create's railway network and trains on Xaero's Minimap, with the same colours and data as Create's own world map.` |
| 中文简介（如需） | `在小地图上绘制 Create 的铁路网络与列车，配色与数据与大地图完全一致。` |
| Categories | `Technology`、`Utility`、`Adventure`（可选 `Map and Information`，若分类树里有） |
| Main language | English（描述里已附中文段落说明） |
| License | MIT |
| Source URL | `https://github.com/Experienced-Butter/XaeroTrainOverlay` |
| Issue tracker | 同上，`/issues` |

## 文件（Files）

| 字段 | 填写内容 |
|---|---|
| File | `minimaptrainoverlay-1.0.0.jar`（在 `release/` 里） |
| Display name | `Minimap Train Overlay 1.0.0` |
| Release type | Release |
| Game version | `1.21.1` |
| Mod loader | `NeoForge` |

Changelog（可直接粘贴）：

```
1.0.0 - first release

- draws Create's railway network on Xaero's Minimap, on top of nothing and under your waypoints
- draws trains with the station screen's "Color on Maps" colour
- AUTO / OFFICIAL / VECTOR render modes: reuses Create's own train map renderer when the minimap is
  square and locked north, uses a vector renderer otherwise
- adjustable line width, colour, opacity, height fade, sampling and train marker size
- in-game settings via F9, an XTO button on Xaero's world map, or Mods -> Config
- English / 简体中文 / 繁體中文
```

## Relations（依赖关系，重要）

| 项目 | 类型 | 说明 |
|---|---|---|
| Create | **Required** | 数据来源，缺了没有轨道可画 |
| Xaero's Minimap | **Required** | 渲染宿主 |
| XaeroLib | **Required** | 新版 Minimap 必需的前置库 |
| Xaero's World Map | Optional | 装了之后大小地图显示同一套网络 |

填了 Required 之后，玩家缺前置时 CurseForge 客户端会直接提示并帮忙装。

## 图片素材

| 用途 | 文件 | 说明 |
|---|---|---|
| Project logo（400×400 起） | `release/logo-400.png` | 小地图截图 + 主题紫边框 |
| 小图标备用 | `release/logo-128.png` | 同上，128×128 |
| 画廊 1 | `release/gallery-minimap.png` | 小地图特写：网络线 + 列车 + 航点在上层 |
| 画廊 2 | `release/gallery-ingame.png` | 全景：轨道上的列车 + 左上角小地图 |
| 画廊 3（可选） | 自己截 | 设置界面 / 世界地图上的 XTO 按钮 |

## 上传前自检

- [ ] 确认 `release/minimaptrainoverlay-1.0.0.jar` 是最新构建（`gradlew clean build` 后复制）
- [ ] 游戏里确认 mod 列表图标正常（icon.png 已打进 jar，`logoFile="icon.png"`）
- [ ] 描述里的截图链接可访问（用的是 GitHub raw 地址，仓库需为 public）
- [ ] 依赖关系填好三项 Required
- [ ] 许可证选 MIT，并在文件页勾选同意 CurseForge 条款
