# 发布 Revo UI 到 Maven Central

[返回首页](../README.md) · [工作流](../.github/workflows/maven-central.yml) · [组件库构建配置](../revo-ui/build.gradle.kts) · [Central Portal](https://central.sonatype.com/publishing/deployments)

只发布 `:revo-ui`，使用 [gradle.properties](../gradle.properties) 里的 `revoVersion` 作为唯一版本号

| Maven 模块 | 用途 |
| --- | --- |
| `io.github.reverienook:revo-ui` | 共享依赖入口和多平台元数据 |
| `io.github.reverienook:revo-ui-android` | Android AAR |
| `io.github.reverienook:revo-ui-desktop` | 桌面 JVM JAR |

应用只依赖共享入口，Gradle 按目标选择平台构件，三个模块都附带源码、Dokka HTML 文档和 POM

## 首次配置

### 1 · 验证命名空间

发布使用 GitHub 组织 [ReverieNook](https://github.com/ReverieNook) 的命名空间，无需购买域名或配置 DNS，Kotlin 包名仍为 `top.reverienook.revo.ui`

通过 GitHub 注册时，Central 自动验证的是个人用户名，组织需要单独验证，已有该命名空间发布权限的维护者可直接进入下一步

1. 登录 [Central Portal](https://central.sonatype.com/)，从头像菜单打开 **View Namespaces**，点击 **Add Namespace**，提交 `io.github.reverienook`
2. 复制该申请的 **Verification Key**，在 GitHub 组织 `ReverieNook` 下创建同名的临时公开空仓库，仓库地址应为 `https://github.com/ReverieNook/<Verification Key>`
3. 回到 Portal，点击 **Verify Namespace** 并确认，等状态变为 `Verified` 后即可删除临时仓库，详见 [Sonatype 命名空间验证说明](https://central.sonatype.org/register/namespace/)

临时仓库只需要用 Verification Key 命名，切勿在仓库中填写发布令牌、私钥或口令

### 2 · 设置发布凭据

在 [User Tokens](https://central.sonatype.com/usertoken) 生成专用令牌并记录到期时间，把返回的两项凭据和签名信息填入 [GitHub Environments](https://github.com/ReverieNook/RevoUI/settings/environments) → `maven-central` → Environment secrets

| 名称 | 内容 |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME` | Portal 令牌的 Username |
| `MAVEN_CENTRAL_PASSWORD` | Portal 令牌的 Password |
| `SIGNING_KEY` | ASCII 装甲格式的完整 PGP 签名私钥，保留首尾标记和换行 |
| `SIGNING_PASSWORD` | 签名私钥的保护口令 |

使用令牌生成页面给出的值，账号登录密码不能用来发布，详见 [令牌生成说明](https://central.sonatype.org/publish/generate-portal-token/)

环境的 Deployment branches and tags 选择 Selected branches and tags，仅添加类型为 Tag 的 `v*` 规则，限制发布凭据的使用范围

### 3 · 准备签名

已有受口令保护且公钥已公开的签名密钥可直接使用，新建时建议用独立的发布身份，公钥上的名称和邮箱会公开

以下命令在维护者自己的终端执行，将示例身份换成实际的公开联系信息，按提示设置口令

```sh
gpg --quick-generate-key "Revo UI Releases <release@example.org>" rsa3072 sign 2y
gpg --list-secret-keys --keyid-format long
```

用新密钥的完整指纹替换 `FINGERPRINT`，只向公钥服务器发送公钥，详见 [Sonatype 签名说明](https://central.sonatype.org/publish/requirements/gpg/)

```sh
gpg --keyserver hkps://keyserver.ubuntu.com --send-keys FINGERPRINT
```

已登录 GitHub CLI 时，可直接把加密私钥通过管道交给 GitHub，再按提示录入口令

```sh
gpg --armor --export-secret-keys FINGERPRINT | gh secret set SIGNING_KEY --env maven-central --repo ReverieNook/RevoUI
gh secret set SIGNING_PASSWORD --env maven-central --repo ReverieNook/RevoUI
```

不要把私钥、口令或令牌写入仓库、提交记录、构建日志或聊天，保留离线备份并在到期前轮换

## 无密钥检查

发布工作流先用 `:revo-ui:checkKotlinAbi` 核对双端公开签名，遇到差异时按 [API 变更流程](API.md#维护公开接口) 审查，发布任务不会更新基线

在 [Actions → Maven Central](https://github.com/ReverieNook/RevoUI/actions/workflows/maven-central.yml) 点 Run workflow，仅运行测试、构建和本地发布检查，手动选择标签也不会上传

本地可用 JDK 17 和 Android SDK 36 执行

```sh
./gradlew :revo-ui:checkKotlinAbi :revo-ui:desktopTest :revo-ui:testAndroidHostTest :showcase:desktopTest
./gradlew :androidApp:lintDebug :androidApp:assembleDebug :desktopApp:classes
./gradlew :revo-ui:publishAllPublicationsToVerificationRepository
python3 scripts/check_publication.py "$(sed -n 's/^revoVersion=//p' gradle.properties)"
```

本地仓库位于 `revo-ui/build/verification-repo`，可在独立项目的依赖仓库列表加入该目录，使用共享坐标和当前版本号试用，无需访问 Central 或写入全局 Maven 缓存

## 正式发布

1. 更新 `revoVersion`，例如 `0.1.0`，合并到 `main` 后先运行无密钥检查
2. 核对提交和版本，标签须符合 `vX.Y.Z` 或带数字的 `-alpha`、`-beta`、`-rc` 预发布格式
3. 确认要对外发布时，才在对应提交上创建并推送标签

```sh
version=$(sed -n 's/^revoVersion=//p' gradle.properties)
git tag -a "v$version" -m "Revo UI $version"
git push origin "refs/tags/v$version"
```

推送新标签会触发自动发布，普通分支推送、删除标签或手动运行不会发布

工作流先核对版本和提交是否在 `main` 历史中，再执行测试和 [产物检查](../scripts/check_publication.py)，通过后另起独立作业读取环境密钥，在内存中签名并通过 [Central Portal](https://central.sonatype.org/publish/publish-portal-api/) 自动发布，等待 `PUBLISHED` 状态

若签名或上传失败，先看 [工作流记录](https://github.com/ReverieNook/RevoUI/actions/workflows/maven-central.yml) 和 [Portal 部署状态](https://central.sonatype.com/publishing/deployments)，确认尚未发布再处理，超时期间 Central 可能仍在处理

已发布版本不可覆盖，修复后使用新版本和新标签，首次成功后在 [Central 构件页](https://central.sonatype.com/artifact/io.github.reverienook/revo-ui) 核对版本
