# 01 — Login & Authentication

- `login.html` — The login form (`email`, `password`, and automatic CSRF token).
- `AuthController.java` — Serves `/login` and redirects already signed-in users to `/dashboard`.
- `SecurityConfig.java` — Configures form login, BCrypt password encoder (strength 12), logout (`POST /logout`), session fixation protection, and role-based redirect (`/admin/dashboard` vs `/bidder/dashboard`).
- `CustomUserDetailsService.java` — Looks up the user by email from the database during login.
- `CustomUserDetails.java` — Wraps our `User` entity for Spring Security (passes role & enabled status).

**Viva line:** *"Passwords are never compared as plain text; Spring Security hashes the entered password and verifies it against the BCrypt hash stored in MySQL."*
