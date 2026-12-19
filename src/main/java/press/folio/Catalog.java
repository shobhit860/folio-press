package press.folio;

import java.util.List;
import java.util.Map;

/** All prices are integral INR. Only server-side catalog prices enter an order. */
public final class Catalog {
    public record Print(String id, String title, String category, int price, String alt) {}
    public record Line(Print print, int quantity, int subtotal) {}
    public record Cart(List<Line> lines, int total) {}

    public static final List<Print> PRINTS = List.of(
        new Print("dusk", "Dusk in Jaipur", "Landscape", 1299, "Terracotta arches framing a sunset over the hills"),
        new Print("tide", "Blue Hour", "Abstract", 999, "Cobalt waves in an indigo sea"),
        new Print("fig", "Fig Study", "Botanical", 1199, "Dark green fig leaves on ochre paper"),
        new Print("orbit", "Soft Orbit", "Abstract", 899, "Vermilion and black forms in balance"),
        new Print("valley", "Nilgiri Mist", "Landscape", 1499, "Blue-green mountains fading into morning mist"),
        new Print("bloom", "Poppy Field", "Botanical", 1099, "Red poppies against a warm cream background")
    );

    public static void change(Map<String, Integer> cart, String id, int quantity) {
        if (PRINTS.stream().noneMatch(p -> p.id().equals(id)))
            throw new IllegalArgumentException("That print is unavailable.");
        if (quantity < 0 || quantity > 10)
            throw new IllegalArgumentException("Choose up to 10 of each print.");
        if (quantity == 0) cart.remove(id);
        else cart.put(id, quantity);
    }

    public static Cart price(Map<String, Integer> cart) {
        var lines = PRINTS.stream().filter(p -> cart.containsKey(p.id())).map(p -> {
            int count = cart.get(p.id());
            return new Line(p, count, count * p.price());
        }).toList();
        return new Cart(lines, lines.stream().mapToInt(Line::subtotal).sum());
    }
}
