package press.folio;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@RestController
@RequestMapping("/api")
class StoreController {
    private final StoreService store;

    StoreController(StoreService store) { this.store = store; }

    record Registration(@NotNull @Pattern(regexp = "[a-z0-9_]{3,24}") String username,
                        @NotNull @Pattern(regexp = "[ -~]{10,64}") String password) {}
    record Quantity(@NotNull @Min(0) @Max(10) Integer quantity) {}
    record Session(String username, String csrf, Catalog.Cart cart) {}

    private String owner(Principal principal, HttpSession session) {
        if (principal != null) return principal.getName();
        if (session.getAttribute("guest") == null)
            session.setAttribute("guest", "guest_" + UUID.randomUUID());
        return (String) session.getAttribute("guest");
    }

    @GetMapping("/health")
    Map<String,String> health() { return Map.of("status", "ok"); }

    @GetMapping("/prints")
    List<Catalog.Print> catalog() { return Catalog.PRINTS; }

    @GetMapping("/session")
    Session session(Principal user, HttpSession session, CsrfToken csrf) {
        return new Session(user == null ? null : user.getName(), csrf.getToken(), store.cart(owner(user, session)));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody Registration account) {
        store.register(account.username(), account.password());
    }

    @PutMapping("/cart/{print}")
    Catalog.Cart change(@PathVariable String print, @Valid @RequestBody Quantity body,
                        Principal user, HttpSession session) {
        return store.change(owner(user, session), print, body.quantity());
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    StoreService.Receipt checkout(Principal user, HttpSession session) {
        return store.checkout(owner(user, session));
    }

    @GetMapping("/orders")
    List<StoreService.Receipt> orders(Principal user, HttpSession session) {
        return store.orders(owner(user, session));
    }
}

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalid(IllegalArgumentException error) {
        return ResponseEntity.badRequest().body(Map.of("error", error.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<?> malformed() {
        return ResponseEntity.badRequest().body(Map.of("error", "Please check your entries."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("error", "The data changed. Please try again."));
    }
}
