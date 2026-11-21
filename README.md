# 学生公寓寝室分配管理系统

> 一套可直接运行的前后端分离项目：**Vue 3 + Vite + Element Plus + ECharts** 前端，
> **Spring Boot 3 + MyBatis-Plus + JWT** 后端，**MySQL 8.0** 数据库（含 **8 个触发器**）。
> 覆盖公寓楼 / 寝室 / 学生 / 分配记录 / 用户 / 操作日志管理，以及自动分配、调宿、退宿与可视化看板。

---

## 1. 功能概览

| 功能 | 管理员 / 公寓管理人员（ADMIN） | 负责教师（TEACHER） |
| --- | :---: | :---: |
| 登录（JWT）、查看个人信息 | ✅ | ✅ |
| 统计看板（公寓数 / 寝室数 / 床位 / 入住率 / 男女分布） | ✅ | ✅ |
| 学生查询（分页、条件筛选） | ✅ | ✅ 仅本人负责班级 |
| 学生新增 / 编辑 / 删除 | ✅ | ❌ |
| 公寓楼增删改查 | ✅ | 仅查看 |
| 寝室增删改查 | ✅ | 仅查看 |
| 手工分配 / 自动分配 / 调宿 / 退宿 | ✅ | ✅ 仅本人负责班级 |
| 分配记录查询 | ✅ | ✅ |
| 操作日志查询 | ✅ | ❌ |

界面：登录页、统计看板、学生管理、公寓楼管理、寝室管理、寝室分配（手工 / 自动 / 调宿 / 退宿 + 记录查询）、操作日志，共 7 个页面。

---

## 2. 技术栈

**前端**
- Vue 3.5（Composition API + `<script setup>`）
- Vite 5
- Element Plus 2.8（含图标）
- Vue Router 4（路由守卫）
- Pinia 2（用户状态）
- Axios（统一请求/响应拦截）
- ECharts 5（入住率柱状图、性别分布饼图）

**后端**
- Spring Boot 3.5
- MyBatis-Plus 3.5.18（分页插件 + 自定义 XML 联表查询）
- MySQL 8.0（utf8mb4）
- JWT（jjwt 0.12.6）+ 自定义拦截器鉴权
- Lombok
- Jakarta Validation（参数校验）
- 统一返回 `Result<T>`（code / message / data）+ 全局异常处理

**数据库**
- MySQL 8.0，`utf8mb4`，InnoDB，外键 + 唯一约束 + 索引 + CHECK 约束 + **8 个触发器**

---

## 3. 目录结构

```text
D:\学生宿舍管理系统
├── README.md                        # 本文件（总说明）
├── .gitignore
├── 启动后端.cmd                     # 一键启动后端（可选）
├── 启动前端.cmd                     # 一键启动前端（可选）
├── docs
│   ├── 数据库设计.md                # 表结构、E-R、触发器详解、维护 SQL
│   ├── 接口文档.md                  # REST API 清单与请求/响应示例
│   └── 验证记录.md                  # 本机实测记录（构建 / 触发器 / 接口 / 权限）
├── sql
│   ├── 01_schema.sql                # 建库、建表、外键、索引、CHECK 约束
│   ├── 02_triggers.sql              # 8 个触发器（DELIMITER + SIGNAL 45000）
│   ├── 03_data.sql                  # 测试数据（3 公寓 / 11 寝室 / 14 学生 / 3 用户）
│   └── 04_trigger_test.sql          # 触发器测试用例（11 组场景 + 一致性自检）
├── backend
│   ├── pom.xml
│   └── src/main
│       ├── java/com/example/dorm
│       │   ├── DormApplication.java
│       │   ├── common          # Result / PageResult / BizException / GlobalExceptionHandler / SqlErrorUtil
│       │   ├── config          # MybatisPlusConfig / WebMvcConfig(跨域+拦截器) / PasswordConfig / JacksonConfig
│       │   ├── security        # JwtUtil / AuthInterceptor / LoginUser / UserContext / RequireRole
│       │   ├── entity          # Student / Apartment / Room / AllocationRecord / SysUser / OperationLog / RoomFeeLog
│       │   ├── mapper          # 8 个 Mapper（含 DashboardMapper 聚合查询）
│       │   ├── dto             # 请求对象（含 PageQuery 基类）
│       │   ├── vo              # 返回对象（StudentVO / RoomVO / AllocationVO / 看板 VO ...）
│       │   ├── service         # Auth / Student / Apartment / Room / Allocation / Dashboard / OperationLog
│       │   └── controller      # 7 个 REST Controller
│       └── resources
│           ├── application.yml
│           └── mapper          # StudentMapper.xml / RoomMapper.xml / ApartmentMapper.xml
│                               # AllocationRecordMapper.xml / DashboardMapper.xml
└── frontend
    ├── package.json
    ├── vite.config.js           # /api 代理到 http://localhost:8080
    ├── index.html
    └── src
        ├── main.js
        ├── App.vue
        ├── api               # request.js + auth/student/apartment/room/allocation/dashboard/log
        ├── router/index.js   # 路由 + 登录/角色守卫
        ├── stores/user.js    # Pinia 用户状态
        ├── layout/index.vue  # 侧边菜单 + 顶部导航（用户/角色/退出）
        ├── styles/index.css
        └── views             # Login / Dashboard / Students / Apartments / Rooms / Allocations / Logs
```

---

## 4. 环境要求

| 组件 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | **17 或 21（推荐）** | 项目 `maven.compiler.release=17`，Spring Boot 3.5 官方支持 17–25 |
| Maven | 3.6.3+ | 或直接用 IntelliJ IDEA 内置的 Maven |
| Node.js | 18+（推荐 20/22） | 前端构建 |
| MySQL | **8.0.16+** | 低于 8.0.16 时 CHECK 约束不生效（触发器仍然生效） |
| 工具 | Navicat / IDEA 2026 / VS Code | 均可 |

> 本机实测：JDK 26 + Maven 3.10 + Node 24 + MySQL 8.0 服务，`mvn compile` 与 `npm run build` 均通过。
> 若你只有 JDK 26，后端同样可以编译运行（pom 已用 `release 17` 编译，Lombok 1.18.48 支持新 JDK）。

---

## 5. 快速开始

### 5.1 初始化数据库（三选一）

**方式 A：Navicat**
1. 连接本机 MySQL（默认 `localhost:3306`）。
2. 依次执行（右键数据库 → 「运行 SQL 文件」）：
   - `sql/01_schema.sql`
   - `sql/02_triggers.sql`
   - `sql/03_data.sql`
3. 执行完成后刷新，应看到数据库 `dorm_db` 与 7 张表、8 个触发器。

**方式 B：命令行（mysql client）**
```bash
cd /d D:\学生宿舍管理系统\sql
mysql -u root -p < 01_schema.sql
mysql -u root -p < 02_triggers.sql
mysql -u root -p < 03_data.sql
```

**方式 C：IDEA 数据库控制台** —— 打开 `.sql` 文件，选择 `dorm_db` 数据源后逐段执行。

> ⚠️ 触发器必须用支持 `DELIMITER` 的客户端执行（Navicat、MySQL Workbench、mysql CLI 均支持）。
> 一次性执行整个 `02_triggers.sql` 即可，无需手工拆分。

**验证触发器是否生效：**
```sql
SHOW TRIGGERS FROM dorm_db;
-- 期望 8 行：trg_student_before_insert / trg_student_before_update / trg_student_after_insert
--           trg_student_after_update / trg_student_after_delete / trg_allocation_before_insert
--           trg_room_before_update / trg_room_after_update_fee

-- 自检：occupied_count 与实际入住人数必须完全一致（应返回 0 行）
SELECT r.id, r.capacity, r.occupied_count,
       (SELECT COUNT(*) FROM student s WHERE s.room_id = r.id AND s.status='已入住') AS real_count
FROM room r
WHERE r.occupied_count <> (SELECT COUNT(*) FROM student s WHERE s.room_id = r.id AND s.status='已入住');
```

### 5.2 配置数据库连接（不要改 application.yml）

仓库里的 `application.yml` **不含任何真实密码**，密码放在本地私有文件里：

```bash
cd backend/src/main/resources
copy application-local.yml.example application-local.yml    # Windows
# cp application-local.yml.example application-local.yml    # macOS / Linux
```

然后编辑 `application-local.yml`，只改 password：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/dorm_db?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
    username: root
    password: 你的密码      # ← 填你自己的 MySQL 密码
```

`application-local.yml` 已被 `.gitignore` 忽略，**不会被提交、不会泄露**。

也可以不改文件，直接用环境变量覆盖（优先级最高）：

| 环境变量 | 作用 | 默认值 |
| --- | --- | --- |
| `DB_HOST` | MySQL 地址 | `localhost` |
| `DB_PORT` | 端口 | `3306` |
| `DB_NAME` | 数据库名 | `dorm_db` |
| `DB_USERNAME` | 账号 | `root` |
| `DB_PASSWORD` | 密码 | `123456` |
| `APP_JWT_SECRET` | JWT 密钥 | 仓库内的演示值 |
| `SPRING_PROFILES_ACTIVE` | 关闭本地配置 | `local` |

```bash
# 例：用环境变量启动，不改任何文件
set DB_PASSWORD=你的密码 && mvn spring-boot:run
```

### 5.3 启动后端（8080）

**方式 A：IDEA**
1. `File → Open` 选择 `D:\学生宿舍管理系统\backend`（识别为 Maven 项目）。
2. 等待依赖下载完毕，运行 `DormApplication`。
3. 控制台出现 `Tomcat started on port 8080` 即成功。

**方式 B：命令行**
```bash
cd /d D:\学生宿舍管理系统\backend
mvn spring-boot:run
# 或先打包再运行
mvn clean package -DskipTests
java -jar target/dorm-backend.jar
```

### 5.4 启动前端（5173）

```bash
cd /d D:\学生宿舍管理系统\frontend
npm install        # 本机已执行过，node_modules 已就绪，可跳过
npm run dev
```
浏览器自动打开 <http://localhost:5173>（`vite.config.js` 已把 `/api` 代理到 8080，无需处理跨域）。

生产构建：
```bash
npm run build      # 产物在 frontend/dist
npm run preview
```

### 5.5 默认账号

| 账号 | 密码 | 角色 | 说明 |
| --- | --- | --- | --- |
| `admin` | `admin123` | ADMIN | 系统管理员，全部权限 |
| `dorm` | `dorm123` | ADMIN | 公寓管理人员，全部权限 |
| `teacher` | `teacher123` | TEACHER | 负责教师，负责 `计科2301,计科2302,软工2301,软工2302` |

> 密码在数据库中存储为 BCrypt 摘要（`$2b$10$...`），后端用 `BCryptPasswordEncoder` 校验。
> 新增用户可执行：
> ```sql
> -- 明文 dorm123 对应的 BCrypt 摘要见 03_data.sql
> INSERT INTO sys_user(username,password_hash,real_name,role,status)
> VALUES('teacher2','$2b$10$Yc9Qh9gxFjGdiFqveWC2Y.j9Ym9/ey10sKKJ3MtrZ659DQKHZkVH6','王老师','TEACHER',1);
> ```

---

## 6. 数据库设计

### 6.1 表清单

| 表 | 说明 | 关键约束 |
| --- | --- | --- |
| `apartment` | 公寓楼房 | `apartment_no` 唯一；`gender_type` 男/女/混合 |
| `room` | 寝室 | `(apartment_id, room_no)` 唯一；`occupied_count <= capacity`（CHECK + 触发器）；`apartment_id` 外键 |
| `student` | 学生 | `student_no` 唯一；`apartment_id`/`room_id` 外键（RESTRICT）；允许未分配时为空 |
| `allocation_record` | 分配记录 | `student_id` 外键（CASCADE）；`status` 只能 ACTIVE/ENDED；同一学生只能 1 条 ACTIVE（触发器） |
| `sys_user` | 系统用户 | `username` 唯一；`role` ADMIN/TEACHER；`manage_classes` 教师负责班级 |
| `operation_log` | 操作日志 | `user_id` 外键（SET NULL） |
| `room_fee_log` | 住宿费用变更日志 | 由触发器自动写入 |

**E-R 关系**

```text
apartment 1 ──── n room
apartment 1 ──── n student（学生当前所在公寓）
room      1 ──── n student（学生当前所在寝室，可为空）
student   1 ──── n allocation_record（分配/调宿/退宿历史）
sys_user  1 ──── n operation_log
room      1 ──── n room_fee_log
```

### 6.2 触发器清单（`sql/02_triggers.sql`）

| # | 触发器 | 时机 | 作用 | 典型中文错误提示 |
| --- | --- | --- | --- | --- |
| 1 | `trg_student_before_insert` | student BEFORE INSERT | 寝室存在性、公寓一致性、公寓/寝室状态、容量、性别、床位号与床位占用校验；未分配时清空床位 | 入住失败：寝室床位已满，没有可用空床 / 学生性别与该公寓的性别类型不匹配 |
| 2 | `trg_student_before_update` | student BEFORE UPDATE | 同 1；额外排除自身床位冲突；`status='退宿'` 时强制清空寝室信息 | 调整失败：该床位已被其他学生占用 |
| 3 | `trg_student_after_insert` | student AFTER INSERT | `room.occupied_count + 1` | — |
| 4 | `trg_student_after_update` | student AFTER UPDATE | 换寝：旧寝室 -1（不小于 0）、新寝室 +1 | — |
| 5 | `trg_student_after_delete` | student AFTER DELETE | 释放床位：`occupied_count - 1`，`GREATEST(...,0)` 防负数 | — |
| 6 | `trg_allocation_before_insert` | allocation_record BEFORE INSERT | 同一学生只能有 1 条 `ACTIVE`；ACTIVE 记录对应的寝室必须还有空床 | 分配失败：该学生已存在有效分配记录，请先办理退宿或调宿 |
| 7 | `trg_room_before_update` | room BEFORE UPDATE | 修改 `capacity` 时不得小于 `occupied_count`，`occupied_count` 不得大于 `capacity`，不得为负 | 保存失败：可住人数不能小于当前已住人数，请先调整学生寝室 |
| 8 | `trg_room_after_update_fee` | room AFTER UPDATE | `fee` 变化时自动写 `room_fee_log` | — |

**触发器之间不会递归**：
`student` 的触发器只写 `room`；`room` 的触发器只写 `room_fee_log`；没有任何触发器回头写 `student`，
因此不存在环状触发链。

### 6.3 `occupied_count` 的维护链路

```text
① 分配（手工/自动/调宿）
   INSERT allocation_record (ACTIVE)  →  触发器 6 校验重复分配 / 容量
   UPDATE student SET room_id=新寝室  →  触发器 2 校验性别/容量/床位
                                      →  触发器 4 旧寝室 -1、新寝室 +1
② 退宿
   INSERT allocation_record (CHECKOUT, ENDED)
   UPDATE allocation_record SET status='ENDED' WHERE student_id=? AND status='ACTIVE'
   UPDATE student SET status='退宿'      →  触发器 2 清空 room_id
                                      →  触发器 4 旧寝室 -1
③ 删除学生
   DELETE FROM student                →  触发器 5 释放床位
④ 删除寝室 / 学生
   后端先校验是否还有入住学生，避免外键 RESTRICT 报错
```

---

## 7. 接口清单

> 统一响应：`{ "code": 200, "message": "操作成功", "data": ... }`
> HTTP 状态码恒为 200，业务状态看 `code`（200 成功 / 400 业务或参数错误 / 401 未登录 / 403 无权限 / 500 服务器异常）。
> 除 `POST /api/auth/login` 外，所有接口都需要请求头 `Authorization: Bearer <token>`。

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 认证 | POST | `/api/auth/login` | 登录，返回 token + 用户信息 |
| 认证 | GET | `/api/auth/me` | 当前登录用户 |
| 学生 | GET | `/api/students` | 分页查询（studentNo/name/major/className/apartmentId/roomId/status/keyword） |
| 学生 | GET | `/api/students/{id}` | 详情 |
| 学生 | POST | `/api/students` | 新增（ADMIN）；传 `roomId` 可同时入住 |
| 学生 | PUT | `/api/students/{id}` | 修改基本信息（ADMIN） |
| 学生 | DELETE | `/api/students/{id}` | 删除（ADMIN，触发器释放床位） |
| 公寓 | GET | `/api/apartments` | 分页查询（含床位数统计） |
| 公寓 | GET | `/api/apartments/options` | 下拉数据 |
| 公寓 | GET/POST/PUT/DELETE | `/api/apartments/{id}` | 详情 / 新增 / 修改 / 删除（写操作 ADMIN） |
| 寝室 | GET | `/api/rooms` | 分页查询（apartmentId/floorNo/status/hasFreeBed/roomNo） |
| 寝室 | GET | `/api/rooms/available` | 可用寝室（含 `freeBeds` 空床号，可按 gender 过滤） |
| 寝室 | GET/POST/PUT/DELETE | `/api/rooms/{id}` | 详情 / 新增 / 修改 / 删除（写操作 ADMIN） |
| 分配 | POST | `/api/allocations/manual` | 手工分配 `{studentId, roomId, bedNo, remark}` |
| 分配 | POST | `/api/allocations/auto` | 自动分配 `{studentIds?/gender/major/className, apartmentId, strategy}` |
| 分配 | POST | `/api/allocations/adjust` | 调宿 `{studentId, roomId, bedNo, remark}` |
| 分配 | POST | `/api/allocations/checkout` | 退宿 `{studentId, remark}` |
| 分配 | GET | `/api/allocations` | 分配记录分页（allocationType/status/keyword/日期） |
| 分配 | GET | `/api/allocations/student/{studentId}` | 某学生的分配历史 |
| 看板 | GET | `/api/dashboard/summary` | 公寓数/寝室数/总床位/已住/空床/入住率 |
| 看板 | GET | `/api/dashboard/occupancy-by-apartment` | 各公寓入住率（柱状图） |
| 看板 | GET | `/api/dashboard/gender-distribution` | 男女入住分布（饼图） |
| 看板 | GET | `/api/dashboard/ethnicity-distribution` | 民族分布（附加） |
| 日志 | GET | `/api/logs` | 操作日志分页（ADMIN） |

详细请求/响应示例见 [`docs/接口文档.md`](docs/接口文档.md)。

---

## 8. 自动分配算法

`AllocationService#autoAllocate` 的规则（按优先级）：

1. **性别与公寓类型匹配**：`apartment.gender_type` 必须等于学生性别或为「混合」，且公寓状态为「正常」、寝室状态为「可用」。
2. **排除已入住**：`student.room_id` 不为空的学生直接返回失败原因「已入住寝室，无需重复分配」；已存在 ACTIVE 分配记录的学生走触发器拦截。
3. **同专业 / 同班级优先**：对候选寝室里已入住的学生逐条比对，同班级 +35、同专业 +40、同民族 +20。
4. **同民族优先**：同民族再加分；若最终该寝室没有同民族同学，仍允许入住，但分配记录备注自动追加「跨民族混住」（同理还有「跨专业混住」「跨班级混住」）。
5. **减少碎片床位**：已住人数越多加分越高（`occupied * 2`），优先把「快满」的寝室填满，而不是每间都留 1 个空床。
6. **独性别公寓小幅加分（+20）**：同等条件下优先把学生放进对应性别的宿舍楼，混合公寓作为补充（男生楼 / 女生楼住满或匹配度更低时才用混合楼）。
7. **低楼层、低费用优先**：`- 楼层 * 3`、`- 费用 * 0.01`。
8. **床位选择**：取该寝室 1…capacity 中最小的空闲床位号（依据 `student.bed_no` 判断占用）。
9. **每人独立事务**：每个学生用一个 `REQUIRES_NEW` 事务提交，某个学生被触发器拒绝不会影响其他学生。
10. **失败原因逐条返回**：`无匹配空床` / `性别不匹配：没有与该学生性别匹配的可用公寓` / `容量不足：符合性别条件的寝室均已住满` / `无权分配该学生` / 触发器返回的具体中文原因。

> 同一维度（班级 / 专业 / 民族）只取一次全额加分，额外同寝同学按 15% 叠加，
> 避免「室友人数多」压过「同专业优先」的核心规则。

**策略参数**（`strategy`）：

| 值 | 说明 | 权重特点（班级 / 专业 / 民族 / 楼层 / 独性别） |
| --- | --- | --- |
| `BALANCE`（默认） | 综合最优 | 35 / 40 / 20 / 3 / 20 |
| `CLASS_FIRST` | 同班同学优先 | 80 / 30 / 10 / 1 / 10 |
| `FLOOR_FIRST` | 低楼层优先 | 15 / 20 / 5 / 15 / 15 |

**示例**（`03_data.sql` 的 4 名待分配学生）：

| 学生 | 性别 | 专业/班级 | 民族 | 预期结果 |
| --- | --- | --- | --- | --- |
| 刘洋 2023006 | 男 | 计算机科学与技术 / 计科2302 | 汉族 | 优先进入 A1-101（已有 3 名计科同学），备注「跨班级混住」 |
| 黄鹏 2023008 | 男 | 土木工程 / 土木2302 | 壮族 | 优先进入 A3-101（有同专业杨帆，混合公寓） |
| 郑爽 2023104 | 女 | 英语 / 英语2302 | 汉族 | 优先进入 A2-102（同专业吴静） |
| 冯雪 2023105 | 女 | 汉语言文学 / 汉文2301 | 回族 | 女生楼剩余空床，备注「跨专业混住；跨民族混住」 |

---

## 9. 触发器测试用例（预期结果）

完整可执行脚本见 [`sql/04_trigger_test.sql`](sql/04_trigger_test.sql)。典型场景：

| # | 场景 | 操作 | 预期结果 |
| --- | --- | --- | --- |
| 1 | 容量不足 | 把学生分配到已满的 A1-101（4/4） | `1644 (45000) 调整失败：目标寝室床位已满，没有可用空床`（INSERT 路径为「入住失败：寝室床位已满…」） |
| 2 | 性别不匹配 | 女生分配到男生楼 A1-202 | `1644 (45000) 调整失败：学生性别与该公寓的性别类型不匹配` |
| 3 | 混合公寓允许 | 女生分配到 A3-102（混合） | 成功，`occupied_count 0 → 1` |
| 4 | 床位重复 | 王磊改到李强占用的 2 号床 | `调整失败：该床位已被其他学生占用` |
| 5 | 重复有效分配 | 给已有 ACTIVE 记录的学生再插一条 ACTIVE | `分配失败：该学生已存在有效分配记录，请先办理退宿或调宿` |
| 6 | 分配记录容量校验 | 给已满寝室写 ACTIVE 分配记录 | `分配失败：寝室容量不足，已无空余床位` |
| 7 | 删除释放床位 | `DELETE FROM student WHERE id=5` | A1-102 `occupied_count 2 → 1` |
| 8 | 换寝计数 | 张伟从 A1-101 换到 A1-201 | A1-101 `3 → 2`，A1-201 `0 → 1` |
| 9 | 退宿释放床位 | `UPDATE student SET status='退宿'` | 学生 `room_id/apartment_id/bed_no` 变 NULL，`occupied_count -1` |
| 10 | 容量修改校验 | A1-101 已住 3 人，把 capacity 改为 2 | `保存失败：可住人数不能小于当前已住人数，请先调整学生寝室` |
| 11 | 费用变更日志 | `UPDATE room SET fee=1500` | `room_fee_log` 新增 old=1300 → new=1500 |
| 12 | 公寓/寝室状态 | 入住维修中的 A1-301 / 停用公寓 | `调整失败：该寝室当前不可用（维修或停用）` / `该公寓楼已停用` |

> 上述文案为本机实测返回（见 [`docs/验证记录.md`](docs/验证记录.md)）。

**接口层验证（Postman / 浏览器）**

```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{ "username": "admin", "password": "admin123" }
```

```http
POST http://localhost:8080/api/allocations/manual
Authorization: Bearer <token>
Content-Type: application/json

{ "studentId": 8, "roomId": 1, "bedNo": 1, "remark": "测试床位冲突" }
```

预期响应（HTTP 200，业务码 400）：

```json
{ "code": 400, "message": "分配失败：该床位已被其他学生占用，请选择其他床位", "data": null }
```

> 服务层会先做一次友好校验（床位是否被占、性别是否匹配、是否已入住），
> 因此常见错误在进入触发器之前就返回了更具体的提示；
> 把 `bedNo` 留空且寝室已满时返回「分配失败：该寝室已无可用床位」。
> 数据库触发器是**最终兜底**：并发分配、直接写库或绕过服务层时，会返回
> 「入住失败：寝室床位已满，没有可用空床」这类 `SIGNAL SQLSTATE '45000'` 的中文错误，
> 后端 `SqlErrorUtil` 会把它原样透传给前端。

---

## 10. 验收自查清单

- [x] 前端 `npm run build` 通过，后端 `mvn package` 通过（本机构建验证）
- [x] 数据库脚本可重复执行（`01_schema.sql` 先删表再建表，不影响其他库）
- [x] 8 个触发器真实存在于 `dorm_db`，并使用 `SIGNAL SQLSTATE '45000'` 抛中文错误
- [x] 容量不足 / 性别不匹配 / 重复分配 → 前端弹出中文提示
- [x] 新增入住 `+1`、换寝旧 `-1` 新 `+1`、删除或退宿 `-1`（且不会小于 0）
- [x] 自动分配考虑性别、专业、班级、民族、容量、楼层、费用与碎片床位
- [x] 表格分页、条件查询、增删改、弹窗表单、删除确认、消息提示齐全
- [x] 顶部导航显示当前用户、角色标签、退出登录
- [x] 教师看不到「公寓楼管理 / 操作日志」菜单，也无法调用写接口（403）
- [x] 教师只能查询与操作自己负责班级的学生（`manage_classes`）

---

## 11. 常见问题

**Q1：执行 `02_triggers.sql` 报 `DELIMITER` 语法错误？**
说明客户端不支持 `DELIMITER`（例如某些在线 SQL 编辑器）。请换 Navicat / Workbench / mysql CLI 执行。

**Q2：触发器创建了但没生效？**
检查 `SHOW TRIGGERS FROM dorm_db;`；另外确认后端连接的就是 `dorm_db` 库，且插入语句没有走 `TRUNCATE`/批量 `LOAD DATA`（这些会绕过部分触发器）。

**Q3：登录返回「账号或密码错误」？**
`03_data.sql` 未执行，或 `sys_user.status` 不为 1。可执行：
```sql
SELECT id, username, role, status, LEFT(password_hash,7) AS hash_prefix FROM sys_user;
-- 期望 hash_prefix = '$2b$10$'
```

**Q4：前端请求 404 / 跨域？**
确认后端 8080 已启动；前端开发服务器端口是 5173 且 `vite.config.js` 的 proxy 未被修改。

**Q5：修改可住人数提示「不能小于当前已住人数」？**
这是触发器 7 的正常保护。请先把入住学生调宿或退宿，再改 `capacity`。

**Q6：删除寝室/公寓失败？**
外键为 `RESTRICT`，且后端有前置校验：寝室有学生入住不能删；公寓下有寝室不能删。请按「学生退宿 → 删除寝室 → 删除公寓楼」的顺序操作。

**Q7：如何新增用户？**
目前未开放用户管理接口，直接写库即可（BCrypt 摘要可用在线工具或 `BCryptPasswordEncoder` 生成），
角色取值 `ADMIN` / `TEACHER`，教师可填 `manage_classes`（英文逗号分隔）。

---

## 12. 说明与扩展

- 项目为教学/课程设计级实现，已覆盖需求文档的全部验收项；生产使用前请补充：用户管理页面、操作日志 AOP 切面、Redis 缓存、HTTPS、密码策略、备份策略。
- `operation_log` 目前由 Service 显式记录，可平滑替换为 AOP 注解 + 切面。
- 自动分配算法以可读性优先，若数据量很大（>10 万床位），建议把候选寝室与占用关系改为批量 SQL 预聚合。
- 数据库连接池为 HikariCP（默认），事务隔离级别为 MySQL 默认的 REPEATABLE READ；
  `roomMapper.selectForUpdate` 会对目标寝室加行锁，避免并发分配造成超卖。

---

## 13. 在其他电脑上运行

### 13.1 方式 A：便携包（推荐，答辩/演示最省事）

已生成 **`D:\学生宿舍管理系统-便携版`** 与压缩包 **`D:\学生宿舍管理系统-便携版.zip`（约 28 MB）**：

```text
D:\学生宿舍管理系统-便携版
├── dorm-system.jar     # 后端 + 前端二合一（前端构建产物已打进 jar）
├── application.yml     # 唯一需要修改的文件（数据库密码）
├── 启动.cmd            # 双击启动，自动打开浏览器
├── 使用说明.txt
└── sql\                # 01 建表 / 02 触发器 / 03 数据 / 04 测试用例
```

目标电脑**只需要 JDK 17/21 + MySQL 8.0**，不需要 Node、不需要 Maven、不需要源码：

1. 装 JDK 17/21 与 MySQL 8.0（记下 root 密码）；
2. Navicat 里依次执行 `sql\01_schema.sql` → `02_triggers.sql` → `03_data.sql`；
3. 记事本打开 `application.yml`，把 `password: CHANGE_ME` 改成目标机 MySQL 密码；
4. 双击 `启动.cmd`，浏览器打开 **http://localhost:8080**，用 `admin/admin123` 登录。

UI 与 API 同源（都在 8080），所以不存在跨域，也不需要 Vite。

### 13.2 方式 B：迁移源码（需要在目标机继续开发）

拷贝整个 `D:\学生宿舍管理系统` 目录即可，但**建议排除 `frontend\node_modules` 与 `backend\target`**：

> `node_modules` 里的 esbuild 是按平台编译的二进制，跨机器拷贝可能直接报错，
> 到新机器执行一次 `npm install` 更稳；`target` 是构建产物，重新 `mvn package` 即可。

目标机需要：JDK 17/21、Maven、Node 18+、MySQL 8.0。之后：

```bash
# 1) 执行 sql\01 → 02 → 03
# 2) 改 backend/src/main/resources/application.yml 的数据库密码
cd backend  && mvn spring-boot:run           # 8080
cd frontend && npm install && npm run dev    # 5173
```

### 13.3 单文件模式是怎么做的（想重新打包时看这里）

1. 前端构建产物复制到后端静态目录：
   ```bash
   cd frontend && npm run build
   # 把 frontend/dist 下的内容复制到 backend/src/main/resources/static/
   ```
2. `SpaForwardController`（`@ConditionalOnResource("classpath:/static/index.html")`）把
   `/login` `/dashboard` `/students` `/rooms` `/allocations` `/logs` 等前端路由转发到 `index.html`，
   刷新页面不会 404；未复制 dist 时该控制器不生效，不影响前后端分离开发。
3. `cd backend && mvn package` → `target/dorm-backend.jar` 即包含 UI + API。
4. 在 jar 同级放一个 `application.yml` 即可覆盖打包内的配置（Spring Boot 默认读取 `file:./application.yml`），
   所以换电脑只需改密码，不必重新打包。

> 当前 `backend/src/main/resources/static/` 已包含构建产物，因此直接
> `java -jar target/dorm-backend.jar` 就能用 **http://localhost:8080** 访问完整系统；
> 开发调试仍可用 Vite 的 5173（`/api` 代理到 8080）。

---

## 14. 发布到 GitHub

仓库已在本地初始化 Git 并完成首次提交，**真实数据库密码已移出仓库**
（`application-local.yml` 被 `.gitignore` 忽略，`application.yml` 里只有默认值与环境变量占位符）。

推送到 GitHub 的完整步骤（改提交身份、建空仓库、Token 认证、常见报错）见
[`docs/GitHub发布指南.md`](docs/GitHub发布指南.md)。三条命令速览：

```bash
cd /d D:\学生宿舍管理系统
git branch -M main
git remote add origin https://github.com/你的用户名/仓库名.git
git push -u origin main
```

---

**许可**：仅用于学习与教学。数据、账号密码均为演示用途。
