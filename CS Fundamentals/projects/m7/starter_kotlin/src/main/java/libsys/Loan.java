package libsys;

import java.time.LocalDate;

public class Loan {
    public String item;
    public String title;
    public String memId;
    public LocalDate borrowed;
    public String due;          // yyyy-MM-dd, see DateUtil
    public int renewals;

    public Loan(String item, String title, String memId, LocalDate borrowed, String due) {
        this.item = item;
        this.title = title;
        this.memId = memId;
        this.borrowed = borrowed;
        this.due = due;
    }

    public LocalDate dueDate() {
        return DateUtil.parse(due);
    }
}
