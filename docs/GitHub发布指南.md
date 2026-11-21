# 发布到 GitHub 指南

> 本仓库已经在本地初始化好 Git 并完成首次提交，**不需要从零开始**。
> 你只需要：改一下提交身份 → 在 GitHub 建个空仓库 → 关联并推送。

---

## 0. 发布前自检（已由脚本处理，可复核）

| 检查项 | 状态 |
| --- | --- |
| 真实数据库密码是否在提交内容里 | ✅ 不在（仓库里没有任何明文密码） |
| `application-local.yml`（含密码）是否被忽略 | ✅ 已加入 `.gitignore`，未跟踪 |
| `node_modules` / `target` / `dist` / 打包好的 `static` | ✅ 已忽略 |
| `.jar` / `.zip` 体积文件 | ✅ 已忽略（要用 Release 发） |
| 提交文件数 | 116 个，仓库 `.git` 约 0.2 MB |

复核命令：

```bash
cd /d D:\学生宿舍管理系统
git status                              # 应显示 working tree clean
git ls-files | findstr application       # 只应出现 application.yml 与 application-local.yml.example
git grep --cached -n "password"          # 只应看到默认值 123456 与 ${DB_PASSWORD:...} 占位符
```

---

## 1. 修改提交身份（重要，先做）

当前首次提交的作者是占位身份 `Student <student@example.com>`。推送前改成你自己：

```bash
cd /d D:\学生宿舍管理系统
git config user.name "你的名字"
git config user.email "你的GitHub邮箱"
git commit --amend --reset-author --no-edit
```

> 邮箱建议用 GitHub 的 `用户名@users.noreply.github.com`，
> 这样提交记录能关联到你的头像，又不会公开真实邮箱。

---

## 2. 在 GitHub 上新建空仓库

1. 打开 <https://github.com/new>
2. **Repository name**：`dorm-management-system`（或你喜欢的名字，例如 `student-dormitory-system`）
3. **Description**：`学生公寓寝室分配管理系统 · Vue3 + Spring Boot 3 + MySQL 8（含 8 个触发器）`
4. 可见性：**Public**（作品展示）或 **Private**（仅自己/老师可见）
5. ⚠️ **不要**勾选 `Add a README file`、`.gitignore`、`license` —— 否则会与本地历史冲突
6. 点 **Create repository**

---

## 3. 关联远程仓库并推送

把下面 URL 里的 `你的用户名` 和 `仓库名` 换成实际的：

```bash
cd /d D:\学生宿舍管理系统

git branch -M main
git remote add origin https://github.com/你的用户名/仓库名.git
git push -u origin main
```

推送时 GitHub 会要求认证：

| 方式 | 做法 |
| --- | --- |
| **HTTPS（最简单）** | 用户名填 GitHub 用户名，**密码位置填 Personal Access Token**（不是登录密码） |
| SSH（一劳永逸） | `ssh-keygen -t ed25519 -C "你的邮箱"` → 把 `~/.ssh/id_ed25519.pub` 贴到 GitHub → Settings → SSH and GPG keys |

**如何生成 Token**：GitHub → 右上角头像 → Settings → Developer settings →
Personal access tokens → **Tokens (classic)** → Generate new token →
勾选 `repo` 权限 → 生成后复制（只显示一次）。

Windows 首次推送后，凭据会存进「Windows 凭据管理器」，之后不用再输。

---

## 4. 验证

浏览器打开 `https://github.com/你的用户名/仓库名`，应能看到：

- 文件列表：`backend/` `frontend/` `sql/` `docs/` `README.md` 等
- README 自动渲染（含表格、代码块、目录结构）
- 提交记录：`feat: 学生公寓寝室分配管理系统 ...`
- **不应该**出现 `node_modules`、`target`、`application-local.yml`

---

## 5. 后续日常提交

```bash
cd /d D:\学生宿舍管理系统
git add -A
git commit -m "feat: 新增用户管理页面"
git push
```

推荐提交信息前缀：`feat:` 新功能、`fix:` 修复、`docs:` 文档、`style:` 样式、`refactor:` 重构、`chore:` 杂项。

---

## 6. 别人 clone 下来怎么跑

```bash
git clone https://github.com/你的用户名/仓库名.git
cd 仓库名

# 1) 导入数据库
mysql -u root -p < sql/01_schema.sql
mysql -u root -p < sql/02_triggers.sql
mysql -u root -p < sql/03_data.sql

# 2) 配置本地密码（关键：仓库里没有密码）
cd backend/src/main/resources
copy application-local.yml.example application-local.yml     # Windows
# cp application-local.yml.example application-local.yml     # macOS/Linux
# 然后编辑 application-local.yml，把 password 改成自己的 MySQL 密码

# 3) 启动后端
cd ../../../
mvn spring-boot:run

# 4) 启动前端
cd frontend
npm install
npm run dev
```

> 单文件（前端打进 jar）模式需要先 `npm run build` 再把 `dist` 复制到
> `backend/src/main/resources/static/`（该目录已被 `.gitignore` 忽略，属构建产物）。

---

## 7. 常见问题

| 现象 | 原因 / 解决 |
| --- | --- |
| `fatal: remote origin already exists` | 先 `git remote remove origin` 再重新 add |
| `Authentication failed` | 密码位置必须填 **Token**，不是 GitHub 登录密码 |
| `Updates were rejected because the remote contains work...` | 建仓库时勾了 README/`.gitignore`，先 `git pull --rebase origin main` 再 push |
| 推送卡住 / 超时 | 国内网络问题，可配代理：`git config --global http.proxy http://127.0.0.1:7890`（端口换成你的） |
| 警告 `LF will be replaced by CRLF` | Windows 换行提示，无害；仓库已加 `.gitattributes` 统一处理 |
| 不小心提交了 `application-local.yml` | `git rm --cached backend/src/main/resources/application-local.yml` 后 commit，并**立即修改数据库密码** |
| 想删除已推送的敏感文件 | 用 `git filter-repo` 重写历史，或直接删仓库重建（历史里的内容仍可被看到） |

---

## 8. 可选加分项

- **加 LICENSE**：GitHub 仓库页 → Add file → Create new file → 输入 `LICENSE`，选择 MIT 模板。
- **加截图**：运行后截图放到 `docs/images/`，在 README 顶部加：
  ```markdown
  ![统计看板](docs/images/dashboard.png)
  ```
- **GitHub Actions**：`.github/workflows/build.yml` 自动跑 `mvn -B package` 与 `npm run build`，
  可作为「代码可构建」的证明。
- **Release 发便携包**：`D:\学生宿舍管理系统\学生宿舍管理系统-便携版.zip` 这类大文件不要提交进仓库，
  用 GitHub 的 Releases 上传（单个文件上限 2 GB）。
