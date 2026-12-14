import java.util.*;

public class FenwickWalk {
    public static void main(String[] args) {
        List<Integer> read = new ArrayList<>();
        for (int i = 11; i > 0; i -= i & -i) read.add(i);   // the indices prefixSum(11) reads
        System.out.println(read);
    }
}
