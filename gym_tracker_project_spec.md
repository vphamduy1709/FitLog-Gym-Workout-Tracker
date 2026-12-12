# Bản Mô Tả Dự Án: Ứng Dụng Gym Tracker (FitLog)
**Học phần:** Mobile Programming (IT4785 / IT4785E)  
**Thời gian thực hiện:** 2 tuần (14 ngày)  
**Công nghệ cốt lõi:** Kotlin, Jetpack Compose, Material Design 3, MVVM + UDF, Navigation Compose, Coroutines & Flow (`combine`, `stateIn`), Retrofit + Moshi, Coil, Room Database, Preferences DataStore.

---

## 1. Tổng quan & Mục tiêu dự án

**FitLog (Gym Tracker)** là ứng dụng di động giúp người tập gym tra cứu thư viện bài tập theo nhóm cơ, ghi chép nhật ký buổi tập theo thời gian thực (số hiệp, mức tạ, số lần lặp, đồng hồ nghỉ giữa hiệp) và theo dõi lịch sử tiến bộ của bản thân.

> [!IMPORTANT]
> **Chiến lược cho deadline 2 tuần:** Ứng dụng được thiết kế theo hướng **Local-First kết hợp Public REST API**. Bạn **không cần tự viết Backend hay làm chức năng Đăng nhập**, mà vẫn phủ trọn vẹn 100% kiến thức chấm điểm từ `Lesson 1` đến `Lesson 9` (từ Compose UI, Accessibility, State Hoisting, ViewModel/StateFlow, Adaptive UI cho tới Coroutines/Flow, Retrofit, Repository/DI, Room Database, Preferences DataStore và Unit/UI Test).

---

## 2. Ánh xạ tính năng với kiến thức môn học (Rubric Mapping)

Bảng dưới đây đảm bảo mọi phần kiến thức trong [Lectures](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures) đều xuất hiện rõ ràng khi bảo vệ đồ án:

| Bài giảng | Kiến thức cốt lõi | Ứng dụng cụ thể trong Gym Tracker |
| :--- | :--- | :--- |
| **[Lesson 1–3](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%203%20Classes%20and%20objects.pdf)** | `data class`, `enum class`, Null safety, Lambda, Higher-order functions (`filter`, `map`, `sumOf`), Extension functions | Mô hình hóa `Exercise`, `WorkoutSession`, `WorkoutSet`, `enum class MuscleGroup`; lọc bài tập theo nhóm cơ; hàm mở rộng tính tổng Volume buổi tập. |
| **[Lesson 4](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%204%20Build%20your%20first%20Android%20app-Compose.pdf)** | Compose layouts (`Box`/`Column`/`Row`), `@Preview`, `res/`, **Accessibility** (`48dp` touch target, `contentDescription`, `clearAndSetSemantics`, Accessibility Scanner) | Dựng giao diện Material 3 rõ nét, nút bấm/Checkbox tối thiểu `48dp × 48dp` cho người đang tập gym, đầy đủ `contentDescription` cho icon/ảnh. |
| **[Lesson 5](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%205_Building%20app%20UI.pdf)** | Compose controls (`TextField`, `Checkbox`, `Button`, `FilterChip`), `KeyboardOptions`, **State Hoisting**, **AAA Automated Tests** | Ô nhập `Kg` & `Reps` (bàn phím số), `Checkbox` hoàn thành hiệp; tách Stateless/Stateful composable; viết Unit Test tính Volume/1RM & Compose UI Test màn ghi hiệp tập. |
| **[Lesson 6](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%206_Display%20lists%20and%20Material%20Design_Part%201.pdf)** | `LazyColumn`, `LazyVerticalGrid`, Reusable `Card`, **Adaptive Icon** (`mipmap`), **Vector Drawable** | Danh sách lịch sử buổi tập (`LazyColumn`), lưới nhóm cơ/bài tập (`LazyVerticalGrid`), thiết kế App Icon riêng 2 lớp foreground/background. |
| **[Lesson 7](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%207_Navigation%20and%20app%20architecture.pdf)** | Lifecycle, `ViewModel` + `StateFlow` + `UiState`, **Navigation Compose**, **Implicit Intent**, **Adaptive UI (`WindowSizeClass`)** | Giữ trạng thái buổi tập khi xoay màn hình; chuyển màn qua `NavHost`; dùng `Intent` chia sẻ kết quả tập & mở YouTube xem hướng dẫn; đổi `NavigationBar` ↔ `NavigationRail` theo độ rộng màn hình. |
| **[Lesson 8](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%208_Connect%20to%20the%20internet.pdf)** | **Coroutines** (`viewModelScope`, `LaunchedEffect`), **Retrofit + Moshi**, **Repository + Manual DI (`AppContainer`)**, **Coil (`AsyncImage`)** | Tải danh mục bài tập từ Public API (`free-exercise-db` JSON trên GitHub Raw), hiển thị ảnh bài tập bằng `AsyncImage`, đồng hồ đếm giờ tập & đếm ngược nghỉ giữa hiệp bằng Coroutine trong `viewModelScope` (`delay(1000L)`), `LaunchedEffect` điều hướng một lần sang Lịch sử sau khi lưu buổi tập. |
| **[Lesson 9](file:///Users/phamduyvu/Downloads/Semester%202026.1/Mobile%20Programing/Lectures/Lesson%209_Data%20persistence.pdf)** | **Kotlin Flow** (`combine`, `stateIn` + `WhileSubscribed`), **Room Database** (`@Entity`, `@Dao`, Singleton `@Volatile`, Database Inspector), **Preferences DataStore** | Lưu `WorkoutSession` & `WorkoutSet` bằng Room; đồng bộ realtime Home/History qua `Flow` -> `stateIn`; kết hợp Search + Filter bằng `combine`; dùng **DataStore** lưu `defaultRestSeconds` (60s/90s/120s) và chế độ xem List/Grid ở Catalog. |

---

## 3. Các màn hình & Tính năng chi tiết (Phạm vi MVP)

Ứng dụng gồm **4 màn hình chính** trên thanh điều hướng và **2 màn hình con**, đảm bảo luồng sử dụng mạch lạc mà không bị quá tải khối lượng code.

```mermaid
flowchart LR
    Nav["App Shell (NavigationBar / NavigationRail)"] --> Home["1. Trang chủ (Dashboard)"]
    Nav --> Catalog["2. Thư viện bài tập (API)"]
    Nav --> Logger["3. Buổi tập đang diễn ra"]
    Nav --> History["4. Lịch sử tập luyện"]

    Home -->|"Bắt đầu tập / Chọn lịch mẫu"| Logger
    Catalog -->|"Xem chi tiết"| ExDetail["5. Chi tiết bài tập"]
    ExDetail -->|"Implicit Intent"| YT["Mở YouTube hướng dẫn"]
    Logger -.->|"Chọn thêm bài (BottomSheet, dữ liệu từ ExerciseRepository)"| Catalog
    Logger -->|"Hoàn thành buổi tập"| History
    History -->|"Xem lại buổi cũ"| SessionDetail["6. Chi tiết buổi tập"]
    SessionDetail -->|"Implicit Intent"| Share["Chia sẻ thành tích"]
```

### 3.1. Trang chủ (`Home / Dashboard`)
- **Thẻ thống kê tuần này:** Tổng số buổi đã tập, tổng khối lượng tạ đã nâng ($\text{Total Volume} = \sum (\text{Weight} \times \text{Reps})$), tổng số hiệp hoàn thành.
- **Bắt đầu nhanh:**
  - Nút **"Bắt đầu buổi tập trống (Empty Workout)"**.
  - Danh sách **3–4 lịch tập mẫu có sẵn (Preset Routines)**: *Push Day (Ngực - Vai - Tay sau)*, *Pull Day (Lưng - Tay trước)*, *Leg Day (Chân - Mông)*, *Full Body* — bấm vào sẽ nạp sẵn danh sách bài tập tương ứng vào màn hình tập.

### 3.2. Thư viện bài tập (`Exercise Catalog` — Kết nối Internet)
- Gọi REST API qua **Retrofit + Moshi** (khuyên dùng API mở miễn phí như `free-exercise-db` JSON trên GitHub Raw hoặc `wger.de/api/v2/exerciseinfo/` để tốc độ ổn định, không lo hết quota API key).
- Thanh tìm kiếm (`TextField`) theo tên bài tập + hàng nút lọc theo nhóm cơ (`Ngực`, `Lưng`, `Chân`, `Vai`, `Tay`, `Bụng`).
- Hiển thị danh sách thẻ bài tập gồm: Ảnh minh họa tải bằng **Coil (`AsyncImage`)**, tên bài tập, nhóm cơ chính, dụng cụ (Barbell, Dumbbell, Machine, Bodyweight).
- Trạng thái tải dữ liệu rõ ràng bằng `sealed interface` / `UiState`: **Loading** -> **Success** -> **Error** (có nút *Thử lại*).
- **Màn con — Chi tiết bài tập (`Exercise Detail`):** Hiển thị ảnh lớn, các bước thực hiện, và nút **"Xem video hướng dẫn"** kích hoạt **Implicit Intent (`Intent.ACTION_VIEW`)** tìm bài tập đó trên YouTube.

### 3.3. Ghi chép buổi tập (`Active Workout Logger` — Tính năng trọng tâm)
- Đồng hồ đếm thời gian buổi tập (Elapsed Time).
- Nút **"Thêm bài tập"** mở `ModalBottomSheet` chọn bài (cùng nguồn `ExerciseRepository` với Thư viện bài tập) ngay trong màn hình, để không mất buổi tập và đồng hồ đang chạy.
- Với mỗi bài tập trong buổi:
  - Hiển thị danh sách các hiệp (**Set 1, Set 2, Set 3...**).
  - Mỗi dòng hiệp có: ô nhập **`Kg`** (`KeyboardType.Decimal`), ô nhập **`Reps`** (`KeyboardType.Number`), nút **`Checkbox`** đánh dấu đã tập xong hiệp đó, và nút xóa hiệp.
  - Nút **"+ Thêm hiệp"** (tự động điền sẵn số kg/reps của hiệp liền trước để tiện thao tác).
- **Đồng hồ nghỉ giữa hiệp (Rest Timer):** Khi người dùng tick hoàn thành 1 hiệp (chuyển từ chưa xong → xong), thanh đếm ngược tự động chạy ở cuối màn hình, kèm nút `+15s` hoặc `Bỏ qua`; tick hiệp tiếp theo sẽ đếm lại từ đầu, bỏ tick không dừng đồng hồ. Thời gian nghỉ mặc định chọn bằng hàng `FilterChip` **60s / 90s / 120s** ngay trên màn hình và được lưu bằng **DataStore** (`defaultRestSeconds`). Bộ đếm chạy bằng Coroutine trong `viewModelScope` (`delay(1000L)`, tính theo mốc thời gian kết thúc) để không bị reset khi xoay màn hình.
- Nút **"Hoàn thành buổi tập"**: Kiểm tra hợp lệ (có ít nhất 1 hiệp đã tick hoàn thành và có số reps > 0; ô Kg trống được tính 0 kg cho bài bodyweight), chỉ lưu các hiệp đã hoàn thành, tính tổng Volume bằng hàm mở rộng `calculateSessionVolume()`, lưu vào cơ sở dữ liệu local thông qua `WorkoutRepository` (tiêu đề mặc định `Buổi tập dd/MM/yyyy`; buổi tập từ Preset dùng tên Preset — làm ở `INT-01`), sau đó làm trống màn ghi chép và chuyển sang màn Lịch sử.

### 3.4. Lịch sử tập luyện (`Workout History`)
- Danh sách các buổi tập đã lưu sắp xếp từ mới đến cũ (`LazyColumn`).
- Mỗi thẻ buổi tập tóm tắt: Tên buổi tập (VD: *Push Day*), ngày giờ, thời lượng tập, số bài tập và tổng Volume (kg).
- **Màn con — Chi tiết buổi tập cũ:** Xem lại từng bài và từng set đã nâng, xóa buổi tập nếu nhập nhầm, và nút **"Chia sẻ kết quả"** dùng **Implicit Intent (`Intent.ACTION_SEND`)** xuất đoạn text tóm tắt buổi tập sang Messenger/Zalo/Notes.

---

## 4. Kiến trúc kỹ thuật đề xuất

Áp dụng đúng mô hình **UI Layer + Data Layer + Manual Dependency Injection** trong `Lesson 7` và `Lesson 8`:

```mermaid
flowchart TD
    subgraph UI["UI Layer (Jetpack Compose)"]
        Screens["Composables (Home, Catalog, Logger, History)"]
        VM["ViewModels (HomeVM, CatalogVM, ActiveWorkoutVM, HistoryVM)"]
        State["Immutable UiState (StateFlow)"]
        Screens -->|"User Events (onAddSet, onFilter...)"| VM
        VM -->|"Emits copy()"| State
        State -->|"CollectAsState"| Screens
    end

    subgraph Data["Data Layer (AppContainer DI)"]
        ExRepo["ExerciseRepository"]
        WorkRepo["WorkoutRepository"]
        Api["Retrofit ExerciseApiService (Moshi)"]
        Db["Room Database (WorkoutDao)"]
        ExRepo --> Api
        WorkRepo --> Db
    end

    VM --> ExRepo
    VM --> WorkRepo
```

### Cấu trúc dữ liệu tối giản (Chỉ cần 3 model chính)
1. **`Exercise`** *(từ API)*: `id`, `name`, `muscleGroup`, `equipment`, `imageUrl`, `instructions`.
2. **`WorkoutSession`** *(Room Entity)*: `sessionId`, `title`, `startTimeMillis`, `durationSeconds`, `totalVolumeKg`.
3. **`WorkoutSet`** *(Room Entity, khóa ngoại tới `sessionId`)*: `setId`, `sessionId`, `exerciseId`, `exerciseName`, `setNumber`, `weightKg`, `reps`, `isCompleted`.

---

## 5. Giới hạn phạm vi (Scope Boundaries) — Rất quan trọng!

Với quỹ thời gian **2 tuần**, ranh giới dưới đây giúp bạn không bị sa lầy vào các tính năng phụ tốn thời gian nhưng ít điểm kỹ thuật:

> [!WARNING]
> Tuyệt đối giữ vững danh sách **KHÔNG LÀM (Out-of-Scope)** bên dưới cho đến khi toàn bộ phần MVP đã chạy mượt và có đủ Unit/UI Test.

### Nên làm (In-Scope — Đủ đạt điểm tối đa về mặt kỹ thuật)
- **MVP 4 luồng chính** nêu ở Mục 3.
- **Adaptive Layout cơ bản:** Dùng `WindowWidthSizeClass` để chuyển `NavigationBar` (điện thoại dọc) sang `NavigationRail` + `LazyVerticalGrid` 2 cột (khi xoay ngang hoặc chạy trên máy tính bảng ảo).
- **Kiểm thử tự động (Automated Tests - Lesson 5):**
  - 3 Unit Tests cho logic tính toán (`calculateSessionVolume`, `estimateOneRepMax`, lọc bài tập theo từ khóa + nhóm cơ).
  - 2 Compose UI Tests (kiểm tra thêm hiệp mới làm tăng số dòng set; kiểm tra tick hoàn thành hiệp kích hoạt Rest Timer).

### Chỉ làm thêm nếu còn dư 2–3 ngày cuối (Nice-to-Have)
- Hiển thị kỷ lục cá nhân (**PR - Personal Record**: mức tạ nặng nhất từng nâng của một bài tập).
- Cho phép người dùng tự tạo và lưu thêm *Routine mẫu* của riêng họ.
- Chuyển đổi giao diện Sáng / Tối (Material 3 Dynamic Color / Dark Theme).

### Tuyệt đối giới hạn / Cắt bỏ (Out-of-Scope)
1. **Không tự xây Backend riêng & Không làm Đăng nhập / Đăng ký / Đồng bộ đám mây (Firebase Auth, JWT, Node/Spring server):** Việc dựng auth + server dễ ngốn mất 4–5 ngày và phát sinh lỗi mạng khi demo, trong khi môn học chỉ chấm phía Android client và việc gọi REST API bằng Retrofit (đã được đáp ứng hoàn toàn bởi Public Exercise API).
2. **Không làm tính năng Mạng xã hội:** Không bảng tin (feed), không bình luận, kết bạn hay bảng xếp hạng người dùng.
3. **Không làm Theo dõi dinh dưỡng / Đếm Calo / Nước uống:** Giữ ứng dụng thuần túy là *Gym Workout Tracker* để database gọn nhẹ.
4. **Không tích hợp phần cứng ngoài / Cảm biến phức tạp:** Không kết nối đồng hồ thông minh (WearOS), Health Connect, GPS chạy bộ hay AI Camera đếm rep.
5. **Không tự stream Video hoặc dựng mô hình cơ bắp 3D:** Chỉ dùng ảnh tĩnh/GIF qua `Coil` và chuyển hướng xem video sang YouTube bằng `Implicit Intent`.

---

## 6. Kế hoạch triển khai trong 14 ngày

| Giai đoạn | Thời gian | Công việc cần hoàn thành |
| :--- | :--- | :--- |
| **GĐ 1: Khung dự án & Data Layer** | **Ngày 1 – 3** | Tạo project Compose Material 3; cấu hình Gradle (Navigation, ViewModel, Retrofit, Moshi, Coil, Room). Viết `ExerciseApiService`, `Room` entities/DAO, `Repository` và `AppContainer`. |
| **GĐ 2: Thư viện bài tập & Điều hướng** | **Ngày 4 – 6** | Dựng khung `NavHost` + Adaptive Navigation (`WindowSizeClass`). Hoàn thiện màn **Thư viện bài tập** (tìm kiếm, lọc nhóm cơ, ảnh `AsyncImage`, trạng thái Loading/Error) và màn **Chi tiết bài tập** + Intent mở YouTube. |
| **GĐ 3: Ghi chép buổi tập (Core)** | **Ngày 7 – 10** | Xây dựng `ActiveWorkoutViewModel` + màn **Ghi chép buổi tập** (thêm bài, thêm/sửa/xóa set, Rest Timer bằng Coroutine) và lưu xuống Room. Hoàn thiện màn **Trang chủ** (Preset Routines + thống kê) & **Lịch sử** + Intent chia sẻ. |
| **GĐ 4: Kiểm thử, Làm đẹp & Demo** | **Ngày 11 – 14** | Thiết kế **Adaptive App Icon**, rà soát lỗi xoay màn hình/trạng thái rỗng (Empty State), viết **Unit Tests & Compose UI Tests**, chuẩn bị dữ liệu mẫu và slide báo cáo. |
