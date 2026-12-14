package libsys;

/**
 * All the business numbers live here so they can be changed in one place.
 */
public interface Constants {
    int MAX_LOANS = 5;
    int LOAN_DAYS = 21;
    int MAX_FINE = 1000;          // cents, per loan
    int MAX_RENEWALS = 2;
    int OWES_LIMIT = 1000;        // cents
    int SUSPEND_LIMIT = 2500;     // cents
    String VERSION = "2.3";
    String[] PLANS = {"STANDARD", "STUDENT", "SENIOR", "FAMILY"};
}
