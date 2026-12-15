# Kế Hoạch Phân Công & Quản Lý Task: FitLog (Gym Tracker)

**Tài liệu gốc:** [gym_tracker_project_spec.md](./gym_tracker_project_spec.md)  
**Quy mô nhóm:** 2 thành viên | **Thời hạn:** 14 ngày (2 tuần)  
**Mô hình triển khai:** Chốt Contract sớm (`CORE`) -> Phát triển song song 2 nhánh độc lập -> Tích hợp & Kiểm thử sớm.

---

## 1. Phân vai & Quy ước làm việc nhóm

### Thành viên phụ trách
- **Dev A (`@ten_ban_A`):** Phụ trách nhánh **Internet API, Thư viện bài tập & Trang chủ** (`CAT-*`, `HOME-*`).
- **Dev B (`@MinhQuang`):** Phụ trách nhánh **Room Database, Ghi chép buổi tập & Lịch sử** (`DB-*`, `LOG-*`, `HIS-*`).
- **Làm chung:** Dựng khung dự án (`CORE-*`), Tích hợp (`INT-*`), Kiểm thử & Đóng gói (`TEST-*`, `POLISH-*`, `DOC-*`).

### Quy tắc Git & Chống xung đột (Conflict)
1. **Đặt tên nhánh theo Mã tính năng:** `feat/<MA-TASK>-mo-ta-ngan` (Ví dụ: `feat/CAT-01-retrofit-api`, `feat/LOG-01-workout-logger`).
2. **Commit rõ mã task:** `[CAT-02] Add muscle group FilterChip and search bar`.
3. **Merge nhỏ mỗi 1–2 ngày:** Hoàn thành xong mã nào thì mở Pull Request (PR) merge vào `main` ngay, không giữ nhánh riêng quá 3 ngày.
4. **Ranh giới thư mục code:** Ai làm màn nào chỉ sửa package màn đó (`ui/catalog`, `ui/home` của Dev A; `ui/logger`, `ui/history` của Dev B). Các file dùng chung (`data/model`, `di/AppContainer.kt`, `ui/FitLogApp.kt` (NavHost), `ui/navigation/FitLogRoutes.kt`) phải báo nhau trước khi sửa.

### Checklist 3 quyết định kỹ thuật cần chốt trong Ngày 1 (Trước khi tách nhánh)
- [ ] **Nguồn API bài tập:** Chốt dùng JSON tĩnh từ `free-exercise-db` (GitHub Raw) qua Retrofit + Moshi để cấu trúc phẳng, ổn định và không giới hạn quota.
- [ ] **Cơ chế chọn bài tập vào buổi tập (`LOG-01`):** Dùng `ModalBottomSheet` chọn bài trực tiếp ngay trong màn `Active Workout Logger` (đọc từ `ExerciseRepository`) để giữ nguyên state buổi tập và đồng hồ đang chạy.
- [ ] **Chốt Contract 3 Model & 2 Interface Repository:** Cả 2 cùng duyệt file model và interface trong `CORE-02` trước khi bắt đầu code tính năng riêng.

---

## 2. Sơ đồ phụ thuộc các Task (Dependency Flow)

```mermaid
flowchart LR
    CORE01["CORE-01: Khởi tạo Project & Gradle"] --> CORE02["CORE-02: Models + Fake Repos + AppContainer + NavHost"]

    CORE02 --> CAT01["CAT-01: Retrofit + Moshi API (Dev A)"]
    CAT01 --> CAT02["CAT-02: UI Thư viện bài tập (Dev A)"]
    CAT02 --> CAT03["CAT-03: Chi tiết bài tập + YouTube Intent (Dev A)"]
    CORE02 --> HOME01["HOME-01: Trang chủ + Preset Routines (Dev A)"]

    CORE02 --> DB01["DB-01: Room DB + DAO (Dev B)"]
    CORE02 --> LOG01["LOG-01: UI/VM Ghi chép hiệp tập (Dev B)"]
    LOG01 --> LOG02["LOG-02: Rest Timer + Validate & Lưu DB (Dev B)"]
    DB01 --> LOG02
    DB01 --> HIS01["HIS-01: Lịch sử + Chi tiết + Share Intent (Dev B)"]

    CAT01 --> INT01["INT-01: Ghép End-to-End (Chung)"]
    HOME01 --> INT01
    LOG02 --> INT01
    HIS01 --> INT01

    INT01 --> TEST["TEST-01 & TEST-02: Unit + Compose UI Tests"]
    TEST --> POLISH["POLISH-01 & DOC-01: Icon, Máy thật & Báo cáo"]
```

---

## 3. Danh sách Mã Tính Năng & Tiêu chí hoàn thành (Backlog)

### Gói 0: Nền tảng dùng chung (`CORE`) — Làm chung Ngày 1–2

| Mã | Tên công việc | Phụ trách | Phụ thuộc | Tiêu chí hoàn thành (Definition of Done) | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| **`CORE-01`** | Khởi tạo Android Project & Cấu hình Gradle | Chung | — | Project Compose Material 3 build thành công trên máy cả 2 thành viên; khai báo đủ dependencies: Navigation, ViewModel, Retrofit + Moshi, Coil, Room + KSP, DataStore Preferences, WindowSizeClass, JUnit & Compose UI Test. | `[x]` |
| **`CORE-02`** | Chốt Models, Repository Interfaces (`Fake`), `AppContainer` & Adaptive Shell | Chung | `CORE-01` | Có đủ `Exercise`, `WorkoutSession`, `WorkoutSet`, `enum class MuscleGroup`; có `ExerciseRepository`, `WorkoutRepository` & `UserPreferencesRepository` (DataStore) kèm bản `Fake` trả dữ liệu mẫu; `NavHost` chuyển được giữa 4 tab chính và tự đổi `NavigationBar` ↔ `NavigationRail` theo `WindowWidthSizeClass`. | `[x]` |

---

### Gói 1: Nhánh API, Thư viện bài tập & Trang chủ — Dev A (Ngày 3–8)

| Mã | Tên công việc | Phụ trách | Phụ thuộc | Tiêu chí hoàn thành (Definition of Done) | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| **`CAT-01`** | Kết nối REST API bài tập với Retrofit & Moshi | Dev A | `CORE-02` | Viết `ExerciseApiService`, DTO + mapper sang `Exercise`, và `NetworkExerciseRepository` (có cache trên RAM sau lần tải đầu tiên); xử lý `IOException` / lỗi mạng an toàn trong Coroutine. | `[x]` |
| **`CAT-02`** | Màn hình Thư viện bài tập (`Exercise Catalog`) | Dev A | `CAT-01` | `CatalogViewModel` dùng `Flow.combine()` (Search + `FilterChip` nhóm cơ + API) phát `StateFlow<CatalogUiState>` (`Loading`, `Success`, `Error` có nút *Thử lại*); nút đổi List ↔ Grid lưu qua **DataStore** (`isGridLayout`); hiển thị ảnh `AsyncImage` (Coil). | `[x]` |
| **`CAT-03`** | Màn hình Chi tiết bài tập & Mở YouTube | Dev A | `CAT-02` | Hiển thị ảnh lớn, nhóm cơ, dụng cụ, các bước thực hiện; bấm nút *"Xem video hướng dẫn"* mở đúng tìm kiếm bài tập trên YouTube qua Implicit Intent (`Intent.ACTION_VIEW`). | `[x]` |
| **`HOME-01`** | Màn hình Trang chủ (`Home / Dashboard`) | Dev A | `CORE-02` | Hiển thị thẻ thống kê tuần này (số buổi tập, tổng Volume tính bằng hàm mở rộng, tổng số hiệp); nút *"Bắt đầu buổi tập trống"* và 4 thẻ *Preset Routines* (*Push, Pull, Leg, Full Body*). *(Dùng `FakeWorkoutRepository` trước, ghép Room ở `INT-01`)*. | `[x]` |

---

### Gói 2: Nhánh Room DB, Ghi chép buổi tập & Lịch sử — Dev B (Ngày 3–8)

| Mã | Tên công việc | Phụ trách | Phụ thuộc | Tiêu chí hoàn thành (Definition of Done) | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| **`DB-01`** | Thiết lập Room Database, `OfflineWorkoutRepository` & DataStore | Dev B | `CORE-02` | Tạo `FitLogDatabase` (Singleton `@Volatile` + `synchronized`), entity `WorkoutSession` & `WorkoutSet` (FK `CASCADE`), `WorkoutDao` (`@Transaction` insert, `Flow` lịch sử/chi tiết, delete), `UserPreferencesRepository` (DataStore lưu `defaultRestSeconds` & `isGridLayout`); kiểm tra bảng bằng **Database Inspector**. | `[x]` |
| **`LOG-01`** | Màn hình Ghi chép buổi tập (`Active Workout Logger`) | Dev B | `CORE-02` | `ActiveWorkoutViewModel` giữ state khi xoay màn hình; đồng hồ đếm thời lượng tập (Elapsed Time); mở BottomSheet chọn bài tập (từ `FakeExerciseRepository` trước); thêm/xóa set, nhập `Kg` (`Decimal`) & `Reps` (`Number`), tự điền sẵn thông số hiệp liền trước, áp dụng State Hoisting. | `[x]` |
| **`LOG-02`** | Đồng hồ nghỉ (Rest Timer) & Lưu kết quả buổi tập | Dev B | `LOG-01`, `DB-01` | Tick `Checkbox` hoàn thành hiệp tự kích hoạt Rest Timer đếm ngược bằng Coroutine trong `viewModelScope` (giữ nguyên khi xoay màn hình); thời gian mặc định 60s/90s/120s chọn bằng `FilterChip` và lưu/đọc qua **DataStore**; có nút `+15s` và `Bỏ qua`; bấm *"Hoàn thành buổi tập"* kiểm tra có ít nhất 1 hiệp hoàn thành (reps > 0), tính tổng Volume, lưu qua `WorkoutRepository` (`OfflineWorkoutRepository` → Room khi bật ở `INT-01`) và điều hướng sang Lịch sử. | `[x]` |
| **`HIS-01`** | Màn hình Lịch sử & Chi tiết buổi tập cũ + Chia sẻ | Dev B | `DB-01` | `HistoryViewModel` chuyển `Flow` từ Room bằng `stateIn(WhileSubscribed(5_000))`; `LazyColumn` hiển thị các buổi tập từ mới đến cũ (kèm Empty State khi chưa có dữ liệu); màn chi tiết xem lại từng bài/hiệp, xóa được buổi tập, và có nút *"Chia sẻ kết quả"* qua Implicit Intent (`Intent.ACTION_SEND`). | `[x]` |

---

### Gói 3: Tích hợp, Kiểm thử & Hoàn thiện — Làm chung (Ngày 9–14)

| Mã | Tên công việc | Phụ trách | Phụ thuộc | Tiêu chí hoàn thành (Definition of Done) | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| **`INT-01`** | Tích hợp End-to-End 2 nhánh vào `AppContainer` | Chung | `CAT-01..03`, `HOME-01`, `LOG-02`, `HIS-01` | Thay toàn bộ `Fake` bằng `NetworkExerciseRepository` & `OfflineWorkoutRepository` (bật cờ `USE_ROOM_WORKOUT_REPOSITORY` trong `AppContainer`); bấm *Preset Routine* ở `Home` nạp đúng danh sách bài tập thật và tên Preset (làm tiêu đề buổi tập) vào `Logger`; chọn bài trong `Logger` lấy từ danh sách bài tập API; thống kê ở `Home` nhảy số thật sau khi lưu buổi tập. | `[ ]` |
| **`TEST-01`** | Viết 3 Unit Tests (Mô hình AAA — Lesson 5) | Dev A | `INT-01` | Pass đủ 3 Unit Tests: (1) `calculateSessionVolume`, (2) `estimateOneRepMax`, (3) lọc danh sách bài tập kết hợp từ khóa + `MuscleGroup`. | `[ ]` |
| **`TEST-02`** | Viết 2 Compose UI Tests (Lesson 5) | Dev B | `INT-01` | Pass đủ 2 UI Tests trên màn Logger: (1) bấm *"+ Thêm hiệp"* làm tăng số dòng set hiển thị, (2) tick hoàn thành 1 hiệp làm xuất hiện thanh Rest Timer (dùng sẵn `LoggerTestTags`, ví dụ `REST_TIMER_BAR`). | `[ ]` |
| **`POLISH-01`** | Adaptive Icon, Accessibility, Edge-case & Máy thật | Chung | `INT-01` | Thiết kế Adaptive App Icon 2 lớp (`mipmap`) + Vector Drawable; đảm bảo **Accessibility** (Lesson 4: nút chạm `>= 48dp`, `contentDescription`, quét **Accessibility Scanner**); kiểm tra xoay ngang/dọc không mất buổi tập đang dở, bàn phím không che ô nhập `Kg`/`Reps`, bật/tắt Wi-Fi ở Catalog hoạt động đúng; cài chạy mượt APK trên điện thoại thật. | `[ ]` |
| **`DOC-01`** | Hoàn thiện README, Báo cáo & Video Demo | Chung | `TEST-01`, `TEST-02`, `POLISH-01` | Cập nhật `README.md` (ảnh chụp màn hình, hướng dẫn build, kiến trúc); chuẩn bị slide bảo vệ bám sát bảng Rubric **Lesson 1–9** (kèm ảnh **Database Inspector** & **Accessibility Scanner**); quay sẵn 1 video demo dự phòng. | `[ ]` |

---

### Gói 4: Mở rộng (Nice-to-Have) — Chỉ làm nếu xong hết Gói 0–3 trước Ngày 12

| Mã | Tên công việc | Phụ trách | Điều kiện mở | Mô tả ngắn | Trạng thái |
| :--- | :--- | :---: | :---: | :--- | :---: |
| **`OPT-01`** | Kỷ lục cá nhân (Personal Record - PR) | Tự chọn | Xong `TEST-*` | Hiển thị huy hiệu/mức tạ nặng nhất từng nâng của bài tập. | `[ ]` |
| **`OPT-02`** | Tạo Routine mẫu cá nhân | Tự chọn | Xong `TEST-*` | Lưu danh sách bài tập yêu thích thành Routine mới ở Trang chủ. | `[ ]` |
| **`OPT-03`** | Chuyển đổi giao diện Sáng / Tối | Tự chọn | Xong `TEST-*` | Nút bật/tắt Dark Mode / Dynamic Color Material 3. | `[ ]` |

---

## 4. Lịch trình 14 Ngày Chạy Song Song (Sprint Timeline)

| Ngày | Nhánh Dev A | Nhánh Dev B | Mốc đồng bộ nhóm (Sync Milestone) |
| :--- | :--- | :--- | :--- |
| **Ngày 1 – 2** | Cùng dựng `CORE-01` & `CORE-02` (Models, Fake Repos, NavHost) | Cùng dựng `CORE-01` & `CORE-02` (AppContainer, Adaptive Shell) | **Mốc 1 (Tối Ngày 2):** Merge `CORE` vào `main`. Cả 2 máy chạy lên được khung 4 tab điều hướng. |
| **Ngày 3 – 4** | Làm `CAT-01`: Retrofit + Moshi + `NetworkExerciseRepository` | Làm `DB-01`: Room Entities, `WorkoutDao` + `OfflineWorkoutRepository` | **Mốc 2 (Tối Ngày 4):** Merge tầng Data của cả 2 vào `main` (chưa đụng UI của nhau). |
| **Ngày 5 – 6** | Làm `CAT-02`: UI Thư viện bài tập (Search, Filter, Coil, Loading/Error) | Làm `LOG-01`: UI & ViewModel màn Ghi chép hiệp tập + Elapsed Time | Review nhanh PR của nhau để đảm bảo dùng chung đúng Material 3 Theme. |
| **Ngày 7 – 8** | Làm `CAT-03` (Chi tiết + YouTube Intent) & `HOME-01` (Dashboard + Preset) | Làm `LOG-02` (Rest Timer + Lưu Room) & `HIS-01` (Lịch sử + Share Intent) | **Mốc 3 (Tối Ngày 8):** Đủ toàn bộ 6 màn hình chạy độc lập. |
| **Ngày 9 – 10** | Cùng ghép `INT-01` (Preset -> Logger) & viết `TEST-01` (3 Unit Tests) | Cùng ghép `INT-01` (Picker API -> Logger) & viết `TEST-02` (2 UI Tests) | **Mốc 4 (Tối Ngày 10):** Luồng End-to-End hoàn chỉnh + Pass toàn bộ Automated Tests. |
| **Ngày 11 – 12** | Làm `POLISH-01`: Adaptive Icon, Empty States, kiểm tra xoay ngang/tablet | Làm `POLISH-01`: Fix edge-case bàn phím, timer, test APK trên máy thật | **Mốc 5 (Tối Ngày 12 — Feature Freeze):** Ngưng thêm tính năng mới, chốt bản build ổn định. |
| **Ngày 13 – 14** | Làm `DOC-01`: Cập nhật `README.md`, chụp ảnh màn hình, slide Lesson 1–8 | Làm `DOC-01`: Chuẩn bị dữ liệu mẫu trên máy demo, quay video dự phòng | **Sẵn sàng bảo vệ đồ án.** |
