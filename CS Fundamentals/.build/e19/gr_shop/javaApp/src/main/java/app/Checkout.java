package app;

import java.util.List;
import shop.Line;
import shop.Money;
import shop.Order;
import shop.Pricing;
import shop.Quote;
import shop.Validation;

public class Checkout {
    public static void main(String[] args) {
        Order order = new Order("ada@example.com", "FR",
            List.of(new Line("MUG-0001", 2, 1250), new Line("PEN-0042", 10, 199)), null);
        List<String> problems = Validation.validate(order);
        if (!problems.isEmpty()) {
            problems.forEach(System.out::println);
            return;
        }
        Quote q = Pricing.quote(order);
        System.out.println("subtotal " + Money.formatCents(q.getSubtotal()));
        System.out.println("discount " + Money.formatCents(q.getDiscount()));
        System.out.println("VAT      " + Money.formatCents(q.getVat()));
        System.out.println("total    " + Money.formatCents(q.getTotal()));
        System.out.println(Validation.validate(order.copy("ada", "XX", List.of(), null)));
    }
}
