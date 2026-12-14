package katas;

import java.util.*;

public final class Assign {
    private Assign() { }

    // Who does what: a maximum matching of people to jobs they can do, via unit-capacity max flow.
    public static Map<String, String> assign(Map<String, List<String>> canDo) {
        List<String> people = new ArrayList<>(canDo.keySet());
        List<String> jobs = canDo.values().stream().flatMap(List::stream).distinct().toList();
        int s = 0, t = 1 + people.size() + jobs.size();
        FlowNetwork net = new FlowNetwork(t + 1);
        for (int i = 0; i < people.size(); i++) {
            net.add(s, 1 + i, 1);
            for (String j : canDo.get(people.get(i))) net.add(1 + i, 1 + people.size() + jobs.indexOf(j), 1);
        }
        for (int j = 0; j < jobs.size(); j++) net.add(1 + people.size() + j, t, 1);
        net.maxFlow(s, t);
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < people.size(); i++)
            for (int j = 0; j < jobs.size(); j++)
                if (net.flowOn(1 + i, 1 + people.size() + j) == 1) result.put(people.get(i), jobs.get(j));
        return result;
    }
}
