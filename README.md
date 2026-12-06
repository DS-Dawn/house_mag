# 房东工具（house_mag）

一个完全离线运行的房东记账 App：管理房产 / 房间 / 租客，记录收租流水与水电账单，
支持把数据库和身份证照片打包备份，并可随时导入还原。

- 包名：`com.example.house_mag`
- 最低版本：Android 9（minSdk 28），目标版本：Android 15（targetSdk 35）
- 语言：Java + ViewBinding，UI 使用 Material Components
- 数据库：SQLite（`my_house_database.db`，`DatabaseHelper`）

---

## 1. 项目结构

```
app/src/main/java/com/example/house_mag/
├── MainActivity.java            底部导航容器（首页 / 房产）
├── ui/
│   ├── home/HomeFragment.java   首页概览：房产数、房间数、在租租客数 + 常用入口
│   └── house/
│       ├── HouseFragment.java   房产列表
│       └── AddHouse.java        添加房产（按楼层 × 每层房间数批量生成房间）
├── src/                         各业务页面（Activity）
│   ├── RoomList.java            某房产下的房间列表（可添加房间）
│   ├── RoomPage.java            房间详情：添加租客、收租流水、修改/删除
│   ├── RoomSet.java             房间名称与租金
│   ├── HouseSet.java            房产改名 / 删除房产
│   ├── TenantSet.java           添加租客（含身份证照片上传）
│   ├── TenantPage.java          租客详情 / 办理退租
│   ├── RentPage.java            某房间的收租流水列表
│   ├── RentAdd.java             录入水电用量
│   ├── RentData.java            单期账单详情（收账、分享、删除）
│   ├── RentMag.java             房租数据入口页
│   ├── RentMagData.java         按月统计租金收入
│   ├── TaxList.java             水电单价列表
│   ├── TaxSet.java              新增水电单价
│   ├── TaxMagData.java          按月统计水电支出
│   ├── TenantMagData.java       按房产/房间查找租客
│   └── BackupMag.java           备份管理：打包数据库 + 照片，支持导入还原
├── pojo/                        实体类
├── adapter/                     ListView 适配器
├── sql/DatabaseHelper.java      建表 / 增量升级
└── utils/
    ├── ImagePickerUtil.java     拍照 / 相册 / 微信 / 文件 四合一选图
    ├── BackupManager.java       备份 zip 打包 / 解析 / 按表导入
    ├── ShareUtils.java          分享备份文件
    └── SqlUtil.java / ToolUtils.java
```

界面资源：`app/src/main/res/layout/`，设计规范集中在
`res/values/colors.xml`、`res/values/styles.xml`、`res/values/themes.xml`。

---

## 2. 数据库兼容性约定（重要）

> 旧版 APK 和新版 APK 必须都能打开同一份数据，所以：

1. **已有表结构一律不改**：不改列名、列类型、列顺序，也不删表。
2. **只允许新增表**：新增表时把 `CREATE TABLE IF NOT EXISTS ...` 追加到
   `DatabaseHelper.CREATE_STATEMENTS` 即可，**`DATABASE_VERSION` 保持 1，不要上调**。
3. **升级不做破坏性操作**：`onUpgrade()` 只补建缺失的表，绝不 `DROP`；
   `onDowngrade()` 为空实现；`onOpen()` 每次打开时幂等补建缺失的新表。
4. 当前 `DATABASE_VERSION = 1`。把版本号固定住是有意为之：
   老 APK 没有重写 `onDowngrade()`，一旦库版本被写成 3，装回旧 APK 会直接抛
   `SQLiteException: Can't downgrade database from version 3 to 1` 而无法启动。
   固定在 1 之后，旧库 → 新 App（自动补 3 张新表）、新库 → 旧 APK（版本相同、
   旧代码只读它认识的 7 张表）两个方向都能正常打开，数据不会丢。

现有表：`house`、`room`、`house_and_room`、`tenant`、`room_t_group`、
`w_e_tax`、`room_w_e_tax`（**结构与 v1 完全一致，一列未动**），以及后来追加的新表：

| 表 | 用途 |
| --- | --- |
| `rent_collection` | 收租备注，主键 `room_id + period` |
| `collection_due` | 每个月的缴费日基准（默认 5 号，可改成 14 号等），主键 `period` |
| `tenant_profile` | 租客补充信息（月租金 / 押金 / 备注），主键 `tenant_id` |

### 老数据（v1）升到新版后的表现

v1 的 7 张表和新版完全一致，直接用新版打开即可，不需要导出导入。实测过的差异：

- 新表（收租备注 / 缴费日 / 租客月租押金备注）为空：租客详情的「月租金 / 押金 /
  备注」显示「—」，编辑一次就会写入；「本月缴费日」按默认 5 号计算。
- v1 退租只写 `is_leave = 1`、不写 `leave_date`：详情页「退租日期」显示「已退租」。
- v1 允许同一房产下房间重名：老数据里的两条同名房间仍各自独立，
  但新版「添加房间」会把同名当成已存在而拒绝再加。
- `house.room_number` 是 v1 维护的计数器，可能和实际房间数不一致：
  房产卡显示「共 5 个房间」、房间列表按关联统计显示「4 间」。
  新版添加房间会按实际关联重算这个字段，之后两边就一致了。
- 身份证照片存在 `Android/data/<包名>/files/Pictures`，路径是绝对路径：
  只要文件还在就能显示；只导入 `.db` 不导照片时会显示占位图（新版编辑页可重新上传）。

---

## 3. 身份证照片上传（v1.12 重做）

`TenantSet` 页面点击「人像面 / 国徽面」后弹出底部面板，支持四种来源：

| 来源 | 实现 | 说明 |
| --- | --- | --- |
| 拍照 | `ActivityResultContracts.TakePicture` + FileProvider | 自动按 EXIF 修正方向 |
| 相册 | `PickVisualMedia`（Android 13+ 照片选择器，低版本自动回退） | 不再依赖已废弃的 `MediaStore.Images.Media.DATA`，修复 Android 10+ 选图返回空路径导致上传失败的问题 |
| 从微信中选择 | 查询 MediaStore 中相册名为 `WeiXin / WeChat / 微信 / MicroMsg` 的图片，宫格选择 | 需要相册读取权限；找不到时提示「先在微信中长按图片 → 保存到手机」，并可直接改用文件选择 |
| 从文件中选择 | `ACTION_OPEN_DOCUMENT`（`image/*`） | 可浏览微信文件夹、下载目录等 |

选中的图片会统一压缩：先按长边 ≤ 1600px 缩放，再用 **自适应 JPEG 质量**
（88 → 82 → … → 46）压到 **单张 ≤ 1.5MB**，实在压不下去再等比缩小重压，
结果是复制到应用私有目录 `Android/data/com.example.house_mag/files/Pictures/`，
数据库只保存绝对路径，因此不会出现「URI 权限过期导致图片打不开」的问题。

---

## 4. 构建

```bash
# Windows
gradlew.bat assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

需要 JDK 11+ 与 Android SDK 35。Gradle 依赖已锁定在
`gradle/libs.versions.toml`。

---

## 5. App 图标

图标由脚本生成，**不要手改 `res/mipmap-*` 里的 PNG**：

```bash
# 生成全部图标资源（自适应前景 / 渐变背景 / 各密度旧版图标 / 商店大图）
python tools/generate_icon.py final
# 预览候选方案（圆角遮罩、圆形遮罩、96 / 48px 小图）
python tools/generate_icon.py preview    # 输出 tools/preview.png
```

设计：teal 渐变底 + 白色房屋剪影 + 挖空的「¥」。房屋 = 房产与房间，
¥ = 收租与账单；图形控制在自适应图标 72dp 安全圆内，圆角遮罩和圆形
遮罩都不会被切边。换配色改脚本顶部的 `TEAL_LIGHT` / `TEAL_DEEP` /
`AMBER` 后重跑即可，脚本里还留了 `amber`（金色 ¥）、`gold_roof`
（金色屋顶）两种备选方案。

---

## 6. 数据备份与还原（v1.13 重做）

首页 →「备份管理」进入独立页面，分四块：

**本机数据**：房产 / 房间 / 在租租客数量、数据库大小、身份证照片张数与体积、数据库版本。

**备份**：可选「数据 + 照片」或「仅数据」，然后

- 「生成备份并分享」：打包后调起系统分享面板，可发微信「文件传输助手」；
- 「保存到手机『下载』」：另存到公共下载目录 `下载/房东工具/`（Android 10+ 走 MediaStore，卸载不丢）。

备份包是普通 zip，可自己解压查看：

```
my_house_database.db      数据库快照（备份前先 wal_checkpoint，保证是最新状态）
Pictures/IMG_xxx.jpg      租客身份证照片
backup-info.txt           备份时间、条数、体积，导入前用于预览
```

**加载备份**：用系统文件选择器挑 `.zip` 或 `.db`，先弹出预览
（备份时间 / 房产房间租客数 / 照片张数 / 数据库版本 / 体积），确认后导入。

**备份记录**：列出本机所有备份包，点按重新发送，长按删除；
每次导入前还会自动生成一份 `before_import_*.zip`，导错了可以拿它回滚。

导入的实现要点（决定兼容性）：

- **不替换数据库文件**，而是逐表「清空 + 逐行写回」，全程一个事务，
  失败自动回滚，因此导入后不需要重启 App；
- 只写「本机表与备份表都存在的列」，所以 v1 / v2 的老备份（缺少
  `rent_collection`、`collection_due`、`tenant_profile`）可以直接导入，
  备份里没有的新表留空；**表结构一列都不改**；
- 照片先落盘再回填路径：备份里的绝对路径可能是别的手机上的，
  导入时按文件名重新指向本机 `files/Pictures` 目录。

---

## 7. 设备适配

- **系统版本**：minSdk 28 / targetSdk 35，即 Android 9 ~ Android 15 都能装。
  targetSdk 35 在 Android 15 上会强制 edge-to-edge，主题里用
  `windowOptOutEdgeToEdgeEnforcement` 保持旧版沉浸式，避免内容被状态栏压住。
- **深色模式**：应用固定浅色（`android:forceDarkAllowed=false`），
  系统开启深色时仍是白底深字，不会出现白底白字。
- **屏幕尺寸**：竖屏为主，360×640dp 的小屏、411×914dp 的主流手机都能完整显示，
  长内容一律可滚动；800dp 宽的平板可用，但没有专门的平板布局，
  卡片只是被拉宽（没有双栏）。
- **字体大小**：跟随系统字号，1.5 倍下输入框、按钮、列表都按 wrap_content 撑开，
  不会截断；小屏 + 1.5 倍字号是最紧的组合，内容仍可滚动查看。
- **横屏**：没有锁定方向，旋转后可以正常使用，但页面会变成
  「顶部卡片 + 下面滚动」，没有单独的横屏布局。
- **权限**：Android 13+ 读相册用 `READ_MEDIA_IMAGES`，12 及以下用
  `READ_EXTERNAL_STORAGE`；相机权限运行时申请；Android 14 的
  「仅选择部分照片」模式下，「从微信中选择」只能看到已授权的图片，
  可以改用系统相册选择器。备份另存到「下载」目录在 Android 10+ 走 MediaStore，
  Android 9 没给存储权限时自动回退到应用自己的下载目录，不会失败。
- **未做**：平板双栏 / 折叠屏展开态布局、横屏专属排版、多语言（只有中文）、
  完整的 TalkBack 无障碍描述。

---

## 8. 版本

- 2.0（versionCode 10）：
  - 数据库版本号固定为 1，新表改为打开时幂等补建：升级到新版后即便再装回旧 APK
    也不会因 `onDowngrade` 抛 `Can't downgrade database` 而打不开；
  - 房租数据页新增「年度统计」：当年合计、已收 / 待收 / 笔数，以及 12 个月柱状图
    （选中月份高亮，有账单的月份浅青、空的留一条灰线）；点年份标签可切换年份，
    切换时自动跳到该年最后一个有账单的月份；
  - 年度统计做成列表头，和账单一起滚动，不占用固定高度；月份没账单时给出提示文案；
  - 房间列表新增「添加房间」：房间号 + 月租金（选填），
    房间号在同一房产内查重，并按现有编号自动建议下一间（如 203）；
  - 新增房间在一个事务里写 `room` 与 `house_and_room`，并按关联关系重算
    `house.room_number`，房产卡片上的「共 N 个房间」随之更新；
  - 房间列表显示房间总数，列表为空时给出「点下方添加房间」提示；
  - 租金信息页的「分享 / 删除」改成同高同宽的彩色块按钮（分享＝青色块、
    删除＝粉色块＋加粗红字），并修掉描边按钮上下内缩 6dp 导致比实心按钮矮一截的问题；
  - 首页去掉「使用提示」卡片，页面到「备份管理」为止；
  - 租客详情新增「修改信息」：复用添加租客表单的编辑模式，姓名 / 性别 / 手机号 /
    身份证号 / 身份证照片 / 入住日期 / 月租金 / 押金 / 备注都能改，
    保存后详情页自动刷新；照片不重新上传时沿用原图；
  - 已退租的租客不再显示「修改信息 / 办理退租」，只保留一个「删除租客」按钮，
    姓名旁用「在租中 / 已退租」标签标明状态；
  - 新增删除租客：二次确认后在一个事务里清掉 `tenant`、`room_t_group`、`tenant_profile`
    里属于该租客的行，旁边的身份证照片若没有别的租客在用也一并删除文件；
    收租备注按「房间 + 月份」存，属于房间，不受影响；
  - 编辑时身份证号查重排除租客自己，重复会提示「该身份证号已被其他租客使用」；
  - 表结构未做任何改动。
- 1.13（versionCode 3）：
  - 备份管理重做为独立页面：本机数据概览、备份（含 / 不含照片）、
    加载备份（含预览确认）、备份记录（长按删除）；
  - 备份包改为 zip（数据库 + 身份证照片 + `backup-info.txt`），
    可分享到微信，也可另存到公共「下载」目录；
  - 新增导入 / 还原：支持 `.zip` 备份包或单独的 `.db`，v1 老备份也能导入；
    导入前自动生成一份 `before_import_*.zip` 兜底；
  - 导入按表覆盖（事务 + 只写同名列），不替换数据库文件、不需要重启，
    且不修改任何表结构；
  - 照片路径在导入时按文件名重新映射到本机目录。
- 1.12（versionCode 2）：
  - UI 全面改版（首页概览、房产 / 房间 / 租客 / 账单列表卡片化）；
  - 首页新增「收租情况」：按自然月查看每间在租房间的已交 / 未交 / 逾期，逾期可加备注；
  - 空置房间（无未退租租约）不计入收租统计，也不在列表中显示；
  - 新增 `rent_collection` 表存备注（v2，只加表不改旧表）；
  - 身份证上传支持相册 / 微信 / 文件三种来源；
  - 数据库升级改为纯增量，不再 DROP；
  - 统计页改为「只选年月」的选择器，金额按所选自然月统计；
  - 账单详情可从统计列表直接点开并改版，收账后统计自动刷新；
  - 办理退租会写入退租日期，状态与在租人数同步；
  - 适配系统字体放大：文案统一 wrap_content，1.5 倍字号下不截断、不重叠；
  - 换成新的应用图标（房屋 + ¥，自适应 / 圆形 / 单色主题图标齐全）。
  - 「租客数据」改为「租客查找」：打开即列出全部租客，支持姓名 / 手机号 /
    身份证号实时搜索，并可叠加房产、房间筛选（修掉了要点两次才出数据的 bug）。
  - 收租情况补充「总应缴 / 总缴纳 / 已交租户」，并支持按月设置缴费日基准
    （例如每月 14 号），改完逾期天数立即重算（新增 `collection_due` 表）。
  - 房间管理三个按钮统一高度，租金流水 / 租金设置改为浅色块底 + 加粗文字。
  - 录入水电的「水电单价」由原生 Spinner 改为卡片式选择器 + 弹窗单选。
  - 上传图片改为自适应质量压缩，单张一律 ≤ 1.5MB。
  - 添加租客页按常见租房 App 重排：姓名 / 性别 / 手机 / 身份证，
    入住日期、月租金（按房间租金预填）、押金、备注，
    新增 `tenant_profile` 表存押金 / 月租 / 备注，租客详情同步展示。
- 1.11（versionCode 1）：原始版本。
