"""Eight questions that customers really ask. Each function returns one SQL query."""


def q1_repeated_ids() -> str:
    """Which order ids appear more than once in orders? Columns: id, versions. Sort by id."""
    # >>> your part: 1
    return "SELECT id, count(*) AS versions FROM orders GROUP BY id HAVING count(*) > 1 ORDER BY id"
    # <<< end


def q2_newest_versions() -> str:
    """The newest version of each order, WITHOUT using the view. Columns: id, status. Sort by id."""
    # >>> your part: 2
    return """
        SELECT id, status FROM (
            SELECT id, status, row_number() OVER (PARTITION BY id ORDER BY changed_at DESC) AS version FROM orders
        ) WHERE version = 1 ORDER BY id
    """
    # <<< end


def q3_unknown_customers() -> str:
    """Current orders whose customer does not exist. Columns: id, customer_id."""
    # >>> your part: 3
    return """
        SELECT o.id, o.customer_id FROM current_orders o
        LEFT JOIN customers c ON c.id = o.customer_id WHERE c.id IS NULL
    """
    # <<< end


def q4_customers_without_paid_orders() -> str:
    """Names of customers who have no current order with the status 'paid'. Sort by name."""
    # >>> your part: 4
    return """
        SELECT name FROM customers c
        WHERE NOT EXISTS (SELECT 1 FROM current_orders o WHERE o.customer_id = c.id AND o.status = 'paid')
        ORDER BY name
    """
    # <<< end


def q5_revenue_per_customer() -> str:
    """For EVERY customer: name, and the sum of current paid orders in cents (0 when there is none). Sort by name.

    A missing amount counts as 0 here. In real life, ask what it means.
    """
    # >>> your part: 5
    return """
        SELECT c.name, coalesce(sum(o.amount_cents), 0) AS cents
        FROM customers c LEFT JOIN current_orders o ON o.customer_id = c.id AND o.status = 'paid'
        GROUP BY c.id, c.name ORDER BY c.name
    """
    # <<< end


def q6_open_balance() -> str:
    """Current paid orders whose payments do not add up to the amount. Columns: id, amount_cents, paid_cents.

    Skip orders without an amount. An order can have several payments or none. Sort by id.
    """
    # >>> your part: 6
    return """
        SELECT o.id, o.amount_cents, coalesce(p.cents, 0) AS paid_cents
        FROM current_orders o
        LEFT JOIN (SELECT order_id, sum(amount_cents) AS cents FROM payments GROUP BY order_id) p ON p.order_id = o.id
        WHERE o.status = 'paid' AND o.amount_cents IS NOT NULL AND o.amount_cents <> coalesce(p.cents, 0)
        ORDER BY o.id
    """
    # <<< end


def q7_running_total() -> str:
    """Acme's (c1) current paid orders by date. Columns: id, amount_cents, running_cents (total so far)."""
    # >>> your part: 7
    return """
        SELECT id, amount_cents, sum(amount_cents) OVER (ORDER BY changed_at, id) AS running_cents
        FROM current_orders WHERE customer_id = 'c1' AND status = 'paid' ORDER BY changed_at, id
    """
    # <<< end


def q8_correct_the_report() -> str:
    """A colleague's report shows 25000 cents for Acme in January. The correct answer is 15000. Fix the query:

        SELECT c.name, sum(o.amount_cents) FROM customers c JOIN current_orders o ON o.customer_id = c.id
        LEFT JOIN payments p ON p.order_id = o.id
        WHERE o.changed_at LIKE '2027-01%' AND o.status = 'paid' GROUP BY c.name

    Columns: name, cents, payments (how many payments, 0 when there are none). Sort by name.
    Customers without an amount show NULL. First explain in one sentence where the extra 10000 come from.
    """
    # >>> your part: 8
    # Joining two payments repeats order o1, so its 10000 is added twice.
    return """
        SELECT c.name, sum(o.amount_cents) AS cents, coalesce(sum(p.number), 0) AS payments
        FROM customers c JOIN current_orders o ON o.customer_id = c.id
        LEFT JOIN (SELECT order_id, count(*) AS number FROM payments GROUP BY order_id) p ON p.order_id = o.id
        WHERE o.changed_at LIKE '2027-01%' AND o.status = 'paid' GROUP BY c.id, c.name ORDER BY c.name
    """
    # <<< end
