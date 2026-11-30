# IdentityHub — Feature và user story

Backlog để tự implement. Mỗi story là một lát cắt có thể code và test riêng.

Schema trong `src/main/resources/db/migration` là nguồn sự thật cho dữ liệu. Story dưới đây không thêm bảng mới, trừ chỗ ghi rõ là **ngoài schema hiện tại**.

Controller quản trị map tương đối với context path. `server.servlet.context-path` đang là `/api/v1`, nên `@RequestMapping("/users")` thành `GET /api/v1/users`. Protocol OAuth2/OIDC không được nằm dưới prefix đó. Xem US-0.1.

## Cách đọc một story

- **Xong khi** là điều kiện chấp nhận. Coi như checklist test.
- **Luật** là hành vi bắt buộc, kể cả khi client gửi khác.
- **Không làm** là phần cố ý để story sau.
- Mã lỗi là tên enum `ErrorCode`. HTTP status đi kèm response lỗi.

## Quyết định đã chốt

Những điểm này lệch với bản đề xuất API hoặc chưa có trong code. Làm theo đây, đừng mở lại trong từng story.

| Việc | Quyết định |
| --- | --- |
| Envelope quản trị | Success trả thẳng payload. Error chỉ có `errors`. `X-Correlation-Id` nằm ở header. Chi tiết ở mục dưới. |
| OAuth2 / OIDC | JSON protocol không dùng `ApiErrorResponse`. Lỗi JSON dùng `OAuthErrorResponse`. Chi tiết ở mục dưới. |
| Authorization Server tự động | Đã gỡ khỏi `build.gradle`. Không thêm lại. Protocol endpoint tự viết. US-0.3 chỉ bật `spring-boot-starter-security`. |
| `{clientId}` trên URL | Path là `oauth_clients.client_id` (chuỗi public). UUID `id` chỉ xuất hiện trong body. Chi tiết ở mục dưới. |
| Xóa user | Gán `deleted_at` và `status = DISABLED`. Constraint cấm xóa mềm khi status khác `DISABLED`. Không `DELETE` vật lý. |
| Xóa client | Gán `status = DISABLED` và `disabled_at`. Giữ `client_id`. Không xóa dòng. |
| Secret và token một lần | Password, client secret, refresh token, authorization code, email token, reset token chỉ lưu digest. TOTP secret và private key chỉ lưu ciphertext. |
| Ba loại access token | `USER`: có `user_id`, không có `actor_subject`. `CLIENT`: không user, không actor, `issued_via = CLIENT_CREDENTIALS`, không có refresh token. `DELEGATED`: có user và `actor_subject`, `issued_via = TOKEN_EXCHANGE`. |
| Quyền | Đọc từ role trong database lúc xử lý request. Bỏ qua role hoặc permission do client gửi. |
| Device flow | `grant_type` có trong check constraint nhưng chưa có bảng device code. Không implement, không quảng cáo trên discovery. |
| Multi-tenancy | Không có cột tenant. `context.tenantId` không được dùng để ra quyết định. |
| Impersonation | Không có API riêng. Ủy quyền duy nhất là token exchange: `act.sub` là client đang đổi token. |
| Login UI | Không làm trang HTML. Authorize redirect sang URL cấu hình, hoặc trả lỗi tương tác. Xem US-2.8. |

### Envelope quản trị

Success và error không dùng chung một vỏ.

Success `200` và `201`: body là đúng resource hoặc trang kết quả. Login trả thẳng `{ "tokenType", "accessToken", "expiresIn", "refreshToken", "refreshExpiresIn" }`. Danh sách trả thẳng `{ "content", "page", "size", "totalElements", "totalPages" }`. Không bọc `data`. Không thêm `success`, `correlationId`, `timestamp`.

`204`: không có body.

Error của `/api/v1/**`: chỉ `ApiErrorResponse`.

```json
{
  "errors": [
    { "code": "USER_NOT_FOUND", "field": null, "message": "User does not exist" }
  ]
}
```

Validation có nhiều phần tử và có `field`. Lỗi nghiệp vụ có một phần tử, `field` là null. Không đưa `correlationId`, `timestamp`, `path` vào body.

Mọi response, kể cả success, `204` và OAuth, đều có header `X-Correlation-Id`. `CorrelationFilter` đã gắn header này từ `CorrelationContext.HEADER`. Client và log dùng header đó để nối một request.

### OAuth2 / OIDC

Protocol endpoint không dùng `ApiErrorResponse` và không dùng `ErrorCode`.

Lỗi trả JSON dùng `oauth.response.OAuthErrorResponse`. Body chỉ có hai field, `snake_case`:

```json
{
  "error": "invalid_grant",
  "error_description": "Authorization code is invalid"
}
```

`error_description` bỏ khỏi JSON khi null. Mã và HTTP status nằm ở `OAuthErrorCode`:

| `error` | HTTP | Khi nào |
| --- | --- | --- |
| `invalid_request` | 400 | Thiếu field, PKCE sai chỗ, state thiếu, hai cách gửi client lệch nhau |
| `invalid_client` | 401 | Client không xác thực được, hoặc client disabled |
| `invalid_grant` | 400 | Code, refresh token, hoặc subject token không dùng được |
| `unauthorized_client` | 400 | Client không có grant này |
| `unsupported_grant_type` | 400 | `grant_type` lạ |
| `unsupported_response_type` | 400 | `response_type` khác `code`, khi không redirect được |
| `invalid_scope` | 400 | Scope không thuộc client hoặc không phải tập con của token cũ |
| `access_denied` | 403 | User từ chối consent, khi không redirect được |
| `invalid_token` | 401 | UserInfo nhận token không dùng được |
| `invalid_target` | 400 | Token exchange xin audience chưa đăng ký |

Gọi `OAuthErrorResponse.respond(code, description)` để status và body đi cùng nhau. Không trả `invalid_client` với HTTP 400.

Ba chỗ không dùng body này:

- Authorize khi `redirect_uri` đã khớp: `302` và đưa cùng mã `error` lên query của redirect URI, kèm `state`. Không trả JSON.
- Revoke theo RFC 7009: token không tồn tại vẫn `200` và body rỗng.
- Introspect khi token xấu: `200` và `{ "active": false }`. `401` chỉ khi chính client gọi introspect không xác thực được.

Success của từng endpoint là JSON phẳng của chính endpoint đó (`access_token`, discovery, userinfo, JWKS). Không có lớp bọc chung, vì mỗi RFC một dạng body. Chỉ lỗi JSON là dùng chung một type.

### `{clientId}` trên URL

`oauth_clients` có hai mã:

- `id`: UUID, khóa chính, dùng cho foreign key.
- `client_id`: chuỗi public, unique, chữ thường. Client OAuth gửi giá trị này trong `client_id=ecommerce-web`.

Mọi path quản trị dùng chuỗi public: `/api/v1/clients/{clientId}`, kể cả `/scopes`, `/redirect-uris`, `/audiences`, `/rotate-secret`. `{clientId}` ở đây là `ecommerce-web`, không phải UUID.

`GET /api/v1/clients/ecommerce-web` tìm theo cột `client_id`. Không thấy thì `404 CLIENT_NOT_FOUND`, kể cả khi chuỗi đó tình cờ là UUID `id` của một dòng khác.

Response vẫn có cả hai field: `id` và `clientId`. Service sau khi tìm được client thì dùng UUID cho các bảng con. Người gọi API không cần biết UUID để gọi tiếp.

### Mã lỗi quản trị

Giữ các mã đã có. Bổ sung khi tới story cần chúng.

| Code | HTTP |
| --- | --- |
| `VALIDATION_FAILED` | 400 |
| `INVALID_REQUEST` | 400 |
| `INVALID_CREDENTIALS` | 401 |
| `INVALID_TOKEN` | 401 |
| `TOKEN_EXPIRED` | 401 |
| `INVALID_REFRESH_TOKEN` | 401 |
| `UNAUTHORIZED` | 401 |
| `ACCESS_DENIED` | 403 |
| `EMAIL_NOT_VERIFIED` | 403 |
| `ACCOUNT_DISABLED` | 403 |
| `ACCOUNT_LOCKED` | 423 |
| `USER_NOT_FOUND` | 404 |
| `CLIENT_NOT_FOUND` | 404 |
| `ROLE_NOT_FOUND` | 404 |
| `PERMISSION_NOT_FOUND` | 404 |
| `SESSION_NOT_FOUND` | 404 |
| `EMAIL_ALREADY_EXISTS` | 409 |
| `USERNAME_ALREADY_EXISTS` | 409 |
| `ROLE_ALREADY_EXISTS` | 409 |
| `PERMISSION_ALREADY_EXISTS` | 409 |
| `CLIENT_ID_ALREADY_EXISTS` | 409 |
| `SYSTEM_ROLE_PROTECTED` | 409 |
| `PERMISSION_IN_USE` | 409 |
| `SCOPE_IN_USE` | 409 |
| `RATE_LIMIT_EXCEEDED` | 429 |
| `RESOURCE_NOT_FOUND` | 404 |
| `INTERNAL_SERVER_ERROR` | 500 |

OAuth không dùng bảng trên. Lỗi JSON dùng `OAuthErrorCode` và `OAuthErrorResponse`.

### Ma trận caller

`USER` và `ADMIN` là system role đã seed. `ADMIN` đang giữ mọi permission seed. User thường chỉ có role `USER`, không có permission quản trị. Service không phải role: đó là client token hoặc delegated token.

| Việc | Anonymous | User đã login | Permission | Client / delegated |
| --- | --- | --- | --- | --- |
| Register, login, verify email, forgot, reset | Có |  |  | Không |
| Refresh, logout bằng refresh token | Có, nếu token hợp lệ |  |  | Không qua `/api/v1/auth` |
| `/auth/me`, đổi mật khẩu, session của mình, MFA của mình |  | Có |  | Không |
| Đọc user |  |  | `user:read` | Không |
| Ghi user, đổi status, admin reset password |  |  | `user:write` | Không |
| Đọc role, đọc permission |  |  | `role:read`, `permission:read` | Không |
| Ghi role, gán role, gán permission |  |  | `role:write` | Không |
| Ghi permission |  |  | `permission:write` | Không |
| Đọc / ghi client |  |  | `client:read`, `client:write` | Không |
| Session người khác |  |  | `session:read`, `session:revoke` | Không |
| Audit |  |  | `audit:read` | Không |
| `/oauth2/token` | Theo grant |  |  | Client tự xác thực |
| Introspect, revoke |  |  |  | Confidential client |
| Token exchange |  |  |  | Client có grant và audience |

Self-service không đòi permission seed. Admin API đòi đúng permission, kể cả khi caller có role `ADMIN`. Role `ADMIN` chỉ là cách seed gom permission.

### Permission và scope đã seed

Permission: `user:read`, `user:write`, `client:read`, `client:write`, `role:read`, `role:write`, `permission:read`, `permission:write`, `audit:read`, `session:read`, `session:revoke`.

Role: `USER` (`a0000000-0000-4000-8000-000000000001`), `ADMIN` (`a0000000-0000-4000-8000-000000000002`). Trigger cấm xóa, đổi tên, hoặc bỏ cờ `system_role`.

Scope: `openid`, `profile`, `email`. Ba scope này không map sang permission.

---

## Milestone 0 — Nền để các API dùng chung

Làm hết milestone này trước register/login. Chưa có endpoint nghiệp vụ.

### US-0.1 Tách API quản trị và protocol

**Là** người gọi API  
**Tôi muốn** management nằm ở `/api/v1` và OAuth/OIDC nằm ở gốc domain  
**Để** client OAuth dùng đúng URL trong specification

**Luật**

- Management: `/api/v1/auth`, `/users`, `/clients`, `/roles`, `/permissions`, `/authorization`, `/sessions`, `/mfa`, `/audit-logs`.
- Protocol, không version: `/oauth2/authorize`, `/oauth2/token`, `/oauth2/revoke`, `/oauth2/introspect`, `/userinfo`, `/.well-known/openid-configuration`, `/.well-known/jwks.json`.
- Context path hiện tại làm mọi controller thành `/api/v1/...`. Protocol controller phải được đăng ký ngoài context path đó.

**Xong khi**

- [ ] Một request thử tới `GET /api/v1/users` vẫn vào `UserController`.
- [ ] Một controller protocol trả lời tại `GET /.well-known/jwks.json`, không phải `GET /api/v1/.well-known/jwks.json`.
- [ ] Cùng một rule cho `/oauth2/token` và `/userinfo`.

### US-0.2 Envelope, validation, exception handler

**Là** client management API  
**Tôi muốn** nhận đúng resource khi thành công, và chỉ nhận danh sách lỗi khi thất bại  
**Để** không phải bóc một lớp bọc chung

**Package:** `common`. `GlobalExceptionHandler` đang trống. `ApiErrorResponse` chỉ còn `errors`.

**Luật**

- Success `200`/`201`: body là payload. `204` không có body.
- Error: `ApiErrorResponse`. Validation thì mỗi field sai là một phần tử có `field`. Lỗi nghiệp vụ có một phần tử, `field` null.
- Không đưa `correlationId`, `timestamp`, `path` vào body. Header `X-Correlation-Id` đã có trên mọi response.
- Không trả stack trace.
- OAuth controller không trả `ApiErrorResponse`. Lỗi JSON của protocol dùng `OAuthErrorResponse`.

**Xong khi**

- [ ] Bean validation lỗi ra `VALIDATION_FAILED` và tên field.
- [ ] Exception nghiệp vụ map đúng bảng mã lỗi.
- [ ] Exception không bắt được ra `500` + `INTERNAL_SERVER_ERROR`, không lộ chi tiết nội bộ.
- [ ] Error body chỉ có `errors`. Response vẫn có header `X-Correlation-Id`.
- [ ] Test handler cho 400, 404, 409, 500.

### US-0.3 Security filter và ba loại token

**Là** hệ thống  
**Tôi muốn** mỗi request management biết caller là anonymous, user, hay bị từ chối  
**Để** story sau chỉ gắn permission, không tự parse JWT

**Luật**

- Bật Spring Security. Session HTTP của Security là stateless.
- Management API đọc `Authorization: Bearer`.
- Access token là JWT RS256. Validate `iss`, `aud`, `exp`, chữ ký, và `jti` còn trong `access_tokens` với `revoked_at` null.
- `token_kind = USER` mới gọi được API self-service. `CLIENT` và `DELEGATED` bị `403` trên `/api/v1/**` ở milestone này.
- Role trong JWT, nếu có, không được dùng để authorize. Load role từ `user_roles`.
- Anonymous chỉ vào đúng các path story sau liệt kê.
- CORS: origin lấy từ cấu hình. Không cho `*`. Không reflect origin lạ.

**Xong khi**

- [ ] Không có bearer trên route kín ra `401 UNAUTHORIZED`.
- [ ] JWT sai chữ ký, sai `iss`, sai `aud`, hết hạn, hoặc `jti` đã revoke ra `401`.
- [ ] Token `CLIENT` gọi `GET /api/v1/auth/me` ra `403`.
- [ ] CORS preflight từ origin không cấu hình bị từ chối.

**Không làm:** filter cho `/oauth2/**`. Client OAuth xác thực theo từng grant, từ US-2.7.

### US-0.4 Hash, mã hóa, và cấu hình

**Là** hệ thống  
**Tôi muốn** một chỗ hash password, digest token, và mã hóa secret  
**Để** story sau không tự chọn thuật toán

**Luật**

- Password: `BCryptPasswordEncoder` strength 12.
- Digest opaque (refresh token, authorization code, email token, reset token): SHA-256 hex. So sánh constant-time. Cột hash dài 128 nên hex 64 ký tự vừa.
- Private key và TOTP secret: mã hóa bằng key ứng dụng trước khi ghi `private_key_ciphertext` / `secret_ciphertext`.
- Cấu hình, tên có thể đổi nhưng phải có đủ ý: issuer, audience của token first-party, TTL access (`900`), TTL refresh (`604800`), số lần sai mật khẩu, thời gian khóa, TTL verify-email, TTL reset password, TTL authorization code, allowed CORS origins, URL login UI, URL consent UI.
- Log và audit `metadata` không chứa password, secret, authorization code, access token, refresh token, TOTP, private key.

**Xong khi**

- [ ] Unit test: cùng password thì match, token digest không bằng raw token, ciphertext không chứa plaintext.
- [ ] Test hoặc review log xác nhận một login giả không in các giá trị trên.

### US-0.5 Khóa ký và audit writer

**Là** hệ thống  
**Tôi muốn** ký được JWT và ghi audit mà không chờ API JWKS hay API audit  
**Để** login ở milestone 1 đã phát token thật

**Luật**

- Nếu chưa có dòng `signing_keys` status `ACTIVE`, bootstrap tạo một cặp RSA, `algorithm = RS256`, `kid` duy nhất. Chỉ một dòng `ACTIVE` (unique index).
- JWKS và rotate key là milestone 3. Milestone 0 chỉ cần ký.
- `AuditWriter` insert `audit_logs`. `actor_type`: `USER`, `CLIENT`, `ANONYMOUS`, `SYSTEM`. `result`: `SUCCESS` hoặc `FAILURE`.
- Update hoặc delete audit phải nổ ở database. Không viết API sửa/xóa.

**Xong khi**

- [ ] Ký và verify một JWT bằng key `ACTIVE`.
- [ ] Insert audit thành công. Update dòng đó thất bại vì trigger.

### US-0.6 Rate limit cho login và refresh

**Là** hệ thống  
**Tôi muốn** chặn dồn request vào login và refresh  
**Để** hai endpoint này không bị brute force thoải mái

**Luật**

- Áp vào `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, và từ milestone 2 cả `POST /oauth2/token`.
- Key login: IP + email đã chuẩn hóa. Key refresh: IP.
- Vượt ngưỡng: `429 RATE_LIMIT_EXCEEDED`.
- Implementation tại chỗ là in-memory. Interface để sau thay được.

**Xong khi**

- [ ] Vượt ngưỡng cấu hình thì request tiếp theo ra 429, request dưới ngưỡng vẫn đi vào use case.

### US-0.7 Admin đầu tiên

**Là** người vận hành local  
**Tôi muốn** có một user `ADMIN` khi database chưa có admin  
**Để** gọi được API quản trị

**Luật**

- Chỉ chạy khi chưa có user nào gắn role `ADMIN`.
- Bật bằng cấu hình local (email, username, password). Tắt thì không tạo.
- User tạo ra `ACTIVE`, `email_verified = true`, có role `ADMIN`.
- Không log password.

**Xong khi**

- [ ] Lần đầu có đúng một admin. Lần sau không tạo thêm và không đổi password admin cũ.

---

## Milestone 1 — Danh tính cơ bản

Thứ tự code: US-1.1 → 1.3 → 1.4 → 1.5 → 1.7 → 1.2 → 1.8 → 1.9 → 1.10 → 1.6, rồi user, permission, role.

Package: `authentication`, `user`, `authorization`.

Luật dùng chung cho user:

- Email và username unique theo `lower(...)` trong số dòng `deleted_at IS NULL`.
- Email lưu chữ thường.
- Password API không bao giờ xuất hiện trong response.
- User `deleted_at` khác null coi như không tồn tại với API đọc.

### US-1.1 Đăng ký

**Là** khách  
**Tôi muốn** tạo tài khoản bằng email, username, password  
**Để** xác minh email rồi mới đăng nhập

**API:** `POST /api/v1/auth/register`  
**Caller:** anonymous

**Request:** `email`, `username`, `password`.  
**Response `201`:** `id`, `email`, `username`, `status`, `createdAt`.

**Luật**

- Tạo user `PENDING_VERIFICATION`, `email_verified = false`.
- Gán role `USER`. `assigned_by` null.
- Password độ dài 8–72. Ngoài khoảng đó là `VALIDATION_FAILED`.
- Username độ dài 3–64, khớp `[A-Za-z0-9._-]+`.
- Email trùng account chưa xóa: `409 EMAIL_ALREADY_EXISTS`. Username trùng: `409 USERNAME_ALREADY_EXISTS`.
- Email đã thuộc user xóa mềm thì đăng ký lại được.
- Tạo `email_verification_tokens`: lưu hash, hạn dùng theo cấu hình, một token chưa dùng cho mỗi user.
- Raw token chỉ đi qua `NotificationPort`. Không trả trong body, không ghi audit metadata.
- Audit `REGISTER` / `USER`, success hoặc failure. Actor anonymous nếu chưa tạo được user.

**Xong khi**

- [ ] 201 đúng body, không có `password` hay `passwordHash`.
- [ ] DB có hash password, không có plaintext.
- [ ] Trùng email hoặc username ra 409 đúng mã.
- [ ] User xóa mềm không chặn email cũ.
- [ ] Có một verification token chưa `used_at`, và response không chứa raw token.

**Không làm:** phát access token lúc đăng ký. Gửi email thật. Có thể có adapter log chỉ khi profile local bật.

### US-1.2 Xác minh email

**API:** `POST /api/v1/auth/verify-email`  
**Caller:** anonymous  
**Request:** `token`

**Luật**

- Hash token rồi tìm dòng chưa `used_at`, chưa hết hạn.
- Thành công: `used_at` now, user `ACTIVE`, `email_verified = true`. `204`.
- Token sai, đã dùng, hoặc hết hạn: `400 INVALID_TOKEN`. Không nói token thuộc user nào.
- User đã `DISABLED` thì không kích hoạt lại.

**Xong khi**

- [ ] Token đúng đổi status và đánh dấu đã dùng.
- [ ] Gọi lần hai với cùng token thất bại.
- [ ] Token hết hạn thất bại và user vẫn `PENDING_VERIFICATION`.

### US-1.3 Đăng nhập

**API:** `POST /api/v1/auth/login`  
**Caller:** anonymous  
**Request:** `email`, `password`  
**Response `200`:** `tokenType`, `accessToken`, `expiresIn`, `refreshToken`, `refreshExpiresIn`

**Luật**

- Email không tồn tại, hoặc password sai: `401 INVALID_CREDENTIALS`. Cùng body, không phân biệt hai trường hợp.
- Password đúng rồi mới xét status:
  - `PENDING_VERIFICATION`: `403 EMAIL_NOT_VERIFIED`
  - `DISABLED` hoặc đã xóa mềm: `403 ACCOUNT_DISABLED`
  - `LOCKED` và `locked_until` còn tương lai: `423 ACCOUNT_LOCKED`
- Password sai trên user tồn tại: tăng `failed_login_attempts`. Tới ngưỡng thì `status = LOCKED` và set `locked_until`.
- `locked_until` đã qua: password đúng thì xóa khóa, set `ACTIVE`, reset counter. Password sai thì đếm lại từ 1.
- Thành công: reset counter, set `last_login_at`.
- Tạo `user_sessions` (device name từ User-Agent, IP, `expires_at` theo refresh TTL).
- Refresh token opaque, lưu hash. `family_id` mới, `parent` null, `oauth_client_id` null, `issued_via = PASSWORD`, `session_id` vừa tạo, `scope` null.
- Access token JWT. `jti` là `access_tokens.id`. `token_kind = USER`, `issued_via = PASSWORD`, `aud` là audience first-party, `sub` là user id, không `actor_subject`. Không lưu JWT.
- `expiresIn` và `refreshExpiresIn` là số giây.
- Set cookie session `HttpOnly`, `SameSite=Lax`, giá trị là session id. Cookie này chỉ phục vụ authorize ở milestone 2. API management vẫn dùng bearer.
- Audit `LOGIN` success/failure. Failure không ghi password.

**Xong khi**

- [ ] Login đúng của user `ACTIVE` trả đủ năm field token và tạo session, refresh, access row.
- [ ] Sai password và email không tồn tại cùng mã và cùng thông điệp.
- [ ] Đủ số lần sai thì account khóa; login trong thời gian khóa ra 423.
- [ ] User pending với password đúng ra 403, không nhận token.
- [ ] Response và log không chứa refresh token dạng hash, và không chứa password.

**Không làm:** nhánh MFA. US-4.6 sẽ chèn vào sau khi password đúng.

### US-1.4 Refresh token, rotation, phát hiện reuse

**API:** `POST /api/v1/auth/refresh`  
**Caller:** người giữ refresh token first-party (`oauth_client_id` null)  
**Request:** `refreshToken`  
**Response `200`:** cùng dạng login, token mới

**Luật**

- Hash token để tìm. Không log raw token.
- Không thấy, hết hạn, hoặc token thuộc OAuth client: `401 INVALID_REFRESH_TOKEN`.
- Token đã `revoked_at` hoặc đã có `replaced_by`: đây là reuse. Set `reuse_detected_at`, revoke mọi refresh cùng `family_id`, revoke session của family, revoke access token của family. Audit `REFRESH_REUSE`. Vẫn trả `401 INVALID_REFRESH_TOKEN`, không mô tả reuse cho client.
- Token còn dùng: trong một transaction, revoke token cũ, insert token mới cùng `family_id`, `parent` trỏ token cũ, `replaced_by` của token cũ trỏ token mới, `issued_via = REFRESH_TOKEN`. Phát access token mới `issued_via = REFRESH_TOKEN`.
- Cập nhật `last_accessed_at` của session.
- User không còn `ACTIVE` thì không phát token; revoke token hiện tại.

**Xong khi**

- [ ] Refresh thành công thì token cũ không dùng lại được.
- [ ] Dùng lại token đã rotate thì cả family và session chết, token mới nhất cũng chết.
- [ ] Refresh token của OAuth client bị từ chối ở endpoint này.

### US-1.5 Đăng xuất một phiên

**API:** `POST /api/v1/auth/logout`  
**Request:** `refreshToken`  
**Response:** `204`

**Luật**

- Revoke refresh token đó, revoke session gắn với nó, revoke access token gắn refresh token đó.
- Token không tồn tại hoặc đã revoke vẫn `204`.
- Không revoke các family khác.

**Xong khi**

- [ ] Sau logout, refresh đó ra 401 và access `jti` của phiên đó ra 401.
- [ ] Phiên khác của cùng user vẫn dùng được.

### US-1.6 Đăng xuất mọi phiên

**API:** `POST /api/v1/auth/logout-all`  
**Caller:** user bearer  
**Response:** `204`

**Luật**

- Revoke mọi refresh token, session, và access token của user đó.

**Xong khi**

- [ ] Mọi refresh token cũ của user đều 401.
- [ ] User khác không bị revoke.

### US-1.7 Hồ sơ hiện tại

**API:** `GET /api/v1/auth/me`  
**Caller:** user bearer  
**Response `200`:** `id`, `email`, `username`, `displayName`, `status`, `emailVerified`, `roles` (tên role), `createdAt`

**Luật**

- `sub` lấy từ token đã validate, không nhận user id từ query.
- Map cột `display_name` lên entity. Cột đã có trong `V1`, entity `User` chưa có field.
- Không trả password hash, failed attempts, `locked_until`.

**Xong khi**

- [ ] User thường và admin đều gọi được.
- [ ] Token client bị 403.
- [ ] `roles` khớp `user_roles`, không lấy từ body.

### US-1.8 Quên mật khẩu

**API:** `POST /api/v1/auth/forgot-password`  
**Caller:** anonymous  
**Request:** `email`  
**Response:** `204` trong mọi trường hợp email hợp lệ về format

**Luật**

- Email không tồn tại, user xóa mềm, user `DISABLED`, user chưa verify: vẫn `204`. Không tạo token.
- User được reset: hủy token reset đang mở (đánh `used_at` hoặc thay bằng token mới; unique index chỉ cho một token `used_at` null), tạo token hash mới.
- Raw token chỉ qua `NotificationPort`.
- Audit không ghi liệu email có tồn tại hay không theo cách client đọc được. Client chỉ thấy 204.

**Xong khi**

- [ ] Email có và không có đều 204, body rỗng, thời gian không cần đo nhưng response không có nhánh thông điệp khác nhau.
- [ ] Chỉ user hợp lệ mới có dòng token mới.

### US-1.9 Đặt lại mật khẩu

**API:** `POST /api/v1/auth/reset-password`  
**Caller:** anonymous  
**Request:** `token`, `newPassword`  
**Response:** `204`

**Luật**

- Token hash phải còn hạn và chưa dùng. Ngược lại `400 INVALID_TOKEN`.
- Đổi `password_hash`, set `password_changed_at`, đánh dấu token dùng.
- Revoke mọi refresh token, session, access token của user.
- Nếu user đang `LOCKED` vì sai mật khẩu, mở khóa và set `ACTIVE` khi user trước đó đã verify email. User `DISABLED` không được mở bằng reset token.

**Xong khi**

- [ ] Token đúng thì password cũ không login được, password mới login được.
- [ ] Mọi phiên cũ chết.
- [ ] Token dùng lại thất bại.

### US-1.10 Đổi mật khẩu

**API:** `POST /api/v1/auth/change-password`  
**Caller:** user bearer  
**Request:** `currentPassword`, `newPassword`  
**Response:** `204`

**Luật**

- Sai mật khẩu hiện tại: `401 INVALID_CREDENTIALS`.
- Mật khẩu mới trùng rule đăng ký.
- Giữ session của access token hiện tại. Revoke mọi session và refresh family khác. Phát refresh token mới cho phiên hiện tại và trả trong body cùng dạng login, vì token cũ của phiên này cũng nên chết sau khi đổi mật khẩu. Body `200` với bộ token mới của phiên hiện tại, không dùng 204.
- Set `password_changed_at`.

**Xong khi**

- [ ] Sai current password không đổi hash.
- [ ] Phiên hiện tại nhận token mới và dùng được.
- [ ] Phiên khác chết.

### US-1.11 Xem danh sách và chi tiết user

**API**

- `GET /api/v1/users?page&size&keyword&status`
- `GET /api/v1/users/{userId}`

**Caller:** `user:read`

**Luật**

- Mặc định loại `deleted_at` khác null.
- `keyword` tìm trên email và username, không phân biệt hoa thường.
- `status` lọc đúng enum `PENDING_VERIFICATION`, `ACTIVE`, `DISABLED`, `LOCKED`.
- `page` bắt đầu từ 0. `size` tối đa 100.
- List item: `id`, `email`, `username`, `displayName`, `status`, `roles`, `createdAt`.
- Chi tiết thêm `emailVerified`, `lastLoginAt`, `updatedAt`. Không có secret vật liệu.
- Không thấy hoặc đã xóa: `404 USER_NOT_FOUND`.

**Xong khi**

- [ ] User không có `user:read` ra 403.
- [ ] Body phân trang là đúng object `content`, `page`, `size`, `totalElements`, `totalPages`.
- [ ] User xóa mềm không xuất hiện và get-by-id ra 404.

### US-1.12 Tạo và sửa user

**API**

- `POST /api/v1/users` → `201`
- `PATCH /api/v1/users/{userId}` → `200`
- `PATCH /api/v1/users/{userId}/status` → `200`
- `POST /api/v1/users/{userId}/password/reset` → `204`

**Caller:** `user:write`

**Luật**

- Create nhận `email`, `username`, `password`, `displayName` optional, `status` optional. Mặc định `PENDING_VERIFICATION` nếu không gửi. Admin được gửi `ACTIVE` khi tạo hộ, khi đó `email_verified = true`.
- Create gán role `USER` trừ khi story gán role được gọi riêng sau đó.
- Patch chỉ `displayName`, `username`, `email`. Không patch password ở đây. Không patch role ở đây.
- Đổi email làm `email_verified = false` và `status = PENDING_VERIFICATION`, rồi tạo verification token.
- Status chỉ nhận `ACTIVE` hoặc `DISABLED`. `ACTIVE` chỉ từ user đã `email_verified` hoặc đang `LOCKED`. Không dùng endpoint này để giả lập verify email: từ `PENDING_VERIFICATION` sang `ACTIVE` bị `400 INVALID_REQUEST`.
- `LOCKED` do hệ thống đặt, admin mở bằng cách set `ACTIVE`.
- Admin reset password giống US-1.8: `204`, không trả token, gửi qua `NotificationPort`.
- Không sửa user đã xóa mềm.

**Xong khi**

- [ ] Create trùng email ra 409.
- [ ] Patch một field không xóa field khác.
- [ ] Disable rồi login password đúng ra `ACCOUNT_DISABLED`.
- [ ] Admin reset không có raw token trong response.

### US-1.13 Xóa mềm user

**API:** `DELETE /api/v1/users/{userId}`  
**Caller:** `user:write`  
**Response:** `204`

**Luật**

- Set `status = DISABLED` và `deleted_at`. Cả hai, vì constraint.
- Revoke refresh, session, access token của user.
- Không xóa audit. `actor_id` audit không có FK.
- Không cho admin tự xóa chính mình nếu đó là admin `ACTIVE` cuối cùng.

**Xong khi**

- [ ] Get và list không còn thấy user.
- [ ] Email cũ đăng ký lại được.
- [ ] Token cũ của user chết.
- [ ] Xóa admin cuối cùng ra 409.

### US-1.14 Gán role cho user

**API**

- `GET /api/v1/users/{userId}/roles` — `role:read`
- `PUT /api/v1/users/{userId}/roles` — `role:write`
- `DELETE /api/v1/users/{userId}/roles/{roleId}` — `role:write`

**Luật**

- PUT body `{ "roleIds": ["uuid"] }` thay toàn bộ `user_roles` của user trong một transaction. Gửi `[]` là gỡ hết.
- Role không tồn tại: `404 ROLE_NOT_FOUND`, không ghi một phần.
- `assigned_by` là user đang gọi.
- Sau PUT hoặc DELETE, user phải còn ít nhất một role. Gỡ hết bị `400`.
- Không gỡ role `ADMIN` của admin cuối cùng.
- GET trả `id`, `name`, `description`, `systemRole`.

**Xong khi**

- [ ] PUT hai role thì DB đúng hai dòng, role cũ không nằm trong list biến mất.
- [ ] PUT lặp lại cùng list cho cùng kết quả.
- [ ] Xóa role không gán cho user đó ra 404.
- [ ] Gỡ admin cuối cùng thất bại và dữ liệu không đổi.

### US-1.15 CRUD permission

**API:** `/api/v1/permissions`  
**Caller:** đọc `permission:read`, ghi `permission:write`

**Luật**

- Create body: `name`, `resource`, `action`, `description`. `201`.
- `name` unique không phân biệt hoa thường. `(resource, action)` unique.
- Trùng: `409 PERMISSION_ALREADY_EXISTS`.
- Patch được `description` và `name`. Không đổi `resource`/`action` sau khi tạo; muốn đổi thì tạo permission mới. Điều này giữ grant cũ không bị trỏ nhầm.
- Delete bị `409 PERMISSION_IN_USE` khi còn `role_permissions` hoặc `oauth_scope_permissions`. Đúng `ON DELETE RESTRICT`.
- List có phân trang và `keyword` trên name.

**Xong khi**

- [ ] Tạo `order:read` / resource `order` / action `read` thành công.
- [ ] Tạo lại cùng resource+action ra 409.
- [ ] Xóa permission đang gắn role ra 409 và dòng vẫn còn.
- [ ] Xóa permission không ai dùng thì hết.

### US-1.16 CRUD role và gán permission

**API:** `/api/v1/roles`  
**Caller:** đọc `role:read`, ghi `role:write`

**Luật**

- Create: `name`, `description`. `systemRole` luôn false khi tạo qua API. `201`.
- Name unique không phân biệt hoa thường.
- Patch `description`. Đổi `name` được với role thường. Role hệ thống: đổi tên hoặc xóa ra `409 SYSTEM_ROLE_PROTECTED`.
- `GET /{roleId}/permissions` liệt kê permission.
- `PUT /{roleId}/permissions` body `{ "permissionIds": [] }` thay toàn bộ trong một transaction.
- Delete role thường: được. `user_roles` của role đó bị cascade. Permission không bị xóa.
- Không delete role hệ thống.

**Xong khi**

- [ ] Tạo `ORDER_MANAGER`, gán hai permission, GET trả đúng hai.
- [ ] PUT danh sách mới thay sạch danh sách cũ.
- [ ] Delete `USER` hoặc `ADMIN` ra 409.
- [ ] Delete role thường thì user mất role đó, permission còn nguyên.

### US-1.17 Chặn admin API bằng permission

**Là** hệ thống  
**Tôi muốn** mỗi route milestone 1 gắn đúng permission ở ma trận  
**Để** user thường không gọi API quản trị

**Luật**

- Thiếu authentication: 401. Đủ authentication, thiếu permission: 403 `ACCESS_DENIED`.
- Tự gọi `/auth/me` không cần `user:read`.
- Kiểm tra sau khi đã biết `sub`, bằng query role-permission, không bằng claim client gửi.

**Xong khi**

- [ ] User role `USER` gọi `GET /api/v1/users` ra 403.
- [ ] Admin seed gọi được.
- [ ] Bỏ một permission khỏi role admin tùy biến thì route tương ứng thành 403.

---

## Milestone 2 — OAuth client và ba flow đầu

Mục tiêu thực hành: user login first-party, authorization code + PKCE, client credentials.

Thứ tự: client CRUD → xác thực client → authorize → token code → refresh OAuth → client credentials.

Package: `oauth`, `token`.

### US-2.1 Đăng ký client

**API:** `POST /api/v1/clients`  
**Caller:** `client:write`  
**Response:** `201`

**Request:** `clientName`, `clientType` (`PUBLIC` hoặc `CONFIDENTIAL`), `grantTypes`, `scopes`, `redirectUris`, `audiences` optional.

**Luật**

- Server sinh `client_id`: chữ thường, unique, ổn định. Không nhận `client_id` từ client quản trị để tránh chiếm tên.
- UUID `id` là khóa nội bộ, có trong response nhưng không dùng trên path.
- `PUBLIC`: `clientSecret` response là null, `client_secret_hash` null, `require_pkce = true`. Grant chỉ được `authorization_code` và `refresh_token`.
- `CONFIDENTIAL`: sinh secret, trả plaintext đúng một lần trong `clientSecret`, lưu hash. `require_pkce` mặc định true.
- `authorization_code` bắt buộc có ít nhất một redirect URI. `client_credentials` không được gắn cho public client.
- Mọi scope phải đã có trong `oauth_scopes`. Scope lạ: `400` và nêu tên scope.
- Redirect URI lưu nguyên văn. So khớp sau này là exact, phân biệt hoa thường và dấu `/` cuối.
- `audiences` ghi vào `oauth_client_audiences`. Token exchange milestone 4 cần bảng này. Client credentials cũng dùng làm `aud` được phép.
- Status `ACTIVE`.
- Audit `CLIENT_REGISTER`, không ghi secret.

**Xong khi**

- [ ] Public client không có secret trong response lẫn database.
- [ ] Confidential client thấy secret một lần. `GET` sau đó không còn secret, chỉ biết là đã có secret bằng cách không trả field này.
- [ ] Public + `client_credentials` ra 400.
- [ ] Authorization code không có redirect URI ra 400.
- [ ] Scope chưa tạo ra 400.

### US-2.2 Xem, sửa, vô hiệu client

**API**

- `GET /api/v1/clients?page&size&keyword&status` — `client:read`
- `GET /api/v1/clients/{clientId}` — `client:read`
- `PATCH /api/v1/clients/{clientId}` — `client:write`
- `DELETE /api/v1/clients/{clientId}` — `client:write`, `204`

**Luật**

- `{clientId}` là `oauth_clients.client_id`. Tìm theo UUID `id` thì `404`, dù dòng đó tồn tại.
- GET không trả secret và không trả hash.
- Patch được `clientName`, TTL access, TTL refresh. TTL > 0. Không đổi `clientType` sau khi tạo.
- Patch `grantTypes` theo cùng luật US-2.1.
- DELETE set `DISABLED` và `disabled_at`. Client id vẫn chiếm chỗ. Token và authorize sau đó từ chối client này.
- Không xóa dòng, vì refresh token và authorization code còn FK `RESTRICT`.

**Xong khi**

- [ ] GET không chứa `clientSecret` và không chứa hash.
- [ ] DELETE rồi GET vẫn 200 với `status = DISABLED`.
- [ ] Đăng ký lại cùng tên không tái sử dụng `client_id` cũ; id mới khác. Tên hiển thị được trùng, `client_id` thì không.

### US-2.3 Xoay secret

**API:** `POST /api/v1/clients/{clientId}/rotate-secret`  
**Caller:** `client:write`  
**Response `200`:** `clientId`, `clientSecret` plaintext một lần

**Luật**

- Chỉ confidential `ACTIVE`. Public: `400 INVALID_REQUEST`. Disabled: `409`.
- Thay hash. Secret cũ sai ngay lập tức.
- Insert `oauth_client_secret_rotations` với `rotated_by`, không lưu secret.
- Audit không chứa secret.

**Xong khi**

- [ ] Basic auth bằng secret cũ thất bại, secret mới thành công sau US-2.7.
- [ ] Gọi rotate lần hai thì secret lần một cũng chết.
- [ ] Bảng rotation không có cột nào giống secret.

### US-2.4 Scope, redirect URI, audience

**API**, caller đọc `client:read`, ghi `client:write`

- `GET` và `PUT /api/v1/clients/{clientId}/scopes`
- `GET` và `PUT /api/v1/clients/{clientId}/redirect-uris`
- `GET` và `PUT /api/v1/clients/{clientId}/audiences`

PUT thay toàn bộ collection của client đó.

**Luật**

- Scope phải tồn tại trước. Không tạo scope ngầm trong PUT này.
- Redirect URI không rỗng, tối đa 2048. Exact string.
- Client còn grant `authorization_code` thì không PUT redirect về rỗng.
- Audience không rỗng, tối đa 200.

**Xong khi**

- [ ] PUT scopes mới thì GET không còn scope cũ.
- [ ] PUT redirect rỗng trên client authorization code ra 400 và dữ liệu cũ giữ nguyên.

### US-2.5 Quản lý scope

**API:** thêm vì `oauth_scopes` không có trong bản đề xuất, nhưng đăng ký client phụ thuộc bảng này.

- `GET /api/v1/scopes` — `client:read`
- `POST /api/v1/scopes` — `client:write`
- `DELETE /api/v1/scopes/{scopeId}` — `client:write`

**Luật**

- Create `name`, `description`. Name unique không phân biệt hoa thường.
- `openid`, `profile`, `email` không xóa được.
- Scope đang gắn client hoặc permission: `409 SCOPE_IN_USE`.
- Không có API sửa tên scope. Tên là giá trị nằm trong token đã phát.

**Xong khi**

- [ ] Tạo `order:read` rồi mới gán được cho client ở US-2.1.
- [ ] Xóa `openid` thất bại.

**Không làm:** màn hình map scope sang permission. Bảng `oauth_scope_permissions` để milestone 4 đọc khi cần. Chưa có story gán.

### US-2.6 Xác thực OAuth client

**Là** token endpoint  
**Tôi muốn** biết client nào đang gọi và client đó có được grant này không  
**Để** mọi grant dùng chung một cửa

**Luật**

- Confidential: `Authorization: Basic base64(client_id:client_secret)` hoặc form `client_id` + `client_secret`. Có cả hai và chúng khác nhau: `invalid_client`.
- Public: chỉ `client_id`, không có secret. Gửi secret: `invalid_client`.
- Secret so bằng hash, constant-time.
- Client `DISABLED` hoặc không tồn tại: `401` body `invalid_client`. Không tiết lộ client có tồn tại hay không khi secret sai.
- Grant không nằm trong `oauth_client_grant_types`: `400 unauthorized_client`.
- Hàm này chưa phát token.

**Xong khi**

- [ ] Test bảng: public không secret, confidential đúng secret, secret sai, client disabled, grant không đăng ký.

### US-2.7 Authorization request

**API:** `GET /oauth2/authorize`  
**Caller:** trình duyệt

**Query bắt buộc:** `response_type=code`, `client_id`, `redirect_uri`, `scope`, `state`, và với public client `code_challenge`, `code_challenge_method=S256`.

`nonce` optional. Giữ để milestone 3 đưa vào id token.

**Luật**

- `response_type` khác `code`: redirect về redirect URI với `error=unsupported_response_type` nếu redirect URI đã exact-match và client active. Nếu chưa biết redirect URI an toàn: `400` JSON OAuth, không redirect.
- `redirect_uri` phải trùng từng ký tự một URI đã đăng ký. Không prefix match, không wildcard.
- `scope` là tập con scope của client. Scope lạ hoặc không được gán: `invalid_scope`.
- Public client thiếu PKCE hoặc method khác `S256`: `invalid_request`. Database cũng chỉ cho `S256` hoặc null. Confidential với `require_pkce = true` cũng bắt buộc S256.
- `state` bắt buộc ở hệ thống này, dù RFC coi là recommended. Thiếu `state`: `invalid_request`.
- Lưu authorization request phía server (bảng hiện chưa có; dùng store ngắn hạn gắn id, TTL vài phút, không phải authorization code). Đây là trạng thái tương tác, chưa phải code.
- Chưa có cookie session hợp lệ: `302` tới login URL cấu hình, kèm request id. Không phát code.
- Có session user `ACTIVE` và `oauth_consents` còn hiệu lực (`revoked_at` null) bao trùm đúng tập scope yêu cầu: phát code luôn, `302` về redirect URI `?code&state`.
- Có session nhưng consent không đủ: `302` tới consent URL cấu hình, kèm request id.

**Xong khi**

- [ ] Redirect URI sai không bị redirect đi nơi khác.
- [ ] Public không PKCE không nhận code.
- [ ] `code_challenge_method=plain` bị từ chối.
- [ ] Consent cũ thiếu một scope thì không phát code.
- [ ] `state` echo nguyên văn khi phát code.

### US-2.8 Consent

**API:** `POST /oauth2/consent`  
**Caller:** user bearer, hoặc cookie session của cùng user  
**Request:** `requestId`, `approved` (boolean)

**Luật**

- Request hết hạn hoặc không tồn tại: `400 invalid_request`.
- User của session phải là user sẽ đứng trên code.
- `approved = false`: `302` về redirect URI với `error=access_denied` và cùng `state`. Không phát code.
- `approved = true`: upsert `oauth_consents` cho cặp user-client, `scope` là chuỗi scope vừa cấp, `revoked_at` null. Phát authorization code.
- Code: raw một lần trên query `code`, DB lưu hash. `redirect_uri`, `scope`, `code_challenge`, `nonce` lấy từ request. TTL theo cấu hình, ngắn (mặc định 60 giây). `used_at` null.

**Xong khi**

- [ ] Đồng ý thì browser location chứa `code` và `state`, DB chỉ có hash.
- [ ] Từ chối thì location chứa `access_denied`, không có dòng code.
- [ ] Consent ghi đúng snapshot scope, không tự thêm scope.

### US-2.9 Đổi authorization code lấy token

**API:** `POST /oauth2/token`  
**Content-Type:** `application/x-www-form-urlencoded`  
**Grant:** `authorization_code`

**Form:** `grant_type`, `code`, `redirect_uri`, `client_id`, `code_verifier`. Confidential gửi thêm secret theo US-2.6.

**Response `200`:** `access_token`, `token_type=Bearer`, `expires_in`, `refresh_token`, `scope`. Chưa có `id_token` cho tới US-3.1.

**Luật**

- Client phải có grant `authorization_code` và `refresh_token` thì mới trả refresh token. Thiếu `refresh_token` grant: vẫn trả access token, không trả refresh.
- Code hash không thấy, đã `used_at`, hết hạn, khác `client_id`, hoặc khác `redirect_uri`: `400 invalid_grant`. Đánh dấu dùng dù sau đó verifier sai, để code không được thử tiếp.
- PKCE: `BASE64URL(SHA256(code_verifier))` phải bằng `code_challenge`. Sai: `invalid_grant`.
- Một transaction: set `used_at`, tạo session nếu chưa có session trình duyệt tương ứng, tạo refresh token `issued_via = AUTHORIZATION_CODE`, `oauth_client_id` set, `scope` set, tạo access token `token_kind = USER`, `issued_via = AUTHORIZATION_CODE`, `aud` lấy từ audience đã đăng ký của client. Chưa có audience nào: `aud` là chính `client_id`.
- `expires_in` lấy TTL trên client.
- Scope response là scope đã cấp, không phải mọi scope của client.

**Xong khi**

- [ ] Đổi code một lần thành công.
- [ ] Lần hai `invalid_grant`.
- [ ] Sai verifier, sai redirect URI, đúng code của client khác: `invalid_grant`.
- [ ] Access row là `USER` và có `user_id`. Refresh row có `oauth_client_id`.

### US-2.10 Refresh token trên token endpoint

**API:** `POST /oauth2/token`  
**Grant:** `refresh_token`  
**Form:** `grant_type`, `refresh_token`, `scope` optional, cộng xác thực client

**Luật**

- Dùng cùng rotation và reuse detection như US-1.4.
- Token phải thuộc đúng `oauth_client_id` của client vừa xác thực. Token first-party (`oauth_client_id` null) bị `invalid_grant` ở đây.
- `scope` mới nếu có phải là tập con scope của token cũ. Không gửi thì giữ nguyên scope.
- Access token mới `issued_via = REFRESH_TOKEN`.
- Reuse thì chết cả family.

**Xong khi**

- [ ] Refresh OAuth xoay token và giữ client id.
- [ ] Đưa refresh token của `/api/v1/auth/login` vào đây bị `invalid_grant`.
- [ ] Xin thêm scope không có trên token cũ bị `invalid_scope`.

### US-2.11 Client credentials

**API:** `POST /oauth2/token`  
**Grant:** `client_credentials`  
**Caller:** chỉ confidential client có grant này. Basic auth bắt buộc.

**Form:** `grant_type`, `scope` optional.

**Response:** `access_token`, `token_type`, `expires_in`, `scope`. Không có `refresh_token`.

**Luật**

- Public client: `unauthorized_client`.
- Scope gửi lên phải là tập con scope của client, và không gồm `openid`. Không gửi scope: cấp mọi scope của client trừ `openid`, `profile`, `email`.
- Không có scope còn lại: `invalid_scope`.
- Access row: `token_kind = CLIENT`, `user_id` null, `actor_subject` null, `issued_via = CLIENT_CREDENTIALS`, `subject` là `client_id`, `authorized_party` là `client_id`.
- `aud` là audience đã đăng ký. Chưa đăng ký audience: `invalid_request`, không phát token `aud` rộng.
- `refresh_token_id` null. Constraint cấm refresh cho token không phải `USER`.

**Xong khi**

- [ ] Response không có field refresh token.
- [ ] DB đúng hình dạng `CLIENT`.
- [ ] Public client và confidential không có grant đều `unauthorized_client`.
- [ ] Scope `openid` bị từ chối.

---

## Milestone 3 — OIDC, introspection, revocation, JWKS

Thứ tự: id token → userinfo → discovery → JWKS → introspect → revoke → xoay khóa.

### US-3.1 ID token

**Là** client có scope `openid`  
**Tôi muốn** nhận `id_token` cùng access token authorization code  
**Để** biết user đã xác thực, tách khỏi access token gọi API

**Luật**

- Chỉ khi scope đã cấp chứa `openid`, và grant là `authorization_code` hoặc refresh của token đó.
- Client credentials không có id token.
- JWT RS256, ký bằng key `ACTIVE`. Claims: `iss`, `sub`, `aud` = `client_id`, `exp`, `iat`, `auth_time`.
- Có `nonce` trên authorization code thì echo `nonce`.
- Không lưu id token. Không dùng id token làm bearer của management API (`aud` khác audience first-party nên US-0.3 từ chối).

**Xong khi**

- [ ] Code có `openid` thì body token có `id_token`. Verify được chữ ký và `nonce`.
- [ ] Code không có `openid` thì không có field `id_token`.
- [ ] Client credentials không có `id_token`.

### US-3.2 UserInfo

**API:** `GET /userinfo`  
**Caller:** access token `USER` còn hiệu lực, scope có `openid`

**Luật**

- Body là các claim. Không bọc envelope quản trị.
- Luôn có `sub` khi token hợp lệ và có `openid`.
- `profile`: thêm `name` (từ `display_name`), `preferred_username`.
- `email`: thêm `email`, `email_verified`.
- Không có scope tương ứng thì không có claim đó, kể cả khi dữ liệu tồn tại.
- Token `CLIENT`, token không có `openid`, hoặc token không còn hiệu lực: `OAuthErrorResponse` với `invalid_token`, HTTP 401.
- Không trả claim ngoài ba nhóm trên.

**Xong khi**

- [ ] Token chỉ `openid` trả mỗi `sub`.
- [ ] Thêm `email` thì có email và không có `preferred_username` nếu không có `profile`.
- [ ] Id token gửi lên userinfo bị từ chối vì không phải access token còn trong `access_tokens`.

### US-3.3 Discovery

**API:** `GET /.well-known/openid-configuration`

**Luật**

- URL tuyệt đối từ issuer cấu hình.
- Có `issuer`, `authorization_endpoint`, `token_endpoint`, `userinfo_endpoint`, `jwks_uri`, `revocation_endpoint`, `introspection_endpoint`.
- `response_types_supported`: `["code"]`.
- `grant_types_supported`: chỉ grant đã implement: `authorization_code`, `refresh_token`, `client_credentials`. Thêm `urn:ietf:params:oauth:grant-type:token-exchange` khi US-4.1 xong. Không liệt kê device code.
- `code_challenge_methods_supported`: `["S256"]`.
- `scopes_supported`: tên scope trong `oauth_scopes`, không phải danh sách grant.
- `subject_types_supported`: `["public"]`.
- `id_token_signing_alg_values_supported`: `["RS256"]`.
- `token_endpoint_auth_methods_supported`: `client_secret_basic`, `client_secret_post`, `none`.

**Xong khi**

- [ ] JSON không nhầm scope với grant.
- [ ] Mọi URL cùng issuer và không có prefix `/api/v1`.

### US-3.4 JWKS

**API:** `GET /.well-known/jwks.json`

**Luật**

- Trả key `ACTIVE` và `VERIFY_ONLY`. Không trả `RETIRED`.
- Mỗi key: `kty=RSA`, `use=sig`, `kid`, `alg=RS256`, `n`, `e`.
- Không đọc ra response cột `private_key_ciphertext`. Không có `d`, `p`, `q`.

**Xong khi**

- [ ] Response verify được access token vừa ký.
- [ ] Body và SQL log của request này không chứa private key.

### US-3.5 Xoay signing key

**API:** không public. Một thao tác vận hành (command hoặc endpoint nội bộ tạm thời được bảo vệ `permission:write` là chưa đúng chủ thể). Làm method trên `signing` package, gọi từ test và từ một runner local.

**Luật**

- Key `ACTIVE` cũ chuyển `VERIFY_ONLY` và vẫn nằm trên JWKS.
- Key mới là `ACTIVE` duy nhất.
- Token cũ verify được đến khi hết hạn.
- Chuyển `VERIFY_ONLY` thành `RETIRED` chỉ khi không còn access token chưa hết hạn ký bởi `kid` đó. `retired_at` bắt buộc lúc `RETIRED`.
- Không có API trả private key.

**Xong khi**

- [ ] Sau rotate có một `ACTIVE`, key cũ `VERIFY_ONLY`, cả hai có trên JWKS.
- [ ] Token ký bởi key cũ vẫn qua userinfo đến khi `exp`.
- [ ] Token mới mang `kid` mới.

### US-3.6 Token introspection

**API:** `POST /oauth2/introspect`  
**Caller:** confidential client, xác thực như US-2.6  
**Form:** `token`, `token_type_hint` optional (`access_token` hoặc `refresh_token`)

**Luật**

- Public client: `401 invalid_client`.
- Token không hợp lệ, hết hạn, revoke, hoặc không tra được: `200` và `{ "active": false }`. Không 401 cho token xấu.
- Access token active: verify JWT rồi đọc `access_tokens`. Trả `active`, `sub`, `client_id`, `scope`, `aud`, `iss`, `exp`, `token_type=Bearer`, `token_kind`.
- Refresh token active: tìm theo hash. Trả `active`, `sub` là user id, `client_id`, `scope`, `exp`. Không trả raw token.
- Delegated token thêm `act.sub` bằng `actor_subject`.

**Xong khi**

- [ ] Access token vừa phát ra `active: true`.
- [ ] Token rác ra `active: false`, HTTP 200.
- [ ] Client public không introspect được.
- [ ] Response không echo nguyên refresh token.

### US-3.7 Token revocation

**API:** `POST /oauth2/revoke`  
**Caller:** client sở hữu token. Confidential xác thực. Public gửi đúng `client_id` và token phải thuộc client đó.  
**Form:** `token`, `token_type_hint` optional  
**Response:** `200` body rỗng kể cả khi token không tồn tại

**Luật**

- Revoke refresh token thì revoke cả family access token gắn với nó và session của nó. Không giết family khác, trừ khi đó là reuse (không áp dụng ở revoke chủ động).
- Revoke access token thì set `revoked_at` của `jti`. Refresh token anh em vẫn sống đến khi hết hạn hoặc bị revoke riêng.
- Token của client khác: trả 200 và không revoke. RFC không báo lỗi để tránh dò token.

**Xong khi**

- [ ] Revoke refresh thì refresh đó và access cùng phiên introspect ra `active: false`.
- [ ] Token không tồn tại vẫn 200.
- [ ] Public client không revoke được token của client khác.

---

## Milestone 4 — Ủy quyền, phiên, MFA, audit

Làm sau khi ba flow milestone 2 chạy được với hai ứng dụng tách nhau: một public client PKCE, một confidential client credentials.

### US-4.1 Token exchange

**API:** `POST /oauth2/token`  
**Grant:** `urn:ietf:params:oauth:grant-type:token-exchange`  
**Caller:** confidential client có grant này

**Form**

- `grant_type`
- `subject_token`
- `subject_token_type=urn:ietf:params:oauth:token-type:access_token`
- `requested_token_type=urn:ietf:params:oauth:token-type:access_token`
- `audience`
- `scope` optional

**Response:** `access_token`, `issued_token_type`, `token_type`, `expires_in`, `scope`. Không refresh token.

**Luật**

- Subject token phải là access token `USER` còn hiệu lực, đúng chữ ký. Token `CLIENT` hoặc `DELEGATED` làm subject: `invalid_grant`. Không exchange chuỗi.
- `audience` phải nằm trong `oauth_client_audiences` của **client đang gọi**, không phải của client đã phát subject token.
- `aud` của token mới đúng một giá trị là audience được xin. Không copy `aud` cũ.
- Scope xin phải là tập con scope của subject token và tập con scope của client gọi. Không xin thì không tự lấy toàn bộ scope subject; bắt buộc gửi `scope`.
- TTL mặc định 300 giây, không vượt TTL access của client.
- Row: `token_kind = DELEGATED`, `user_id` của subject, `actor_subject` = `client_id` của client gọi, `authorized_party` = client gọi, `issued_via = TOKEN_EXCHANGE`, `subject` = user id.
- JWT có `act: { "sub": "<client gọi>" }`, `azp` là client gọi.
- Token này vẫn bị US-0.3 chặn khỏi `/api/v1/**`.

**Xong khi**

- [ ] Audience không đăng ký ra `invalid_target` nếu dùng mã RFC 8693, hoặc `invalid_request` kèm mô tả audience. Chọn một và ghi trong handler. Dùng `invalid_target`.
- [ ] Scope rộng hơn subject token ra `invalid_scope`.
- [ ] JWT verify được, `sub` là user, `act.sub` là client gọi, `aud` chỉ service đích.
- [ ] DB thỏa constraint `DELEGATED`.
- [ ] Không có `refresh_token` trong body.

### US-4.2 Quyền của chính mình

**API**

- `GET /api/v1/authorization/roles/me`
- `GET /api/v1/authorization/permissions/me`

**Caller:** user bearer

**Luật**

- Role và permission tính từ database.
- Permission trả `name`, `resource`, `action`.
- Không nhận `subject` từ query.

**Xong khi**

- [ ] Gán role có `order:read` thì permissions/me có mặt mục đó.
- [ ] Gỡ role thì lần gọi sau không còn.

### US-4.3 Kiểm tra quyền

**API:** `POST /api/v1/authorization/check`  
**Caller:** user bearer  
**Request:** `resource`, `action`, `resourceId` optional, `context` optional  
**Response:** `allowed`, `subject`, `resource`, `resourceId`, `action`, `reason`

**Luật**

- `subject` luôn là `sub` của token. Field `subject` trong request bị bỏ qua. Gửi subject của người khác không đổi kết quả và không đọc quyền người đó.
- Quyết định không ghi bảng. Mỗi request tính lại.
- Allowed khi user có permission `name` bằng `resource:action` hoặc có đúng cặp `resource` + `action`.
- `resourceId` và `context` không tham gia quyết định. Chưa có dữ liệu sở hữu tài nguyên.
- `reason` là `PERMISSION_GRANTED` hoặc `PERMISSION_MISSING`.
- Luôn `200`. Từ chối quyền là `allowed: false`, không phải 403. 401/403 chỉ khi chính caller không được gọi endpoint này.
- Audit `AUTHZ_CHECK` với result success khi `allowed`, failure khi không. Không ghi nguyên `context` nếu sau này context chứa dữ liệu nhạy cảm; hiện tại được ghi `resource` và `action`.

**Xong khi**

- [ ] User có `order:read` thì check `order` + `read` ra `allowed: true`.
- [ ] Body gửi `subject` của admin không làm user thường được `user:write`.
- [ ] Không có dòng mới nào trong bảng quyền sau khi check.

**Không làm:** ABAC, owner policy, tenant. Khi có nguồn sở hữu, thêm policy sau `PERMISSION_GRANTED`, không đổi contract `allowed`.

### US-4.4 Session của chính mình

**API:** `/api/v1/sessions`  
**Caller:** user bearer

- `GET /` danh sách session chưa revoke của mình, mới dùng trước.
- `GET /{sessionId}` chi tiết nếu thuộc mình, không thì `404 SESSION_NOT_FOUND`.
- `DELETE /{sessionId}` revoke một session. `204`.
- `DELETE /` revoke mọi session của mình, gồm session hiện tại. `204`.

**Luật**

- `current` bằng true khi session id trùng session của access token đang gọi. Không có cột `current`.
- Item: `id`, `deviceName`, `ipAddress`, `createdAt`, `lastAccessedAt`, `current`. Không trả refresh token.
- Revoke session thì revoke refresh token của session và access token gắn chúng.
- User không revoke session của người khác qua API này, dù đoán được UUID. Trả 404, không 403, để không xác nhận session tồn tại.

**Xong khi**

- [ ] Hai lần login thấy hai session, đúng một `current: true`.
- [ ] Xóa session kia thì refresh của phiên kia chết, phiên hiện tại còn.
- [ ] Xóa session người khác ra 404 và session đó vẫn sống.

### US-4.5 Admin xem và revoke session

**API**

- `GET /api/v1/users/{userId}/sessions` — `session:read`
- `DELETE /api/v1/users/{userId}/sessions/{sessionId}` — `session:revoke`

**Luật**

- Không đánh dấu `current` cho admin, vì admin không đứng trong phiên đó. Field `current` luôn false ở API này.
- Session không thuộc `userId`: 404.
- Revoke không được đụng session của user khác với user id trên path.

**Xong khi**

- [ ] User thường gọi API này ra 403.
- [ ] Admin revoke đúng user thì phiên đó chết.

### US-4.6 MFA TOTP

**API:** `/api/v1/mfa`  
**Caller:** user bearer, trừ hai endpoint challenge ở bước login

- `POST /totp/enroll`
- `POST /totp/verify`
- `DELETE /totp`
- `GET /factors`
- `POST /challenge`
- `POST /challenge/verify`

**Luật**

- Enroll: tạo factor `TOTP` / `PENDING`, lưu ciphertext. Trả `secret` Base32 và `otpauthUri` một lần, `status = PENDING`. Unique index: một pending TOTP mỗi user. Enroll lại khi đang pending thì thay factor pending cũ.
- Đã có factor `ACTIVE` thì enroll ra `409`.
- Verify enroll: code TOTP đúng cửa sổ lệch 1 bước thì set `ACTIVE`, `verified_at` now. Sai: `400 INVALID_TOKEN`, factor vẫn pending.
- `GET /factors` trả `id`, `factorType`, `status`, `verifiedAt`, `createdAt`. Không trả secret, không trả ciphertext. Không trả factor `DISABLED`.
- Delete: factor active thành `DISABLED`, set `disabled_at`. Secret không còn được verify. `204`.
- Login US-1.3, sau khi password đúng và user `ACTIVE`: nếu có factor `ACTIVE`, không phát token. Trả `200` body `{ "mfaRequired": true, "challengeId" }`. Tạo `mfa_challenges` purpose `LOGIN`, hết hạn ngắn, `attempt_count = 0`. Không lưu code.
- `POST /mfa/challenge/verify` anonymous kèm `challengeId` và `code`. Đúng: consume challenge, rồi phát token như login thành công. Sai: tăng `attempt_count`. Quá 5 lần hoặc hết hạn: challenge chết, `401 INVALID_TOKEN`.
- `POST /mfa/challenge` purpose `STEP_UP` cho user đã có bearer, khi cần xác nhận lại. Cùng verify. Milestone này chỉ cần tạo và verify; chưa gắn buộc vào API nghiệp vụ khác.
- Audit `MFA_ENROLL`, `MFA_VERIFY`, `LOGIN` failure khi sai code. Không ghi secret hay code.

**Xong khi**

- [ ] Enroll rồi GET factors không còn secret.
- [ ] Code đúng thì factor `ACTIVE` và login sau đó không trả token ngay.
- [ ] Verify challenge đúng thì nhận refresh token.
- [ ] Code sai 5 lần thì challenge không dùng nữa.
- [ ] Không thể có hai factor TOTP `ACTIVE` cho một user.

### US-4.7 Đọc audit

**API**

- `GET /api/v1/audit-logs?actorId&action&from&to&page&size`
- `GET /api/v1/audit-logs/{logId}`

**Caller:** `audit:read`

**Luật**

- Chỉ đọc. Không có POST, PATCH, DELETE.
- `from`, `to` lọc `created_at`, biên inclusive, ISO-8601.
- Item: `id`, `actorId`, `actorType`, `action`, `resource`, `resourceId`, `result`, `ipAddress`, `createdAt`.
- Chi tiết thêm `userAgent` và `metadata`.
- `metadata` không được chứa các bí mật ở US-0.4. Nếu writer cũ lỡ ghi, GET vẫn trả JSON đã lưu; cách sửa là writer, không phải API che từng key ở story này. Test writer của các story trước phải không ghi các key đó.

**Xong khi**

- [ ] Login thất bại có một dòng `LOGIN` / `FAILURE` đọc được bằng admin.
- [ ] User thường ra 403.
- [ ] Gọi DELETE trên audit API ra 405, và gọi update repository thì trigger từ chối.

---

## Ngoài backlog

Chưa có story, chưa có bảng, không code kèm các milestone trên:

- Device authorization.
- Trang HTML login và consent. Backend chỉ redirect sang URL cấu hình và nhận consent qua API.
- Đăng nhập mạng xã hội.
- Refresh token cho client credentials.
- Self-service đăng ký client.
- Sửa hoặc xóa audit qua API.
- Chính sách sở hữu tài nguyên và multi-tenancy trên `/authorization/check`.
- Dùng delegated token để gọi `/api/v1/**`.

## Việc nên có test trước khi sang milestone sau

Milestone 1 xong khi một user đăng ký, verify, login, refresh một lần, bị từ chối khi dùng lại refresh token cũ, và một admin tạo role rồi gán cho user khác.

Milestone 2 xong khi một public client lấy code bằng PKCE rồi đổi token, và một confidential client lấy token bằng client credentials, không có refresh token.

Milestone 3 xong khi discovery khai đúng ba grant đó, userinfo trả claim theo scope, và revoke làm introspection ra `active: false`.

Milestone 4 xong khi client confidential đổi token user sang audience đã đăng ký, JWT có `act`, và login của user có TOTP không trả access token trước khi verify challenge.
