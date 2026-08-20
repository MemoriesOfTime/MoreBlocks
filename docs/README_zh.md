# MoreBlocksNukkit

<img src="icon.png" alt="MoreBlocks Logo" width="256" />

[English Version / 英文版本](../README.md)

**MoreBlocksNukkit** 是从 **MoreBlocksAllay** 移植而来的 Nukkit-MOT 服务器插件，
添加了 2023 种新的方块变体。这是为 Nukkit-MOT 服务器平台改编的版本。

## 功能特性
- 2023 种自定义方块变体（17 种形状 × 119 种材质，覆盖至 MC 1.21.124 的全部原版建筑材料）
- 方向 + 垂直半模型变换
- 切石机配方
- 创造模式下的“建筑”分类
- 数据驱动设计（所有方块定义都在 `moreblocks/data.json` 中）

## 截图

<img src="creative.jpg" alt="创造模式菜单" width="700" />
<img src="creative2.jpg" alt="创造模式菜单 2" width="700" />
<img src="craft.jpg" alt="切石机配方" width="700" />

## 要求
- Nukkit-MOT 服务器
- Java 17

## 安装
1) 构建：
```bash
./gradlew build
```

2) 将 `build/libs/MoreBlocks-0.1.1.jar` 复制到服务器的 `plugins` 目录。
无需手动配置资源包：Nukkit-MOT 会自动将插件内置的 `assets/resource_pack/`
（方块几何模型 + 贴图映射）作为资源包下发给客户端。

> 注意：修改 `assets/resource_pack/` 内任何文件后，需要提升 `manifest.json` 中的
> 资源包版本号，否则客户端会继续使用缓存的旧资源包。

### 构建选项
```bash
# 清理并构建
./gradlew clean build

# 构建并自动复制到服务器插件目录
./gradlew build -PautoCopy=true

# 自定义服务器目录
./gradlew build -PautoCopy=true -PserverPluginsDir="your/custom/path"
```

## 使用方法
- 方块位于 **创造模式 > 建筑** 分类下。
- 配方可在 **切石机** 中使用。

## 支持的语言
bg_BG, cs_CZ, da_DK, de_DE, el_GR, en_GB, en_US, es_ES, es_MX, fi_FI, fr_CA, fr_FR,
hu_HU, id_ID, it_IT, ja_JP, ko_KR, nb_NO, nl_NL, pl_PL, pt_BR, pt_PT, ru_RU, sk_SK,
sv_SE, tr_TR, uk_UA, zh_CN, zh_TW

## 项目结构
```
src/main/java/moreblocks/
├── MoreBlocksPlugin.java      # 主插件类
├── MoreBlocksData.java        # 方块定义的数据加载器
└── RotatableCustomBlock.java  # 可旋转方块实现

src/main/resources/
├── plugin.yml                 # 插件描述符
└── moreblocks/
    └── data.json              # 方块和配方定义
```

## 原始项目
该项目是从 [MoreBlocksAllay](https://github.com/ClexaGod/MoreBlocksAllay)（Allay 服务器版本）移植而来。

## 许可证
该项目根据 `LICENSE` 中的条款进行许可。