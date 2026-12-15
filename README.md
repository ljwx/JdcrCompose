# JdcrCompose

三个独立的 Kotlin Multiplatform 组件库，支持 Android、iOS arm64、JVM、JS 和 Wasm JS。Android 示例在 [app](app)。

| 模块 | 共享职责 | 平台边界 |
| --- | --- | --- |
| [jdcrnavigation](jdcrnavigation/src/commonMain/kotlin/com/jdcr/navigation) | Navigation3 返回栈、守卫、外部指令、转场与可选登录流程 | Android 使用 Lifecycle 的导航装饰器。其他端按页面 contentKey 持有 ViewModelStore，页面出栈后清理 |
| [jdcrpullrefresh](jdcrpullrefresh/src/commonMain/kotlin/com/jdcr/jdcrpullrefresh) | 嵌套滚动、阻尼、刷新周期、回弹与自定义刷新头 | 由调用方请求数据、获取权限和判断刷新结果 |
| [jdcrloadmore](jdcrloadmore/src/commonMain/kotlin/com/jdcr/jdcrloadmore) | 页脚、错误重试及空闲、加载、失败、到底四种状态 | Android 的 Paging 3 映射和 LazyListScope 扩展位于 [androidMain](jdcrloadmore/src/androidMain/kotlin/com/jdcr/jdcrloadmore) |

## 接入

已有 Android 项目可以继续使用聚合坐标 `com.github.ljwx:JdcrCompose:<版本>`。聚合 POM 引用三个子库，平台选择由 Gradle 完成。KMP 项目建议在实际使用的模块中按需声明依赖。

```kotlin
kotlin.sourceSets.commonMain.dependencies {
    implementation("com.github.ljwx.JdcrCompose:jdcrnavigation:$jdcrVersion")
    implementation("com.github.ljwx.JdcrCompose:jdcrpullrefresh:$jdcrVersion")
    implementation("com.github.ljwx.JdcrCompose:jdcrloadmore:$jdcrVersion")
}
```

发布库时要保留 Gradle 模块元数据及所需平台产物。只上传 Android AAR 无法供 iOS 使用。发布端与消费端的仓库都需要能解析各子模块。升级后重新编译应用。

### iOS 发布检查

JitPack 在 `0.6.0-SNAPSHOT` 的 iOS 模块描述中省略了元数据文件的 `-metadata` 后缀。为兼容这两种文件名，三个库在 `iosArm64` 和 `iosSimulatorArm64` 下都会发布内容相同的 `<模块>-<版本>-metadata.jar` 与 `<模块>-<版本>.jar`。平台二进制仍为 `.klib`。

发版后检查远端 `.module` 中 `MetadataElements-published` 指向的文件是否可下载且 SHA-256 匹配。消费项目可用 `./gradlew :app:shared:compileCommonMainKotlinMetadata :app:shared:compileKotlinIosArm64` 验证新版本。

## 刷新

```kotlin
JdcrPullRefresh(
    onRefresh = {
        if (model.refreshAndAwait()) PullRefreshResult.Success else PullRefreshResult.Failure
    },
) {
    MediaList()
}
```

回调应等待本次刷新需要的业务操作完成。需要主动触发、调整手势或自定义刷新头时，继续使用 `rememberPullRefreshState` 和 `JdcrPullRefresh(state = …)`。同一轮的第一个结果生效。异步回调使用本轮作用域的 `finish`，避免迟到的结果结束下一轮刷新。`state.finishRefresh()` 始终面向当前请求。

刷新中的上滑可收起刷新头并继续浏览。回调取消时清除刷新状态，离开组合时取消请求和动画。一般异常交给 `onRefreshError` 并显示失败。页脚重试只在错误状态生效，加载下一页由数据源负责。

## 构建与本地验证

使用 JDK 17、Android SDK 37.1、Gradle 9.5.0、Kotlin 2.4.21 和 Compose Multiplatform 1.13.0。版本定义见[版本目录](gradle/libs.versions.toml)。构建 Apple 平台产物需使用具备相应工具链的主机。

```sh
./gradlew :app:assembleDebug testAndroidHostTest jvmTest
./gradlew compileKotlinIosArm64 compileKotlinJs compileKotlinWasmJs
```

本地验证可指定独立 Maven 目录。以下命令发布聚合文件、共享元数据及指定平台的库，不会发布到远端。

```sh
./gradlew -Dmaven.repo.local="$PWD/build/test-repo" -Pversion=local-check \
  publishAggregatePublicationToMavenLocal publishKotlinMultiplatformPublicationToMavenLocal \
  publishAndroidPublicationToMavenLocal publishJvmPublicationToMavenLocal \
  publishIosArm64PublicationToMavenLocal publishJsPublicationToMavenLocal \
  publishWasmJsPublicationToMavenLocal
```
