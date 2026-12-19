package press.folio;

import java.util.*;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.persistence.EntityManager;

@Service
@Transactional
public class StoreService {
    private final Shoppers shoppers;
    private final Purchases purchases;
    private final PasswordEncoder encoder;
    private final EntityManager db;

    StoreService(Shoppers shoppers, Purchases purchases, PasswordEncoder encoder, EntityManager db) {
        this.shoppers = shoppers;
        this.purchases = purchases;
        this.encoder = encoder;
        this.db = db;
    }

    public record Receipt(UUID id, Instant placedAt, int total, String summary) {
        static Receipt from(Purchase p) {
            return new Receipt(p.id, p.placedAt, p.total, p.summary);
        }
    }

    public void register(String handle, String password) {
        if (handle.startsWith("guest_") || shoppers.existsById(handle))
            throw new IllegalArgumentException("Choose a different username.");
        db.persist(new Shopper(handle, encoder.encode(password)));
    }

    private Shopper current(String key) {
        return shoppers.lockCart(key)
            .orElseThrow(() -> new IllegalArgumentException("Please start a new session."));
    }

    public Catalog.Cart change(String key, String print, int quantity) {
        Shopper shopper;
        if (key.startsWith("guest_") && !shoppers.existsById(key)) {
            shopper = new Shopper(key, null);
            db.persist(shopper);
        } else shopper = current(key);
        Catalog.change(shopper.quantities, print, quantity);
        return Catalog.price(shopper.quantities);
    }

    @Transactional(readOnly = true)
    public Catalog.Cart cart(String key) {
        return shoppers.findById(key).map(s -> Catalog.price(s.quantities))
            .orElseGet(() -> Catalog.price(Map.of()));
    }

    // Serialize checkout and cart updates for this shopper only.
    public Receipt checkout(String key) {
        var shopper = current(key);
        var cart = Catalog.price(shopper.quantities);
        if (cart.lines().isEmpty()) throw new IllegalArgumentException("Your bag is empty.");
        String summary = cart.lines().stream().map(l -> l.quantity() + " × " + l.print().title())
            .collect(Collectors.joining(", "));
        var purchase = new Purchase(key, cart.total(), summary);
        db.persist(purchase);
        shopper.quantities.clear();
        return Receipt.from(purchase);
    }

    @Transactional(readOnly = true)
    public List<Receipt> orders(String key) {
        return purchases.findTop10ByOwnerOrderByPlacedAtDesc(key).stream().map(Receipt::from).toList();
    }
}
