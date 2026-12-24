# 顧客・契約 REST API

## 本地 API URL

启动服务后，可在浏览器中直接打开下表的三个 GET 链接。示例使用初始客户 `C001` 和合同 `K001`。写入操作使用测试客户 `C002`，请先创建该客户，最后再删除。

| 接口 | 方法 | 本地 URL | 成功响应 |
|---|---|---|---|
| 查询客户列表 | GET | <http://localhost:8080/api/customers> | 200，客户数组 |
| 查询客户详情 | GET | <http://localhost:8080/api/customers/C001> | 200，客户信息 |
| 查询合同详情 | GET | <http://localhost:8080/api/contracts/K001> | 200，合同信息 |
| 检查客户是否存在 | HEAD | `http://localhost:8080/api/customers/C001` | 200，无响应体 |
| 查询支持的请求方法 | OPTIONS | `http://localhost:8080/api/customers/C001` | 200，查看 `Allow` 响应头 |
| 创建客户 | POST | `http://localhost:8080/api/customers` | 201，客户信息及 `Location` 响应头 |
| 全量更新客户 | PUT | `http://localhost:8080/api/customers/C002` | 200，更新后的客户信息 |
| 部分更新客户 | PATCH | `http://localhost:8080/api/customers/C002` | 200，更新后的客户信息 |
| 修改客户地址 | POST | `http://localhost:8080/api/customers/C002/address` | 200，更新后的客户信息 |
| 删除客户 | DELETE | `http://localhost:8080/api/customers/C002` | 204，无响应体 |

### 请求体示例

在 Postman 中选择表中的方法和 URL。对 POST、PUT 和 PATCH 请求，选择 **Body → raw → JSON**，并设置 `Content-Type: application/json`。

| 操作 | JSON 请求体 |
|---|---|
| 创建客户 | `{"customerId":"C002","name":"李明","address":"东京都新宿区"}` |
| 全量更新客户 | `{"name":"李明","address":"大阪市北区"}` |
| 部分更新客户 | `{"name":"李华"}` |
| 修改客户地址 | `{"address":"大阪市北区梅田1-1"}` |

客户编号只允许英文字母、数字、下划线和连字符。PUT 必须同时提供姓名和地址。PATCH 至少要提供一个非空字段，省略或设为 `null` 的字段保留原值。地址最多 200 个字符。

- **400** 表示请求参数校验失败。
- **404** 表示指定的客户或合同不存在。
- **409** 表示创建时客户编号重复，或删除时客户仍有关联的合同。请勿在创建失败后继续修改或删除已有客户。

## 生成部署用 JAR

在本机 PowerShell 中运行以下命令，使用项目自带的 JDK 和 Maven 执行测试并打包。

```powershell
Set-Location D:\project\java_rest_api
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\mvn-local.ps1 -B -ntp package
```

其他环境已安装 JDK 17 或更高版本和 Maven 3.9 时，可在项目根目录运行 `mvn clean package`。

构建成功后，部署时选择 **`target/customer-api-1.0.0.jar`**。`.jar.original` 是重新打包前的备份。不要上传 `.local` 目录。请在部署环境中设置 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME` 和 `SPRING_DATASOURCE_PASSWORD`，指向部署主机可访问的 PostgreSQL 数据库。

在本机项目根目录运行生成的 JAR 时，请先确认 8080 端口空闲。

```powershell
java -jar .\target\customer-api-1.0.0.jar
```

## VS Code 启动

在“运行和调试”中选择 `Spring Boot (PostgreSQL)`，按 F5。请先确认端口 8080 空闲。

从项目根目录启动时，Spring Boot 自动读取 `.local/spring.datasource.password`。文件仅包含 customer_api 的明文密码（UTF-8，无引号、无换行）。该目录已加入 Git 和 Docker 忽略规则，请勿分享或打包。也可以使用环境变量 `SPRING_DATASOURCE_PASSWORD` 覆盖本地密码。

## PostgreSQL

默认连接 `jdbc:postgresql://localhost:5432/customer_api`，用户名为 `customer_api`。如已建好数据库和用户，可跳过创建步骤。首次配置时，在本机 PowerShell 中进入 psql，按提示输入管理员密码。

```powershell
& 'D:\tools\PostgreSQL\19\bin\psql.exe' -h localhost -U postgres -d postgres
```

在 psql 中逐行执行，使用 `\password` 设置应用专用密码。

```sql
CREATE ROLE customer_api LOGIN;
\password customer_api
CREATE DATABASE customer_api OWNER customer_api ENCODING 'UTF8' TEMPLATE template0;
\q
```

在项目目录下运行以下命令。使用其他专用数据库时，可设置环境变量 `SPRING_DATASOURCE_URL` 和 `SPRING_DATASOURCE_USERNAME`。

```powershell
if (!(Test-Path .local/spring.datasource.password)) {
    $env:SPRING_DATASOURCE_PASSWORD = (Get-Credential -UserName customer_api -Message 'PostgreSQL').GetNetworkCredential().Password
}
$env:JAVA_HOME = "$PWD\.tools\jdk21.0.13_1"
.\.tools\apache-maven-3.9.9\bin\mvn.cmd "-Dmaven.repo.local=$PWD/.tools/repository" spring-boot:run
```

应用启动时运行 schema.sql 和 data.sql，自动建表并补充缺少的示例记录。请使用专用演示库。测试使用独立临时 PostgreSQL 实例。

在其他环境中安装 JDK 17 或更高版本和 Maven 3.9 后，可用 `mvn test` 和 `mvn spring-boot:run`。

## 调用示例

启动后打开另一个 PowerShell 窗口，依次运行以下命令。

```powershell
$api = 'http://localhost:8080/api'

# 顧客情報照会
Invoke-RestMethod "$api/customers/C001"

# 住所変更
$json = @{ address = '大阪市北区梅田1-1' } | ConvertTo-Json
Invoke-RestMethod "$api/customers/C001/address" -Method Post -ContentType 'application/json; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($json))

# 再次查询，确认新地址
Invoke-RestMethod "$api/customers/C001"

# 契約内容照会
Invoke-RestMethod "$api/contracts/K001"
```

成功返回 HTTP 200 和 JSON。地址必填，不能全为空白，最多 200 个字符。无效请求返回 400，找不到客户或合同返回 404。

示例合同 K001 属于客户 C001。地址保存在 PostgreSQL 中，应用重启时保留已修改的地址。示例未配置身份认证，仅供本地演示。

