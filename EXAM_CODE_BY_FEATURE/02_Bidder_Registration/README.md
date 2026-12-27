# 02 — Bidder Registration

- `register.html` — Registration form with field-level validation feedback.
- `RegisterRequestDto.java` — Holds form data with Jakarta annotations (`@NotBlank`, `@Email`, `@Size`, `@Pattern`, `@ValidPasswordMatch`).
- `ValidPasswordMatch.java` & `PasswordMatchValidator.java` — Custom validator checking password equals confirm password.
- `AuthController.java` — Handles `GET /register` and `POST /register`.
- `UserService.java` — Checks duplicate email, hashes password with BCrypt, ALWAYS assigns `ROLE_BIDDER`, and saves to DB.
- `UserRepository.java` — `existsByEmailIgnoreCase(...)` prevents duplicate accounts.
- `User.java` & `Role.java` — Database entity (`users` table) and role enum.

**Viva line:** *"Self-registration always assigns `ROLE_BIDDER` so no user can register themselves as an Admin."*
