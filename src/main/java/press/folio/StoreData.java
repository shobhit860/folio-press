package press.folio;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Entity
@Table(name = "shopper")
class Shopper {
    @Id String handle;
    String passwordHash;
    @ElementCollection
    @CollectionTable(name = "cart_line", joinColumns = @JoinColumn(name = "shopper_id"))
    @MapKeyColumn(name = "print_id")
    @Column(name = "quantity")
    Map<String, Integer> quantities = new HashMap<>();

    protected Shopper() {}

    Shopper(String handle, String passwordHash) {
        this.handle = handle;
        this.passwordHash = passwordHash;
    }
}

@Entity
@Table(name = "purchase")
class Purchase {
    @Id UUID id;
    @Column(nullable = false) String owner;
    Instant placedAt;
    int total;
    String summary;

    protected Purchase() {}

    Purchase(String owner, int total, String summary) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.placedAt = Instant.now();
        this.total = total;
        this.summary = summary;
    }
}

interface Shoppers extends JpaRepository<Shopper, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Shopper s where s.handle = :handle")
    Optional<Shopper> lockCart(@Param("handle") String handle);
}

interface Purchases extends JpaRepository<Purchase, UUID> {
    List<Purchase> findTop10ByOwnerOrderByPlacedAtDesc(String owner);
}
