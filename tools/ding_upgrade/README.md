# 双鼎旧存档升级验收

用独立验收模组加载实际发布 JAR，依次启动四次真实 Minecraft 客户端。受测模组只加入运行时依赖；本工程不编译其源码，也不打进正式安装包。

完整结果见[双鼎旧存档升级记录](../../测试记录/第六阶段-双鼎旧存档升级.md)。

## 运行环境

Java 21、Gradle 8.12.1、Minecraft 1.21.1、NeoForge 21.1.268。预先备齐 GeckoLib 4.9.6、Curios 9.5.1+1.21.1、Patchouli 1.21.1-93-NEOFORGE 的运行 JAR、NeoForge 依赖及客户端资源。构建与客户端运行放在已授权的 instabox。

## 顺序与参数

四次运行使用同一个新建会话名，每阶段须正常保存退出后再进行下一阶段：

| `stage` | `candidate` | 检查内容 |
| --- | --- | --- |
| `seed` | `chinesefolklore-1.21.1neoforge-20261231-3.jar` | 在旧版建立 92 种鼎状态、两座续香用鼎、远处的两座鼎及落地香，保存旧档。 |
| `upgrade` | `chinesefolklore-1.21.1neoforge-20261231-8.jar` | 打开旧档，检查原始数据，新增四向共八座鼎，在旧鼎里点燃第二批香并留下未点燃香。 |
| `restart` | 第 8 版同一 JAR | 重启同一世界，实际执行到期刻，核对服务端与客户端三阶段状态；重新加载远处区块并保存。 |
| `cooled` | 第 8 版同一 JAR | 再次重启，检查燃尽结果、剩余未点燃香、物品和单份掉落没有变化。 |

例如，在项目根目录运行第一阶段；其余阶段替换 `stage` 和 `candidate`，保持 `session` 一致：

```sh
gradle -p tools/ding_upgrade --offline --no-daemon --max-workers=1 \
  -Psession=upgrade_check_001 -Pstage=seed \
  -Pcandidate=/absolute/path/chinesefolklore-1.21.1neoforge-20261231-3.jar \
  -PruntimeMods=/absolute/path/runtime-mods runClient
```

每个全新测试换一个会话名。`seed` 遇到已有 `saves` 会拒绝覆盖。Linux 无显示器时使用 `ALSOFT_DRIVERS=null LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a` 启动 Gradle。客户端默认 1440 × 900；中文、固定视角和取景在本工程中配置。

每阶段应同时满足退出码为 0、日志出现 `DING_OK <stage>` 和正常保存信息、`build/worlds/<session>/<stage>.ok` 存在。`restart` 另生成 `BOTH.png`、`SECOND.png`、`SPENT.png`。不能只凭游戏窗口出现或 Gradle 成功启动判定通过。
