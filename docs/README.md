# 文档索引

- [架构与数据契约](architecture.md)：代码边界、SQLite、正文 JSON 与备份格式。
- [当前功能概览](app-current-state.md)：用户可见功能与主要行为。
- [页面说明](screens/)：首页、日记、足迹、搜索和设置的实现边界。
- [横屏与可变窗口](landscape-and-foldables.md)：不同窗口尺寸下的布局约定。
- [发布与签名](release.md)：版本、签名、APK 构建和校验。
- [对象存储镜像下载源](update-source-mirror.md)：更新镜像的 OSS V4 签名、配置、发布、成本与待办。

历史设计草案、迁移过程记录和逐轮 UI 截图不作为当前实现说明；Git 历史保留其变更记录。

## 文档约定

- Markdown 链接（含 `.refactor/` 记录）一律使用仓库相对路径，不写 `/Users/...` 这类本机绝对路径；`python3 tools/verify_docs.py` 会检查所有 `.md` 文件。
