package catan.board;

public record Edge(Intersection first, Intersection second) {
    public Edge {
        if (first.getId() > second.getId()) {
            Intersection originalFirst = first;
            first = second;
            second = originalFirst;
        }
    }
}
