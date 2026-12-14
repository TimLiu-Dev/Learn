public class VoteCheck {
    static Integer votedFor = null;

    // One vote per term, but a duplicated request from the same candidate gets the same answer.
    static boolean grant(Integer candidate) {
        if (votedFor == null) votedFor = candidate;
        return votedFor == candidate;
    }

    public static void main(String[] args) {
        Integer a = 7, b = 7, c = 1000, d = 1000;
        votedFor = null;
        boolean small = grant(a) && grant(b);
        votedFor = null;
        boolean large = grant(c) && grant(d);
        System.out.println(small + " " + large);
    }
}
