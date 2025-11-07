# Byte Buddy Java Agent 示例：修改 final 类的 private 方法

## 场景
模拟一个第三方库（`third-party-lib`），其中有一个不可继承的 `final` 类 `FinalPriceCalculator`：

- 内部私有方法 `computeDiscount(double)` 实现错误：返回 50% 折扣，正确应为 10%。
- 公共方法 `calculateTotal(double)` 依赖该私有方法导致总价错误。
- 我们无法直接修改源码，也无法通过继承覆盖。

目标：在另一个工程 `app-instrument` 中使用 Byte Buddy + Java Agent 修复：

1. 策略 A（默认）：重写 private 方法返回值（Advice）。
2. 策略 B：拦截 public 方法 `calculateTotal`（MethodDelegation）。

## 模块结构
```
jvm-bytecode-it (parent)
 ├── third-party-lib      # 模拟第三方库，包含 Bug
 └── app-instrument       # 应用 + Java Agent + 演示 + 测试
```

## 构建
```bash
mvn clean package
```

构建后你将得到：
```
third-party-lib/target/third-party-lib-1.0.0-SNAPSHOT.jar
app-instrument/target/app-instrument-1.0.0-SNAPSHOT.jar   # 包含 Agent 清单
```

## 运行演示

### 方式一：不预附加，动态安装（默认 strategy=private）
```bash
java -cp third-party-lib/target/third-party-lib-1.0.0-SNAPSHOT.jar:app-instrument/target/app-instrument-1.0.0-SNAPSHOT.jar com.example.app.Main
```
输出示例：
```
[App] Original total (BUG): 50.0
[App] Agent not pre-attached. Installing dynamically...
[Agent] Installing. strategy=private
[Agent] Installed successfully.
[App] Total after fix: 90.0
[App] Formatted total: Total=90.00
```

### 方式二：预附加 Java Agent + 使用策略 B（拦截 public 方法）
（推荐使用打包后的 shaded jar，包含 Byte Buddy 依赖）
```bash
java -javaagent:app-instrument/target/app-instrument-1.0.0-SNAPSHOT-shaded.jar -Dstrategy=public -cp third-party-lib/target/third-party-lib-1.0.0-SNAPSHOT.jar:app-instrument/target/app-instrument-1.0.0-SNAPSHOT-shaded.jar com.example.app.Main
```
如果使用未包含依赖的原始 agent jar，需要把 Byte Buddy 相关依赖手动加入 `-cp`。
输出示例（同样修复结果）：
```
[Agent] Installing. strategy=public
[Agent] Installed successfully.
[App] Original total (BUG): 50.0
[App] Agent was pre-attached.
[App] Total after fix: 90.0
[App] Formatted total: Total=90.00

## 两种运行结果对比（无测试用例）
我们只关注应用在两种启动方式下的业务输出：

1. 普通启动（未附加 agent）：显示错误折扣结果。
2. 使用 `-javaagent` 启动：类在进入 `Main` 前已被修复，显示正确结果。

### 普通启动（无 agent）
```bash
java -cp third-party-lib/target/third-party-lib-1.0.0-SNAPSHOT.jar:app-instrument/target/app-instrument-1.0.0-SNAPSHOT.jar com.example.app.Main
```
示例输出：
```
[App] (Plain mode) total (BUG): 50.0
```

### 预附加 agent（修复）
```bash
java -javaagent:app-instrument/target/app-instrument-1.0.0-SNAPSHOT-shaded.jar -Dstrategy=public -cp third-party-lib/target/third-party-lib-1.0.0-SNAPSHOT.jar:app-instrument/target/app-instrument-1.0.0-SNAPSHOT-shaded.jar com.example.app.Main
```
示例输出：
```
[Agent] Installing. strategy=public
[Agent] Class redefined successfully: com.example.thirdparty.FinalPriceCalculator
[App] (Agent mode) total (fixed): 90.0
```

### 为什么预附加时看不到“原始 50.0”？
Agent 在 `premain` 阶段完成类重定义，`Main` 调用发生时逻辑已经被替换。若需要先看到 Bug 再修复，可实现“延迟触发”机制（未在此示例中展开）。


## 策略对比
| 策略 | 技术 | 优点 | 缺点 |
|------|------|------|------|
| private 方法修复 | Advice 改写返回值 | 贴近原始语义，保留内部调用关系 | 需访问/修改私有实现，可能受模块/安全限制 |
| public 方法拦截 | MethodDelegation | 不触及私有细节，简单直接 | 跳过内部逻辑，若内部有副作用则可能遗漏 |

## 关键点
- final 类无法继承：需要使用字节码操作（redefine/retransform）。
- private 方法不可直接外部调用：使用 Advice 在退出阶段修改返回值。
- 使用 `RedefinitionStrategy.RETRANSFORMATION` 允许在类已加载后修改。
- 若在 JDK 9+ 严格模块环境下，需要 `--add-opens` 打开包以允许修改（演示默认忽略）。
- 生产中需注意性能与安全：频繁重定义会造成开销。

## 后续计划
- 单元测试：验证未修复与修复后行为。
- 更多边界：负数价格、极大数值、浮点精度。
- 展示使用 Advice vs MethodDelegation 在栈追踪上的差异。

## 许可证
示例代码仅用于学习 Byte Buddy 与 Java Agent 技术。可自由复制修改。
