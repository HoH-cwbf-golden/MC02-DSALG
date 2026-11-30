public class Main {
    public static void main(String[] args) {
        SpireMap STSmap = new SpireMap();

        STSmap.generateMap();

        STSmap.printGrid();
        STSmap.printAdjacencyList();
        STSmap.printAdjacencyMatrix();

        System.out.println("\n============================================================");
        System.out.println("                       WARM-UP RUN                          ");
        System.out.println("============================================================\n");
        STSmap.runDfsFromStart();
        STSmap.runBfsFromStart();

        System.out.println("\n============================================================");
        System.out.println("                       FINAL RESULTS                        ");
        System.out.println("============================================================\n");
        STSmap.runDfsFromStart();
        STSmap.runBfsFromStart();
    }
}
