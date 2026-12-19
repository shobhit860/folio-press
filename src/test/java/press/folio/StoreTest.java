package press.folio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class StoreTest {
    @Autowired StoreService service;
    @Autowired UserDetailsService users;
    @Autowired PasswordEncoder passwords;

    @Test void cartsAndOrderHistoryAreIsolated() {
        service.change("guest_a","dusk",2);
        service.change("guest_b","tide",1);
        assertEquals(2598, service.checkout("guest_a").total());
        assertEquals(0, service.cart("guest_a").total());
        assertEquals(999, service.cart("guest_b").total());
        assertTrue(service.orders("guest_b").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.checkout("guest_a"));
        assertEquals(1, service.orders("guest_a").size());
    }

    @Test void quantityIsAbsoluteAndValidated() {
        service.change("guest_c","orbit",1);
        assertEquals(1798, service.change("guest_c","orbit",2).total());
        assertThrows(IllegalArgumentException.class, () -> service.change("guest_c","orbit",11));
        assertThrows(IllegalArgumentException.class, () -> service.change("guest_c","none",1));
        assertEquals(1798, service.cart("guest_c").total());
        assertTrue(service.change("guest_c","orbit",0).lines().isEmpty());
    }

    @Test void registrationHashesPasswordsAndRejectsDuplicates() {
        service.register("sample", "test-only-phrase");
        String hash = users.loadUserByUsername("sample").getPassword();
        assertNotEquals("test-only-phrase", hash);
        assertTrue(passwords.matches("test-only-phrase", hash));
        assertThrows(IllegalArgumentException.class, () -> service.register("sample", "test-only-phrase"));
    }
}
