"""Eight questions that customers really ask. Each function returns one SQL query."""


def q1_repeated_ids() -> str:
    """Which order ids appear more than once in orders? Columns: id, versions. Sort by id."""
    # TODO 1
    raise NotImplementedError("1")


def q2_newest_versions() -> str:
    """The newest version of each order, WITHOUT using the view. Columns: id, status. Sort by id."""
    # TODO 2
    raise NotImplementedError("2")


def q3_unknown_customers() -> str:
    """Current orders whose customer does not exist. Columns: id, customer_id."""
    # TODO 3
    raise NotImplementedError("3")


def q4_customers_without_paid_orders() -> str:
    """Names of customers who have no current order with the status 'paid'. Sort by name."""
    # TODO 4
    raise NotImplementedError("4")


def q5_revenue_per_customer() -> str:
    """For EVERY customer: name, and the sum of current paid orders in cents (0 when there is none). Sort by name.

    A missing amount counts as 0 here. In real life, ask what it means.
    """
    # TODO 5
    raise NotImplementedError("5")


def q6_open_balance() -> str:
    """Current paid orders whose payments do not add up to the amount. Columns: id, amount_cents, paid_cents.

    Skip orders without an amount. An order can have several payments or none. Sort by id.
    """
    # TODO 6
    raise NotImplementedError("6")


def q7_running_total() -> str:
    """Acme's (c1) current paid orders by date. Columns: id, amount_cents, running_cents (total so far)."""
    # TODO 7
    raise NotImplementedError("7")


def q8_correct_the_report() -> str:
    """A colleague's report shows 25000 cents for Acme in January. The correct answer is 15000. Fix the query:

        SELECT c.name, sum(o.amount_cents) FROM customers c JOIN current_orders o ON o.customer_id = c.id
        LEFT JOIN payments p ON p.order_id = o.id
        WHERE o.changed_at LIKE '2027-01%' AND o.status = 'paid' GROUP BY c.name

    Columns: name, cents, payments (how many payments, 0 when there are none). Sort by name.
    Customers without an amount show NULL. First explain in one sentence where the extra 10000 come from.
    """
    # TODO 8
    raise NotImplementedError("8")
