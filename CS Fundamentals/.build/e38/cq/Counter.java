public class Counter {
    public static void main(String[] args) {
        int counter = 2;                                  // 2-bit saturating: 2 and 3 predict taken
        boolean[] outcomes = {true, false, false, true};
        StringBuilder predictions = new StringBuilder();
        int right = 0;
        for (boolean taken : outcomes) {
            boolean guess = counter >= 2;
            predictions.append(guess ? 'T' : 'N');
            if (guess == taken) right++;
            counter = taken ? Math.min(3, counter + 1) : Math.max(0, counter - 1);
        }
        System.out.println(predictions + " " + right);
    }
}
