# Code Review - Course Registration App

## 1. Kiến trúc và luồng chạy chính

- **Entry point và UI:** `MainActivity` khởi động bằng `setContent { RegistrationApp() }`. Ứng dụng hiện dùng Jetpack Compose; `activity_main.xml` không được nạp vì Activity không gọi `setContentView`. `RegistrationApp` đồng thời giữ state, điều hướng tab, hiển thị dialog và dựng toàn bộ UI.
- **State và luồng đăng ký:** `RegistrationApp` tạo `RegistrationValidator` và `FirestoreCourseRepository`, tạo hai user demo (`STUDENT`, `ADMIN`) và lưu vai trò đang chọn. Khi mở app, `DisposableEffect` seed dữ liệu nếu collection rỗng, rồi lắng nghe `sections` và `registrations` từ Firestore. Người dùng chọn môn → `RegistrationValidator.validateAndRegister(...)` kiểm tra quyền, đợt đăng ký, trùng môn, sĩ số, tín chỉ và trùng lịch → nếu hợp lệ thì repository chạy transaction ghi registration và tăng `enrolled`.
- **RBAC:** `RbacService` ánh xạ `Role` sang permission. `RegistrationValidator` dùng RBAC để chặn admin đăng ký, chặn sinh viên truy cập dữ liệu của sinh viên khác, và kiểm tra quyền đóng/mở đợt hoặc quản lý môn.
- **Domain model:** `CourseSection`, `TimeSlot`, `User`, `Role`, `Permission`, `RegisterResult` và `RegisterError` mô tả dữ liệu và kết quả nghiệp vụ. Các model chủ yếu là POJO có getter/setter, không chứa logic Android.
- **Repository:** `FirestoreCourseRepository` chịu trách nhiệm seed, listen, thêm/xóa lớp và thực hiện register/cancel bằng Firestore transaction. Repository chuyển dữ liệu Firestore sang `CourseSection` và gom lỗi thành thông báo người dùng.
- **Các màn hình Compose:** `Header`, `RegistrationScreen`, `MyCoursesScreen`, `AdminDashboard`, `AdminSectionsScreen` và các card/field là các composable riêng. Tuy nhiên chúng đang nhận state và callback trực tiếp từ `RegistrationApp`, chưa có ViewModel hoặc UseCase tách riêng.
- **Theme và tài nguyên:** `ui/theme` cung cấp color scheme/typography, nhưng `RegistrationApp` tự tạo `lightColorScheme` nên theme chung chưa thực sự được dùng. Các XML trong `res` cung cấp manifest, icon, màu, theme và backup rules; các file WebP là icon launcher nhiều độ phân giải.

## 2. 3 điểm làm tốt trong code hiện tại

1. **Tách lớp nghiệp vụ khỏi UI:** `RegistrationValidator` chứa các quy tắc đăng ký/hủy, lọc môn và toggle period, có thể gọi độc lập không cần Activity. Đây là nền tốt để tái sử dụng và kiểm thử logic.
2. **RBAC được diễn đạt rõ ràng:** `Permission`, `Role` và `RbacService` tách quyền theo vai trò; validator kiểm tra cả permission lẫn quyền truy cập dữ liệu của sinh viên. Các trường hợp “admin đăng ký” và “đăng ký hộ người khác” có test cụ thể.
3. **Có test unit tập trung vào nghiệp vụ:** `RegistrationValidatorTest` kiểm tra đăng nhập, RBAC, period, sĩ số, trùng lịch, giới hạn tín chỉ, filter và hủy đăng ký. Các test dùng assertion rõ ràng, có test phản chứng cho quyền bị từ chối và kiểm tra state không bị thay đổi sau lỗi.

## 3. 3 nhược điểm / rủi ro kỹ thuật và cách khắc phục

1. **RBAC hiện chỉ tồn tại ở client và dùng user demo, nên không phải bảo mật thật.**
   - `currentUser` được chọn bằng dialog và role nằm trong object local; attacker có thể sửa app hoặc gọi Firestore trực tiếp. Repository không có Firebase Authentication/Firestore Rules trong dự án.
   - **Khắc phục:** dùng Firebase Auth, lưu role bằng custom claims hoặc document server-controlled, và viết Firestore Security Rules kiểm tra `request.auth.uid`, role và ownership. Các kiểm tra client chỉ giữ vai trò UX, không phải trust boundary.

2. **`MainActivity.kt` đang gom state, orchestration, repository call và UI trong một file lớn; state local không đồng bộ đa thiết bị.**
   - `RegistrationApp` quản lý mọi state; `periodOpen` chỉ nằm trong memory nên reset khi reopen và không được Firestore sync. Các listener cũng dùng `sections`/`student` trong closure, có thể gặp race khi registration listener chạy trước sections listener.
   - **Khắc phục:** đưa state và tác vụ sang `ViewModel`/`StateFlow`, tách repository interface và UseCase; lưu period trong document Firestore hoặc backend; dùng `collect`/`combine` có lifecycle safety và test state hoá. Có thể chuyển `RegistrationApp` thành shell UI nhỏ.

3. **Transaction và data model chưa bảo đảm tính toàn vẹn dữ liệu khi chạy thật.**
   - Register transaction chỉ tăng `enrolled`, không kiểm tra `capacity`; cancel chỉ giảm; validator tính tín chỉ bằng `registered.size * 3`, giả định mọi môn đều 3 tín chỉ. Model `CourseSection` không có `credits`, còn `read(...)` ép kiểu dữ liệu Firestore mà không validate null/schema.
   - **Khắc phục:** trong transaction kiểm tra `enrolled < capacity`, kiểm tra registration chưa tồn tại và dùng `credits` thực trong document/model; tính tổng tín chỉ theo từng môn. Validate Firestore schema và trả lỗi rõ ràng nếu dữ liệu hỏng. Bổ sung test repository/integration, concurrency và UI, đặc biệt test 2 người đăng ký cùng lúc và listener race.
