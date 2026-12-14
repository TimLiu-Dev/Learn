package katas;

import java.util.*;
import katas.Routes.Edge;

public class App {
    public static void main(String[] args) {
        List<Edge> roads = List.of(new Edge(0, 1, 4), new Edge(0, 2, 1), new Edge(2, 1, 2), new Edge(1, 2, -1),
            new Edge(1, 3, 1), new Edge(2, 3, 5), new Edge(3, 0, 2), new Edge(4, 0, 7));
        System.out.println("all pairs from 4: " + Routes.allPairs(5, roads).get(4));
        String[] grid = {"..........", "....#.....", "....#.....", "....#.....", ".........."};
        Routes.GridRoute a = Routes.gridRoute(grid, 2, 1, 2, 8, true);
        Routes.GridRoute d = Routes.gridRoute(grid, 2, 1, 2, 8, false);
        System.out.println("grid: distance " + a.dist() + ", a-star expanded " + a.expanded() + ", dijkstra expanded " + d.expanded());
        FlowNetwork net = new FlowNetwork(6);
        int[][] pipes = {{0, 1, 2}, {0, 2, 3}, {1, 3, 3}, {1, 4, 1}, {2, 3, 1}, {2, 4, 1}, {3, 5, 2}, {4, 5, 3}};
        for (int[] p : pipes) net.add(p[0], p[1], p[2]);
        System.out.println("tinyFN max flow: " + net.maxFlow(0, 5) + ", source side " + net.sourceSide(0));
        Map<String, List<String>> canDo = new LinkedHashMap<>();
        canDo.put("Ana", List.of("backend", "mobile"));
        canDo.put("Ben", List.of("backend"));
        canDo.put("Chen", List.of("mobile", "data"));
        canDo.put("Dee", List.of("data", "ops"));
        System.out.println(Assign.assign(canDo));
    }
}
