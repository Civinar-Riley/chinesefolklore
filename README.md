# 莱利的中式民俗 · Chinese Folklore

在 Minecraft 里种一片桃林，用青砖灰瓦和回纹窗格围出小院。夜里点亮桃木灯笼，在青铜鼎里燃一炷香。

![桃木庭院实机截图](预览图/01-桃木庭院.png)

当前为第一阶段开发版 `0.1.0-alpha.1`，适用于 **Minecraft Java 版 1.21.1 · NeoForge**。已实现桃木建筑与船只、十种木材的回纹和龙纹窗格、桃木灯笼、青铜鼎与燃香、糯稻种植和朱砂矿物。后续玩法见[开发计划](中式民俗模组开发计划_规范版.md)。

## 实机截图与模型预览

| [十种木材双纹窗格](预览图/02-十种木材双纹窗格.png) | [三足圆鼎与四足方鼎](预览图/03-三足圆鼎与四足方鼎.png) | [桃木船与运输船](预览图/04-桃木船与运输船.png) |
|:---:|:---:|:---:|
| [朱砂矿石与晶簇](预览图/05-朱砂矿石与晶簇.png) | [夜间桃木灯笼](预览图/06-夜间桃木灯笼.png) | [器物与建筑构件模型图](预览图/07-器物与建筑构件.png) |

## 运行与构建

使用 Java 21。客户端和服务端均需安装 NeoForge 21.1.268、GeckoLib 4.9.6、Curios 9.5.1 和 Patchouli 1.21.1-93。这里列出的是本项目构建时使用的版本，兼容范围见[模组配置](src/main/resources/META-INF/neoforge.mods.toml)。

在项目根目录执行以下命令。Windows PowerShell 下将 `./gradlew` 换成 `.\gradlew.bat`。

```sh
./gradlew build
```

成品位于 `build/libs/`，文件名格式为 `chinesefolklore-1.21.1neoforge-年月日-当天版次.jar`。日期默认取北京时间，版次默认是 `1`。同一天再次发版时，手动将 `releaseNumber` 加一。需要复现某一天的文件名时，可用 `releaseDate` 指定八位日期。

```sh
./gradlew build -PreleaseDate=20261228 -PreleaseNumber=1
# build/libs/chinesefolklore-1.21.1neoforge-20261228-1.jar
```

运行游戏测试可使用 `./gradlew -PgameTests runGameTestServer`。测试模式不会生成发布包。详见[第一阶段测试记录](测试记录/第一阶段.md)。

## 许可证

[MIT](LICENSE) © 2026 Civinar-Riley
