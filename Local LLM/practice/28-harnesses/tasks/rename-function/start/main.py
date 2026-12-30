from report import report
from store import get_data, get_data_size

print(get_data_size("orders.csv"), get_data("orders.csv")[0][0], report("orders.csv"))
