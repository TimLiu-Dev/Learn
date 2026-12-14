package libsys;

/**
 * Fine and fee rules. Used by LibrarySystem for RETURN and BILL.
 *
 * @deprecated use the new rules
 */
@Deprecated
public class LegacyFeeCalculator {

    public static double fineFor(int daysLate, String plan) {
        double rate = 0.20;
        if (plan.equals("STUDENT")) {
            rate = 0.05;
        }
        double fine = daysLate * rate;
        if (fine > 10.0) {
            fine = 10.0;
        }
        return fine;
    }

    public static double monthlyFee(String plan) {
        if (plan.equals("STANDARD")) return 4.50;
        if (plan.equals("STUDENT")) return 2.00;
        if (plan.equals("FAMILY")) return 9.00;
        return 4.50;
    }
}
