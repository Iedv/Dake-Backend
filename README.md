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

业务接口当前将学生数据保存到 `E:\Stu_data\`；使用注册等需要写文件的接口前，需确保此目录存在且可写。
