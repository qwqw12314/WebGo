# WebGo

液态玻璃风格的 Android 手机浏览器。原生 WebView，多标签 + 书签/历史/下载/设置 + 无痕模式 + 磁贴起始页。纯原生 APK，无后端依赖。

- 包名 `com.dsh.webgo`，`minSdk 8` / `targetSdk 34`
- 图标 `res/drawable/icon.png`

## 功能

- **液态玻璃 UI**：深色渐变底 + 半透明玻璃磁贴 + 高光描边
- **磁贴起始页**：玻璃搜索框 + 快捷磁贴（书签/历史/下载/设置/无痕/新建标签）+ 常用站点磁贴
- **多标签页**：最多 4 个，玻璃 chip 横排，切换/关闭
- **书签 / 历史 / 下载**：各自独立管理页，可打开/删除/清除
- **5 搜索引擎**：Google / Bing / 百度 / 360 / 搜狗（默认百度）
- **无痕模式**：开启时不记历史
- **设置页**：默认引擎、默认首页、字体大小、无痕开关、清除数据

## 源码结构

```
src/com/dsh/webgo/
  Browser.java            共享层：引擎表 / 配色 / glass() 工厂 / 设置读写 / JSON 存储
  MainActivity.java       主界面：多标签 + 磁贴起始页 + 菜单 + 下载监听 + 无痕
  BookmarksActivity.java  书签
  HistoryActivity.java    历史
  DownloadsActivity.java  下载
  SettingsActivity.java   设置
res/
  values/strings.xml
  drawable/icon.png
AndroidManifest.xml
build.sh                  构建脚本
```

数据用 JSON 存于应用 `filesDir`：`bookmarks.json` / `history.json` / `downloads.json`。

## 构建

构建脚本 `build.sh` 走一条特殊工具链（proot Ubuntu + `qemu-x86_64` 跑 x86_64 的 aapt2/zipalign + 原生 javac/d8）：

```
aapt2(compile+link) → javac → d8 → 打包 classes.dex → zipalign → apksigner
```

环境要求（见 `build.sh` 开头）：
- `/root/android-sdk`（build-tools 34.0.0 + platforms/android-34）
- `qemu-x86_64` + x86_64 sysroot（`/opt/x86_64-libs`，由 `libs/*.deb` 解压构建，故 `libs/` 不入库）
- JDK 17（javac/d8/jar/keytool/apksigner 原生跑）

```bash
bash build.sh        # 产物 out/WebGo.apk
```

## 安装

```bash
adb install out/WebGo.apk
# 或把 WebGo.apk 拷到手机，文件管理器点它安装（允许"未知来源"）
```

---

*本地构建，无后端、无第三方 SDK。*
