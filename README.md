# 日报助手（Kotlin Android 应用）

按《xxserver 接入文档》的契约，拉取服务端每日 00:00 UTC 刷新的**当日简报**，内容有变化时推送系统通知，并把历史简报以 JSON / CSV 文件归档。

## 功能

- **写死的服务地址**：`core/ApiConfig.kt` 的 `BASE_URL` 改一处即可，或执行 `bash tools/set_endpoint.sh <地址>`。客户端路径固定为 `/api/v1/brief`。
- **严格按文档渲染**：要点按 `no` 升序渲染不重排；免费资源按 `actions` 渲染按钮。
- **按钮契约（第 3 节）**：未知 `type` 静默忽略；只渲染 `http://`/`https://` 绝对地址（`javascript:`、`file:`、`intent:` 一律丢弃）；保持数组顺序；`label` 原样显示；`style` 只影响配色，未知值按 `default`；`actions` 为空时不占位。
- **降级态**：`source = "rules"` 时仍正常展示要点，并标注降级原因。
- **错误码**：503（还没跑过第一轮）、409（手动刷新中）、404（日期不存在）、400（参数错误）各有可读提示。
- **有变化才通知**：按正文与要点内容算指纹去重，`generated_at` 变化不算内容变化。
- **每天定时拉取**：AlarmManager 在设定时间触发；也可随时点「立即拉取并通知」。
- **历史简报**：菜单可切换查看往期，最多保留 30 份，按天覆盖。
- **可选 Token**：设置里填 Token 后作为 `Authorization` 请求头发送。
- **文件存储**：简报存 `briefs.json`，配置存 `config.json`，均可导出 CSV / JSON。

## 接口

客户端调用 `GET /api/v1/brief`（可选 `?pretty=1`）。响应结构见接入文档第 2 节：

```json
{
  "text": "今日 AI 资讯集中在安全治理与模型发布。",
  "points": [ { "no": 1, "text": "前 OpenAI 与 Anthropic 安全人员推动立法减缓前沿 AI 开发。" } ],
  "freebies": [
    { "no": 1, "title": "89 Free AI APIs", "source": "Google News·免费 AI 资源",
      "url": "https://news.google.com/...",
      "actions": [ { "type": "link", "label": "直达", "url": "https://news.google.com/...", "style": "primary" } ] }
  ],
  "freebies_note": "免费资源以 API 额度与开源模型为主。",
  "source": "llm", "model": "hy4flash-free", "generated_at": "2026-12-13T13:12:00Z"
}
```

服务端返回的 `format=text` 纯文本也能解析（退化为单段正文）。
服务端每天 00:00 UTC（北京 08:00）刷新，建议 00:05 UTC 之后拉取；App 默认通知时间设为 09:00，可在设置里改。

## 构建

需要 JDK 17+（本机用 JDK 21）与 Android SDK（compileSdk 35、build-tools 35.0.0）。

```bash
export JAVA_HOME=/root/.sdkman/candidates/java/current
export ANDROID_HOME=/root/android-sdk
./gradlew :app:assembleDebug          # 调试包
./gradlew :app:assembleRelease        # 发布包（用 debug 签名，可直接安装）
./gradlew :app:testDebugUnitTest      # 单元测试
```

安装到手机：

```bash
adb install -r dist/日报助手-1.0.0.apk
```

首次使用会申请「通知」权限（Android 13+），拒绝则通知无法弹出。

## 数据位置

| 内容 | 路径 |
| --- | --- |
| 简报历史 JSON | `/data/data/com.dsh.notifykeeper/files/notifykeeper/briefs.json` |
| 配置 JSON | `/data/data/com.dsh.notifykeeper/files/notifykeeper/config.json` |
| 导出 CSV / JSON | `/storage/emulated/0/Android/data/com.dsh.notifykeeper/files/exports/` |

CSV 每行一条要点或免费资源：`date,kind,no,text,title,source,url,actions`。

## 单元测试

纯 JVM 单元测试：

- `BriefParserTest` — 文档结构解析、`no` 升序、未知字段忽略、字符串数字容错、降级态、纯文本兜底
- `BriefActionTest` — **按钮契约第 3 节的全部规则**：未知 type 忽略、非 http 协议丢弃、顺序保持、style 降级、actions 为空
- `BriefFetcherTest` — 指纹去重、Token 请求头、503/409/404/400 错误语义
- `ScheduleCalculatorTest` — 每日定时时间计算
- `CsvExporterTest` — CSV 表头与转义
- `BriefStoreTest` / `AppConfigStoreTest` — 文件读写、同日覆盖、损坏回退

## 本地 mock 服务

`tools/mock_api.py` 按接入文档实现了 `/api/v1/brief`、`/api/v1/digest`、`/healthz`，返回结构与文档一致，并在 freebies 里故意放了未知 type 与 `javascript:` 按钮用于验证过滤：

```bash
python3 tools/mock_api.py 18080
# 再把 ApiConfig.BASE_URL 改成 http://127.0.0.1:18080
```
