public class Main {
    public static void main(String[] args) {
        SpireMap STSmap = new SpireMap();

        STSmap.generateMap();

        STSmap.printGrid();
        STSmap.printAdjacencyList();
        STSmap.printAdjacencyMatrix();

        STSmap.runDfsFromStart();
        STSmap.runBfsFromStart();
    }
}
