# demo

## 运行环境

- JDK 17（`JAVA_HOME` 指向 JDK 目录）
- Maven 3.9.9（项目已提供 Maven Wrapper）
- Spring Boot 3.4.3

Jackson、Lombok 和 Maven 插件版本由 Spring Boot 父 POM 统一管理。

## 构建与启动

在项目根目录打开 PowerShell：

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

首次使用 Wrapper 需要联网下载 Maven；缺少的依赖也需要联网下载。
如果已将 Maven 解压到项目的 `tools\apache-maven-3.9.9`，可直接运行：

```powershell
.\build.cmd
.\run.cmd
```

以上命令将依赖缓存保存在项目内的 `.maven/repository`，适用于只能写入当前项目目录的环境。
构建日志保存在 `.maven/build.log`。脚本内已处理日志重定向，无需在命令后追加重定向符号。

启动后访问 <http://localhost:8081/api/hello>，预期返回 `Hello, World!`。
按 `Ctrl+C` 停止服务。

也可以运行构建生成的可执行 JAR：

```powershell
java -jar .\target\demo-0.0.1-SNAPSHOT.jar
```

学生数据默认保存到运行目录下的 `./tmp/用户名.json`，目录会在启动时自动创建，并已由 Git 忽略。从 `demo` 目录启动时，数据位于 `demo/tmp/`；从其他目录启动时，相对路径也会随之改变。

可通过 `application.properties` 中的 `app.data-dir` 修改存放目录，或启动时传入 `--app.data-dir=./data`。已有数据不会自动迁移；如需继续使用，请自行复制原有用户 JSON 文件到新目录。
