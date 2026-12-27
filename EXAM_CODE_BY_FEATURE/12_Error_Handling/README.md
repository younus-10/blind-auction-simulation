# 12 — Error Handling

- `GlobalExceptionHandler.java` — `@ControllerAdvice` catching not-found, access-denied, business rule violations, invalid URL params, oversized image uploads, DB errors, and generic errors (never leaks stack traces).
- `CustomErrorController.java` — Handles `/error` to render branded 404/403/500 pages.
- `BusinessException.java` & `ResourceNotFoundException.java` — Custom domain exceptions.
- `404.html`, `403.html`, `error.html` — User-friendly branded error templates.
