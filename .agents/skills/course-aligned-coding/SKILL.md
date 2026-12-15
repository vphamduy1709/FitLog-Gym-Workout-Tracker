---
name: course-aligned-coding
description: >-
  Use this skill whenever writing, editing, refactoring, reviewing, or designing
  any Kotlin or Jetpack Compose code in the FitLog (IT4785 / IT4785E) repository.
  Enforces simple, readable, slide-aligned code based strictly on Lessons 1-9
  so a student who studied the course slides can easily read and explain every
  line during project defense; only allows outside/advanced techniques when a
  feature strictly requires them.
---

# Course-Aligned Coding Guide (FitLog — Lesson 1–9)

Khi viết, sửa, hoặc refactor code trong dự án **FitLog**, mục tiêu quan trọng ngang với việc chạy đúng là **code phải rõ ràng, thẳng thắn, bám sát kiến thức 9 bài giảng của môn Mobile Programming (IT4785 / IT4785E)** để người chỉ học từ slide vẫn đọc hiểu và tự tin giải thích được khi bảo vệ đồ án.

## 1. Nguyên tắc vàng

1. **Ưu tiên kiến thức trong slide Lesson 1–9 trước tiên.** Luôn chọn cách giải quyết chuẩn, phổ biến nhất trong bài giảng thay vì kỹ thuật nâng cao hay pattern "production enterprise".
2. **Viết code dễ đọc hơn là viết code "ngắn cho ngầu".** Ưu tiên tách biến trung gian có tên rõ nghĩa, luồng xử lý từ trên xuống dưới, hạn chế nhảy qua nhiều tầng trung gian.
3. **Chỉ dùng kỹ thuật ngoài slide khi tính năng thực sự bắt buộc.** Nếu không thể triển khai đúng yêu cầu bằng kiến thức trong slide:
   - Chọn giải pháp ngoài slide **đơn giản nhất có thể**.
   - Thêm comment ngắn gọn bằng ngôn ngữ dễ hiểu ngay tại chỗ dùng (giải thích *vì sao cần dùng* và *nó làm gì*).
   - Chủ động ghi chú rõ trong câu trả lời cho người dùng phần nào nằm ngoài slide để họ nắm được trước khi bảo vệ.
4. **Ưu tiên skill này hơn các skill tối ưu nâng cao.** Thư mục `.agents/skills/` của repo có sẵn nhiều skill Android/Compose chuyên sâu (performance tuning, R8, stability, custom modifiers...). **Không** áp dụng các kỹ thuật tối ưu sớm từ các skill đó vào code tính năng thông thường, trừ khi người dùng chủ động yêu cầu tối ưu hiệu năng hoặc fix lỗi cụ thể.

---

## 2. Phạm vi kiến thức chuẩn ưu tiên sử dụng (Lesson 1–9)

Bám sát đúng bảng ánh xạ trong `gym_tracker_project_spec.md` và các thư viện đã khai báo sẵn trong `gradle/libs.versions.toml`:

| Bài giảng | Kỹ thuật nên dùng |
| :--- | :--- |
| **Lesson 1–3** *(Kotlin cơ bản, Hàm, OOP)* | `val`/`var`, null safety (`?.`, `?:`), `when`, `data class`, `enum class`, `sealed interface`/`sealed class`, `object`, extension functions, lambda và các hàm collection phổ biến (`filter`, `map`, `sumOf`, `count`, `groupBy`, `sortedByDescending`, `flatMap`). |
| **Lesson 4** *(Compose cơ bản & Accessibility)* | `Column`, `Row`, `Box`, `Spacer`, `Modifier`, `@Preview`, `res/`, nút/checkbox có vùng chạm tối thiểu `48.dp`, `contentDescription`, `semantics`. |
| **Lesson 5** *(UI Controls, State Hoisting & Test)* | `TextField`/`OutlinedTextField`, `Button`, `Checkbox`, `FilterChip`, `KeyboardOptions`, `remember`, `mutableStateOf`, **State Hoisting** (tách `XxxScreen` có ViewModel và `XxxContent` stateless), Unit Test JUnit4 & Compose UI Test theo mô hình **AAA (Arrange–Act–Assert)**. |
| **Lesson 6** *(Danh sách & Material 3)* | `LazyColumn`, `LazyRow`, `LazyVerticalGrid`, `Card`/`ElevatedCard`, `Scaffold`, Material 3 Theme (`MaterialTheme.colorScheme`, `typography`), Vector Drawable & Adaptive Icon. |
| **Lesson 7** *(Navigation, MVVM & Adaptive UI)* | `ViewModel`, `StateFlow` + immutable `UiState` (cập nhật bằng `.copy()`), Unidirectional Data Flow (UDF), `NavHost` / `NavController`, Implicit `Intent` (`ACTION_VIEW`, `ACTION_SEND`), `WindowWidthSizeClass` (`NavigationBar` ↔ `NavigationRail`). |
| **Lesson 8** *(Coroutines, Internet & DI)* | `viewModelScope.launch`, `delay`, `LaunchedEffect`, `Retrofit` + `Moshi`, `Coil` (`AsyncImage`), Repository pattern + Manual DI (`AppContainer` + `ViewModelProvider.Factory` dùng `viewModelFactory { initializer { ... } }`), `try/catch` xử lý `IOException`. |
| **Lesson 9** *(Room, Flow & DataStore)* | `Flow` (`map`, `combine`, `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)`), `collectAsStateWithLifecycle()` / `collectAsState()`, Room (`@Entity`, `@Dao`, `@Database`, `@Transaction`, Singleton `@Volatile` + `synchronized`), Preferences `DataStore`. |

---

## 3. Những thứ CẦN TRÁNH (trừ khi tính năng bắt buộc)

### 3.1. Không tự thêm thư viện hoặc kiến trúc ngoài khóa học
- **Không** thêm Hilt / Dagger / Koin → dùng Manual DI trong `AppContainer.kt`.
- **Không** thêm tầng `UseCase` / `Interactor` / `DomainMapper` dư thừa khi ViewModel có thể gọi thẳng `Repository` hoặc 1 hàm helper đơn giản.
- **Không** tự thêm thư viện mới vào `gradle/libs.versions.toml` nếu chưa có lý do bắt buộc và chưa hỏi người dùng.

### 3.2. Không viết Kotlin quá phức tạp / "ảo thuật"
- **Tránh** lồng nhiều scope functions (`let`, `also`, `run`, `apply`, `takeIf`, `takeUnless`) chồng lên nhau nhiều tầng.
  - *Nên:* dùng `if (x != null)` hoặc tách ra biến `val` rõ tên.
- **Tránh** chuỗi toán tử collection dài 5–6 bước khó theo dõi (`asSequence().mapNotNull { ... }.groupBy { ... }.entries.flatMap { ... }`).
  - *Nên:* tách thành 2–3 biến trung gian có tên mô tả rõ bước đang làm gì.
- **Tránh** generic phức tạp (`reified`, variance `in`/`out`, custom DSL builder, `operator fun`, `infix`, custom property delegation `by`) khi một hàm bình thường giải quyết gọn hơn.

### 3.3. Không dùng Concurrency / Flow nâng cao khi chưa cần thiết
- **Tránh** `Channel`, `SharedFlow` cấu hình phức tạp (`replay`, `extraBufferCapacity`), `Mutex`, `AtomicReference`, `flatMapLatest`, `debounce`, `callbackFlow` nếu bài toán giải được bằng `StateFlow`, `MutableStateFlow.update { it.copy(...) }`, `Flow.map`, `Flow.combine`, `stateIn`, và `viewModelScope.launch`.
- Với sự kiện một lần như điều hướng sau khi lưu, ưu tiên dùng **state flag trong `UiState` + `LaunchedEffect` + hàm `onXxxHandled()`** (giống pattern `savedSessionId` đang có trong `ActiveWorkoutViewModel.kt`) thay vì `Channel`.

### 3.4. Không tối ưu Compose sớm (Premature Optimization)
- **Tránh** tự ý dùng `Modifier.Node`, `SubcomposeLayout`, `Layout { measurables, constraints -> ... }`, `graphicsLayer { ... }`, `drawWithCache`, `@Immutable`/`@Stable`, `derivedStateOf`, `ImmutableList` cho các màn hình CRUD/danh sách nhỏ thông thường.
- Chỉ dùng các API chuẩn của Material 3 và Compose layout (`Column`, `Row`, `Box`, `LazyColumn`, `LazyVerticalGrid`, `Card`, `Button`...).

### 3.5. Không chia nhỏ file / component quá vụn
- Chỉ tách composable con hoặc file riêng khi component đó được tái sử dụng hoặc file bắt đầu dài khó đọc.
- Tránh tách một hàm 5–10 dòng sang một file riêng chỉ để "đẹp kiến trúc" nhưng khiến người đọc phải mở nhiều file mới hiểu luồng.

---

## 4. Quy trình tự kiểm tra trước khi hoàn thành code

Trước khi trả lời người dùng sau khi viết/sửa code, tự rà 4 điểm sau:

1. **Bài test "người chỉ đọc slide":** Nếu giảng viên chỉ vào bất kỳ dòng code nào vừa viết, sinh viên chỉ học Lesson 1–9 có giải thích được trong 1–2 câu không? Nếu không, hãy viết lại đơn giản hơn.
2. **Độ phẳng của luồng chạy:** Có tầng trung gian, helper, hay cú pháp nâng cao nào có thể bỏ đi để code ngắn gọn và dễ theo dõi hơn không?
3. **Đồng bộ với repo:** Có bám đúng ranh giới package trong `tasks.md` và tái sử dụng các model/helper đã có sẵn trong dự án không?
4. **Minh bạch phần ngoài slide (nếu có):** Nếu buộc phải dùng API hoặc kỹ thuật nằm ngoài Lesson 1–9 (ví dụ `Calendar`/`TimeZone` để tính đầu tuần, `URLEncoder` cho route), đã viết comment ngắn trong code và liệt kê rõ cho người dùng trong câu trả lời cuối chưa?
