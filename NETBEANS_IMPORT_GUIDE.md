# NetBeans IDE 导入指南

## 项目配置优化完成

### 1. NetBeans IDE 配置文件已创建

✅ **已创建的配置文件：**
- `nbproject/project.xml` - NetBeans项目配置
- `nbproject/project.properties` - 项目属性配置
- `manifest.mf` - JAR清单文件
- `pom.xml` - Maven支持配置

### 2. 项目结构已优化

✅ **标准Maven目录结构：**
```
MCScanX_JavaVersion/
├── src/
│   ├── main/java/          # 主要源代码
│   │   ├── org/mcscanx/    # 核心包
│   │   ├── examples/       # 集成示例
│   │   └── ...
│   └── test/java/          # 测试代码
├── nbproject/              # NetBeans配置
├── build.xml               # Ant构建文件
├── pom.xml                 # Maven配置
└── ...
```

## NetBeans IDE 导入步骤

### 方法1: 作为NetBeans Java项目导入

1. **打开NetBeans IDE**
2. **File** → **Open Project**
3. **选择项目目录**: `J:\ClaudeCodeDev\MCScanX_JavaVersion`
4. **确认项目类型**: NetBeans会自动识别为Java项目
5. **点击Open Project**

### 方法2: 作为Maven项目导入

1. **打开NetBeans IDE**
2. **File** → **Open Project**
3. **选择项目目录**: `J:\ClaudeCodeDev\MCScanX_JavaVersion`
4. **NetBeans会同时识别pom.xml**，选择Maven导入
5. **点击Open Project**

### 方法3: 从Git导入（推荐）

1. **Team** → **Git** → **Clone**
2. **输入仓库URL**或**选择本地目录**
3. **选择目标文件夹**
4. **完成克隆和导入**

## 项目配置验证

导入后请验证以下配置：

### ✅ Java版本配置
- **项目属性** → **Sources** → **Source/Binary Format**: Java 11
- **项目属性** → **Libraries** → **Java Platform**: JDK 11

### ✅ 源文件夹配置
- **Source Packages**: `src/main/java`
- **Test Packages**: `src/test/java`

### ✅ 编译配置
- **编译器参数**: `-Xlint:unchecked`
- **编码**: UTF-8
- **主类**: `org.mcscanx.MCScanX`

## 构建和运行

### Ant构建（NetBeans默认）
```bash
# 清理项目
ant clean

# 编译项目
ant compile

# 运行测试
ant test

# 创建JAR
ant jar

# 完整构建
ant all
```

### Maven构建（推荐）
```bash
# 清理项目
mvn clean

# 编译项目
mvn compile

# 运行测试
mvn test

# 打包JAR
mvn package

# 安装到本地仓库
mvn install
```

### NetBeans内置运行

1. **右键项目** → **Properties**
2. **Run** → **Main Class**: `org.mcscanx.MCScanX`
3. **Run** → **Arguments**: `program/MCScanX-master/data/at`
4. **F6键运行**或**右键** → **Run**

## 开发环境配置

### 代码格式化
1. **Tools** → **Options** → **Editor** → **Formatting**
2. **Language**: Java
3. **设置缩进**: 4空格
4. **行宽**: 120字符

### 自动导入优化
1. **Tools** → **Options** → **Editor** → **Hints**
2. **启用**: "Organize Imports"
3. **设置**: 自动移除未使用的导入

### JavaDoc配置
1. **项目属性** → **Documentation**
2. **JavaDoc生成**: 启用
3. **输出目录**: `dist/javadoc`

## 调试配置

### 主程序调试
1. **Debug** → **Debug Project** (Ctrl+F5)
2. **设置断点**: 在代码行号左侧点击
3. **观察变量**: Debug窗口查看变量值

### 单元测试调试
1. **右键测试类** → **Debug Test File**
2. **查看测试结果**: Test Results窗口
3. **覆盖率报告**: Code Coverage窗口

## 插件推荐

### 必装插件
1. **Maven** - Maven项目支持
2. **Git** - 版本控制集成
3. **JUnit** - 单元测试支持

### 推荐插件
1. **CheckStyle** - 代码风格检查
2. **FindBugs** - 静态代码分析
3. **PMD** - 代码质量检查

## 常见问题解决

### 问题1: 项目不识别为Java项目
**解决方案**: 
- 确保`nbproject/project.xml`存在
- 检查Java源文件夹配置

### 问题2: 编译错误
**解决方案**:
- 验证JDK版本 (需要JDK 11+)
- 检查类路径配置
- 重新构建项目

### 问题3: 测试无法运行
**解决方案**:
- 确保JUnit库已添加
- 检查测试源文件夹配置
- 验证测试类命名规范(*Test.java)

### 问题4: Maven依赖下载失败
**解决方案**:
- 检查网络连接
- 配置Maven镜像源
- 清理本地Maven仓库: `mvn dependency:purge-local-repository`

## 项目特性

### ✅ IDE兼容性
- NetBeans IDE (推荐)
- IntelliJ IDEA
- Eclipse
- VS Code

### ✅ 构建系统
- Ant (NetBeans默认)
- Maven (推荐)
- Gradle (兼容)

### ✅ Java版本
- **最低要求**: JDK 11
- **推荐版本**: JDK 11 或 JDK 17 LTS
- **测试版本**: OpenJDK 11, Oracle JDK 11

## 下一步操作

1. **导入项目到NetBeans**
2. **验证编译无错误**
3. **运行单元测试**
4. **执行集成测试**
5. **查看API文档**
6. **开始开发或集成**