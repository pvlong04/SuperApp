# 📋 Quy Tắc Bắt Buộc Trước Khi Push Code Lên Git

> **Mục đích**: Đảm bảo chất lượng code, tránh lỗi production và giữ lịch sử Git sạch sẽ.  
> **Áp dụng cho**: Tất cả thành viên trong team phát triển SuperApp.  
> **Cập nhật lần cuối**: 31/05/2026

---

## 1. ✅ Kiểm Tra Code Compile Thành Công

Trước khi push, **bắt buộc** phải đảm bảo project build thành công **không có lỗi**.

```bash
# Maven
mvn clean compile

# Hoặc nếu dùng wrapper
./mvnw clean compile
```

> [!CAUTION]
> **Tuyệt đối không push code khi build bị lỗi.** Điều này sẽ block toàn bộ pipeline CI/CD và ảnh hưởng đến các thành viên khác.

---

## 2. ✅ Chạy Toàn Bộ Unit Tests

```bash
mvn test
```

- Tất cả test cases phải **PASS 100%**.
- Nếu có test fail, phải fix trước khi push.
- Không được skip test bằng `-DskipTests` khi push code chính thức.

> [!WARNING]
> Nếu bạn thay đổi logic business, hãy kiểm tra lại các test liên quan và **bổ sung test mới** nếu cần.

---

## 3. ✅ Review Danh Sách File Thay Đổi

Kiểm tra kỹ những file sẽ được commit:

```bash
git status
git diff --stat
```

**Checklist:**
- [ ] Không có file thừa (log files, `.class`, `.DS_Store`, file IDE config cá nhân).
- [ ] Không có file chứa **thông tin nhạy cảm** (password, API key, secret token).
- [ ] `.gitignore` đã được cấu hình đúng.
- [ ] Không commit file `application-local.properties` hoặc các config môi trường local.

> [!CAUTION]
> **Không bao giờ commit các thông tin bí mật** như database password, JWT secret, API keys vào repository. Sử dụng biến môi trường hoặc vault.

---

## 4. ✅ Kiểm Tra Code Quality

### 4.1. Không có code thừa
- Xóa các `import` không sử dụng.
- Xóa các biến, method, class không còn dùng.
- Xóa các block code đã bị comment out (nếu không cần thiết).

### 4.2. Tuân thủ coding convention
- Đặt tên biến, method, class theo **Java Naming Convention**.
- Sử dụng **camelCase** cho biến và method.
- Sử dụng **PascalCase** cho class và interface.
- Sử dụng **UPPER_SNAKE_CASE** cho hằng số.

### 4.3. Không có hardcode
- Không hardcode URL, port, credentials.
- Sử dụng `application.properties` / `application.yml` hoặc biến môi trường.

### 4.4. Logging đúng cách
- Sử dụng `Slf4j` (`@Slf4j` Lombok) thay vì `System.out.println`.
- Không log thông tin nhạy cảm (password, token, PII).

---

## 5. ✅ Viết Commit Message Đúng Chuẩn

Tuân theo **Conventional Commits**:

```
<type>(<scope>): <mô tả ngắn gọn>

[body - giải thích chi tiết nếu cần]

[footer - tham chiếu issue/ticket nếu có]
```

### Các loại `type` phổ biến:

| Type       | Mô tả                                      |
|------------|---------------------------------------------|
| `feat`     | Thêm tính năng mới                         |
| `fix`      | Sửa lỗi                                    |
| `refactor` | Tái cấu trúc code (không thay đổi logic)   |
| `docs`     | Thay đổi documentation                     |
| `test`     | Thêm hoặc sửa test                         |
| `chore`    | Công việc bảo trì (update dependencies,...) |
| `style`    | Format code, thêm dấu chấm phẩy,...        |
| `perf`     | Cải thiện hiệu năng                        |
| `ci`       | Thay đổi CI/CD pipeline                    |

### Ví dụ:

```
feat(order): thêm chức năng tính phí vận chuyển theo khu vực

- Hỗ trợ tính phí theo 3 vùng: Bắc, Trung, Nam
- Tích hợp với module Shipping để lấy bảng giá

Refs: #SA-1234
```

> [!IMPORTANT]
> - Commit message phải viết **rõ ràng, có nghĩa**.
> - **Không** dùng message như: `fix bug`, `update`, `abc`, `test`, `asdf`.
> - Mỗi commit nên tập trung vào **một thay đổi logic duy nhất**.

---

## 6. ✅ Pull Code Mới Nhất Trước Khi Push

```bash
# Cách khuyến nghị: dùng rebase để giữ history sạch
git pull --rebase origin <branch>

# Giải quyết conflict nếu có
git rebase --continue
```

> [!WARNING]
> **Không dùng `git push --force`** trên các branch chia sẻ (`main`, `develop`, `staging`) trừ khi được sự đồng ý của Tech Lead.

---

## 7. ✅ Kiểm Tra Branch Đúng

```bash
git branch --show-current
```

**Quy tắc đặt tên branch:**

| Loại          | Format                        | Ví dụ                              |
|---------------|-------------------------------|-------------------------------------|
| Feature       | `feature/<module>/<mô-tả>`   | `feature/order/shipping-fee`       |
| Bugfix        | `fix/<module>/<mô-tả>`       | `fix/payment/duplicate-charge`     |
| Hotfix        | `hotfix/<mô-tả>`             | `hotfix/critical-auth-bypass`      |
| Release       | `release/v<version>`         | `release/v1.2.0`                   |
| Refactor      | `refactor/<module>/<mô-tả>`  | `refactor/user/clean-service`      |

> [!IMPORTANT]
> - **Không push trực tiếp vào `main` hoặc `develop`.**
> - Luôn tạo **Pull Request (PR)** và chờ review trước khi merge.

---

## 8. ✅ Kiểm Tra Bounded Context (SuperApp Specific)

Vì SuperApp sử dụng kiến trúc **Modular Monolith** với **Bounded Context**, cần đảm bảo:

- [ ] **Không import trực tiếp entity/repository** từ module khác.
- [ ] Giao tiếp cross-module thông qua **API interface** hoặc **Domain Event**.
- [ ] Sử dụng **ID reference** thay vì **JPA relationship** khi tham chiếu cross-module.
- [ ] Không tạo circular dependency giữa các module.

```java
// ❌ SAI - Import trực tiếp entity từ module khác
import org.example.supperapp.module.user.entity.User;

// ✅ ĐÚNG - Sử dụng ID reference
private Long userId; // Tham chiếu đến User ở module khác bằng ID
```

> [!NOTE]
> Tham khảo tài liệu kiến trúc hệ thống trong `docs/` để hiểu rõ ranh giới giữa các module.

---

## 9. ✅ Kiểm Tra Database Migration

Nếu có thay đổi liên quan đến database:

- [ ] Đã tạo file migration mới (Flyway/Liquibase) với **version đúng thứ tự**.
- [ ] Migration script đã được test trên database local.
- [ ] Không sửa đổi các migration file đã được chạy trên môi trường khác.
- [ ] Đảm bảo migration **backward compatible** (không xóa column đang được dùng).

```
# Format tên file Flyway
V{version}__{description}.sql

# Ví dụ
V20260531_001__add_shipping_zone_table.sql
```

---

## 10. ✅ Checklist Tổng Hợp Trước Khi Push

Sử dụng checklist bên dưới để tự kiểm tra trước mỗi lần push:

```markdown
### Pre-Push Checklist

- [ ] Code compile thành công (`mvn clean compile`)
- [ ] Tất cả unit tests pass (`mvn test`)
- [ ] Không có file nhạy cảm hoặc file thừa trong commit
- [ ] Đã xóa import/code/comment không sử dụng
- [ ] Không hardcode thông tin nhạy cảm
- [ ] Sử dụng Logger thay vì System.out.println
- [ ] Commit message đúng chuẩn Conventional Commits
- [ ] Đã pull rebase code mới nhất
- [ ] Đang ở đúng branch, tên branch đúng convention
- [ ] Không vi phạm Bounded Context (cross-module)
- [ ] Database migration (nếu có) đã được kiểm tra
- [ ] Đã tự review code của mình (self-review)
```

---

## 📎 Tham Khảo

| Tài liệu                      | Link                                                       |
|--------------------------------|-------------------------------------------------------------|
| Conventional Commits           | https://www.conventionalcommits.org/                       |
| Java Naming Convention         | https://www.oracle.com/java/technologies/javase/codeconventions-namingconventions.html |
| Git Best Practices             | https://git-scm.com/book/en/v2                             |
| Modular Monolith Architecture  | Tài liệu nội bộ `docs/`                                   |

---

> [!TIP]
> **Mẹo**: Có thể thiết lập **Git pre-commit hook** hoặc **pre-push hook** để tự động kiểm tra một số quy tắc trên. Ví dụ:
> ```bash
> # .git/hooks/pre-push
> #!/bin/sh
> echo "Running tests before push..."
> mvn test
> if [ $? -ne 0 ]; then
>     echo "❌ Tests failed. Push aborted."
>     exit 1
> fi
> echo "✅ All tests passed. Pushing..."
> ```

---

*Tài liệu này là quy tắc bắt buộc. Mọi vi phạm sẽ được ghi nhận trong quá trình code review.*
