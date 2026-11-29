import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

public class SpireMap {
    public static final int ROWS = 8;
    public static final int COLS = 12;

    public static final String ENEMY = "ENEMY";
    public static final String MYSTERY = "MYSTERY";
    public static final String TREASURE = "TREASURE";
    public static final String REST = "REST";
    public static final String MERCHANT = "MERCHANT";

    private final Node[][] map;
    private final ArrayList<Node> allNodes;
    private final ArrayList<ArrayList<Integer>> adjacencyList;
    private int[][] adjacencyMatrix;
    private final Random rand;
    private int nextId;

    public SpireMap() {
        this.map = new Node[ROWS][COLS];
        this.allNodes = new ArrayList<>();
        this.adjacencyList = new ArrayList<>();
        this.adjacencyMatrix = new int[0][0];
        this.rand = new Random();
        this.nextId = 0;
    }

    // 1. Map & Node Generation ---------------------------------------------------------
    public void generateMap() {
        boolean complete;
        do {
            this.clearMapData();
            this.spawnRow(0);
            complete = true;

            for (int r = 0; r < ROWS - 1 && complete; r++) {
                boolean connected = false;
                // Retry a row if its random positions or room types cannot be connected.
                for (int attempt = 0; attempt < 100 && !connected; attempt++) {
                    this.spawnRow(r + 1);
                    connected = this.connectAdjacentRows(r, r + 1);
                    if (!connected) {
                        this.removeRow(r + 1);
                    }
                }
                complete = connected;
            }
        } while (!complete);

        this.buildAdjacencyMatrix();
    }

    // Remove an unsuccessful row before generating a replacement.
    private void removeRow(int row) {
        ArrayList<Node> nodes = this.getNodesInRow(row);
        for (Node node : nodes) {
            this.map[row][node.getCol()] = null;
        }
        for (int i = 0; i < nodes.size(); i++) {
            this.allNodes.remove(this.allNodes.size() - 1);
            this.adjacencyList.remove(this.adjacencyList.size() - 1);
            this.nextId--;
        }
    }

    private void clearMapData() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                this.map[r][c] = null;
            }
        }
        this.allNodes.clear();
        this.adjacencyList.clear();
        this.adjacencyMatrix = new int[0][0];
        this.nextId = 0;
    }

    private void spawnRow(int row) {
        int count;
        if (row == 0 || row == ROWS - 1) {
            count = this.rand.nextInt(3) + 3; // 3 to 5 nodes on bottom and top rows
        } else {
            count = this.rand.nextInt(COLS) + 1; // 1 to 12 nodes on intermediate rows
        }

        int[] selectedCols = this.pickSelectedColumns(count);
        for (int i = 0; i < selectedCols.length; i++) {
            int col = selectedCols[i];
            String type = this.chooseRoomType(row);
            Node node = new Node(this.nextId, row, col, type);
            this.nextId++;

            this.map[row][col] = node;
            this.allNodes.add(node);
            this.adjacencyList.add(new ArrayList<>());
        }
    }

    private int[] pickSelectedColumns(int count) {
        int safeCount = count;
        if (safeCount > COLS) {
            safeCount = COLS;
        }

        int[] pool = new int[COLS];
        for (int c = 0; c < COLS; c++) {
            pool[c] = c;
        }

        for (int i = 0; i < COLS; i++) {
            int swapIdx = i + this.rand.nextInt(COLS - i);
            int temp = pool[i];
            pool[i] = pool[swapIdx];
            pool[swapIdx] = temp;
        }

        int[] chosen = new int[safeCount];
        for (int i = 0; i < safeCount; i++) {
            chosen[i] = pool[i];
        }

        for (int i = 0; i < chosen.length; i++) {
            for (int j = i + 1; j < chosen.length; j++) {
                if (chosen[i] > chosen[j]) {
                    int temp = chosen[i];
                    chosen[i] = chosen[j];
                    chosen[j] = temp;
                }
            }
        }

        return chosen;
    }

    private String chooseRoomType(int row) {
        String roomType = ENEMY;
        if (row == 0) {
            roomType = ENEMY;
        } else if (row == ROWS - 1) {
            roomType = REST;
        } else {
            do {
                int roll = this.rand.nextInt(100);
                if (roll < 40) {
                    roomType = ENEMY;
                } else if (roll < 65) {
                    roomType = MYSTERY;
                } else if (roll < 80) {
                    roomType = TREASURE;
                } else if (roll < 95) {
                    roomType = REST;
                } else {
                    roomType = MERCHANT;
                }
                // Every node on row 6 must lead to a REST node on row 7.
            } while (row == ROWS - 2 && roomType.equals(REST));
        }
        return roomType;
    }

    // 2. Graph Edge Construction -------------------------------------------------------
    private boolean canConnect(Node src, Node dst) {
        if (dst.getRow() != src.getRow() + 1 || Math.abs(src.getCol() - dst.getCol()) > 2) {
            return false;
        }
        String type = src.getType();
        return !(type.equals(dst.getType()) &&
                (type.equals(REST) || type.equals(TREASURE) || type.equals(MERCHANT)));
    }

    private boolean connectAdjacentRows(int lowerRow, int upperRow) {
        ArrayList<Node> currentRow = this.getNodesInRow(lowerRow);
        ArrayList<Node> nextRow = this.getNodesInRow(upperRow);
        boolean[][] failed = new boolean[currentRow.size()][nextRow.size()];

        // Find non-crossing connections that cover every node in both rows.
        if (!this.connectAll(currentRow, nextRow, 0, 0, failed)) {
            return false;
        }

        // Add optional random branches, but only if they follow all rules.
        for (Node src : currentRow) {
            for (Node dst : nextRow) {
                if (this.rand.nextInt(4) == 0 && this.canConnect(src, dst)
                        && !this.wouldCrossExistingEdge(currentRow, nextRow, src, dst)) {
                    this.addEdge(src.getId(), dst.getId());
                }
            }
        }
        return true;
    }

    // Try connecting the rows from left to right. Moving both indices gives
    // separate paths; moving only one allows branches or merges.
    private boolean connectAll(ArrayList<Node> currentRow, ArrayList<Node> nextRow,
                               int i, int j, boolean[][] failed) {
        if (i >= currentRow.size() || j >= nextRow.size() || failed[i][j]) {
            return false;
        }
        Node src = currentRow.get(i);
        Node dst = nextRow.get(j);
        if (!this.canConnect(src, dst)) {
            failed[i][j] = true;
            return false;
        }

        // Add edges only when a complete valid connection has been found.
        if ((i == currentRow.size() - 1 && j == nextRow.size() - 1)
                || this.connectAll(currentRow, nextRow, i + 1, j + 1, failed)
                || this.connectAll(currentRow, nextRow, i + 1, j, failed)
                || this.connectAll(currentRow, nextRow, i, j + 1, failed)) {
            this.addEdge(src.getId(), dst.getId());
            return true;
        }
        failed[i][j] = true;
        return false;
    }

    private boolean wouldCrossExistingEdge(
            ArrayList<Node> currentRow,
            ArrayList<Node> nextRow,
            Node newSrc,
            Node newDst
    ) {
        boolean crosses = false;

        for (int i = 0; i < currentRow.size(); i++) {
            Node existingSrc = currentRow.get(i);
            ArrayList<Integer> neighbors = this.adjacencyList.get(existingSrc.getId());

            for (int k = 0; k < neighbors.size(); k++) {
                Node existingDst = this.findNodeById(neighbors.get(k));
                if (existingDst != null && existingDst.getRow() == newDst.getRow()) {
                    if (existingSrc.getCol() < newSrc.getCol() && existingDst.getCol() > newDst.getCol()) {
                        crosses = true;
                    } else if (existingSrc.getCol() > newSrc.getCol() && existingDst.getCol() < newDst.getCol()) {
                        crosses = true;
                    }
                }
            }
        }

        return crosses;
    }

    private void addEdge(int fromId, int toId) {
        ArrayList<Integer> neighbors = this.adjacencyList.get(fromId);
        if (!neighbors.contains(toId)) {
            neighbors.add(toId);
        }
    }

    private void buildAdjacencyMatrix() {
        int total = this.allNodes.size();
        this.adjacencyMatrix = new int[total][total];

        for (int fromId = 0; fromId < total; fromId++) {
            ArrayList<Integer> neighbors = this.adjacencyList.get(fromId);
            for (int i = 0; i < neighbors.size(); i++) {
                int toId = neighbors.get(i);
                this.adjacencyMatrix[fromId][toId] = 1;
            }
        }
    }

    private ArrayList<Node> getNodesInRow(int row) {
        ArrayList<Node> rowNodes = new ArrayList<>();
        for (int c = 0; c < COLS; c++) {
            if (this.map[row][c] != null) {
                rowNodes.add(this.map[row][c]);
            }
        }
        return rowNodes;
    }

    private Node findNodeById(int targetId) {
        Node found = null;
        for (int i = 0; i < this.allNodes.size(); i++) {
            Node n = this.allNodes.get(i);
            if (n.getId() == targetId) {
                found = n;
            }
        }
        return found;
    }

    // 3. Traversal Algorithms (DFS & BFS) ----------------------------------------------
    public static final int MOST_TREASURE = 1;
    public static final int MOST_MYSTERY = 2;
    public static final int SAFEST_ROUTE = 3;
    public static final int MOST_DANGEROUS = 4;

    private static class PathState {
        private int currentId;
        private ArrayList<Integer> path;
        private int treasureCount;
        private int mysteryCount;
        private int enemyCount;

        public PathState(Node startNode) {
            this.currentId = startNode.getId();
            this.path = new ArrayList<>();
            this.path.add(startNode.getId());
            this.treasureCount = 0;
            this.mysteryCount = 0;
            this.enemyCount = 0;

            this.addNodeCount(startNode);
        }

        public PathState(PathState prev, Node nextNode) {
            this.currentId = nextNode.getId();
            this.path = new ArrayList<>();
            for (int i = 0; i < prev.path.size(); i++) {
                this.path.add(prev.path.get(i));
            }
            this.path.add(nextNode.getId());
            this.treasureCount = prev.treasureCount;
            this.mysteryCount = prev.mysteryCount;
            this.enemyCount = prev.enemyCount;

            this.addNodeCount(nextNode);
        }

        private void addNodeCount(Node node) {
            String type = node.getType();
            if (type.equals(TREASURE)) {
                this.treasureCount++;
            } else if (type.equals(MYSTERY)) {
                this.mysteryCount++;
            } else if (type.equals(ENEMY)) {
                this.enemyCount++;
            }
        }
    }

    private boolean isBetter(PathState candidate, PathState best, int criteria) {
        boolean better = false;

        if (best == null) {
            better = true;
        } else if (criteria == MOST_TREASURE) {
            better = candidate.treasureCount > best.treasureCount;
        } else if (criteria == MOST_MYSTERY) {
            better = candidate.mysteryCount > best.mysteryCount;
        } else if (criteria == SAFEST_ROUTE) {
            better = candidate.enemyCount < best.enemyCount;
        } else if (criteria == MOST_DANGEROUS) {
            better = candidate.enemyCount > best.enemyCount;
        }

        return better;
    }

    public void runDfsFromStart() {
        this.findRouteDFS(MOST_TREASURE);
        this.findRouteDFS(MOST_MYSTERY);
        this.findRouteDFS(SAFEST_ROUTE);
        this.findRouteDFS(MOST_DANGEROUS);
    }

    public void runBfsFromStart() {
        this.findRouteBFS(MOST_TREASURE);
        this.findRouteBFS(MOST_MYSTERY);
        this.findRouteBFS(SAFEST_ROUTE);
        this.findRouteBFS(MOST_DANGEROUS);
    }

    public void findRouteDFS(int criteria) {
        long startTime = System.nanoTime();
        PathState[] best = new PathState[1];

        ArrayList<Node> startNodes = this.getNodesInRow(0);
        for (int i = 0; i < startNodes.size(); i++) {
            Node start = startNodes.get(i);
            this.dfsRouteHelper(new PathState(start), criteria, best);
        }

        long elapsed = System.nanoTime() - startTime;
        this.printRouteResult("DFS", criteria, best[0], elapsed);
    }

    private void dfsRouteHelper(PathState current, int criteria, PathState[] best) {
        Node currNode = this.findNodeById(current.currentId);
        if (currNode != null && currNode.getRow() == ROWS - 1) {
            if (this.isBetter(current, best[0], criteria)) {
                best[0] = current;
            }
            return;
        }

        ArrayList<Integer> neighbors = this.adjacencyList.get(current.currentId);
        for (int i = 0; i < neighbors.size(); i++) {
            int nextId = neighbors.get(i);
            Node nextNode = this.findNodeById(nextId);
            if (nextNode != null) {
                this.dfsRouteHelper(new PathState(current, nextNode), criteria, best);
            }
        }
    }

    public void findRouteBFS(int criteria) {
        long startTime = System.nanoTime();
        PathState best = null;
        Queue<PathState> queue = new LinkedList<>();

        ArrayList<Node> startNodes = this.getNodesInRow(0);
        for (int i = 0; i < startNodes.size(); i++) {
            Node start = startNodes.get(i);
            queue.add(new PathState(start));
        }

        while (!queue.isEmpty()) {
            PathState current = queue.poll();
            Node currNode = this.findNodeById(current.currentId);

            if (currNode != null && currNode.getRow() == ROWS - 1) {
                if (this.isBetter(current, best, criteria)) {
                    best = current;
                }
            } else {
                ArrayList<Integer> neighbors = this.adjacencyList.get(current.currentId);
                for (int i = 0; i < neighbors.size(); i++) {
                    int nextId = neighbors.get(i);
                    Node nextNode = this.findNodeById(nextId);
                    if (nextNode != null) {
                        queue.add(new PathState(current, nextNode));
                    }
                }
            }
        }

        long elapsed = System.nanoTime() - startTime;
        this.printRouteResult("BFS", criteria, best, elapsed);
    }

    private void printRouteResult(String algo, int criteria, PathState result, long nanoTime) {
        String label = "Unknown";
        if (criteria == MOST_TREASURE) {
            label = "Most Treasure";
        } else if (criteria == MOST_MYSTERY) {
            label = "Most Mystery";
        } else if (criteria == SAFEST_ROUTE) {
            label = "Safest Route";
        } else if (criteria == MOST_DANGEROUS) {
            label = "Most Dangerous";
        }

        System.out.println("=== " + algo + " - " + label + " ===");
        if (result == null) {
            System.out.println("No valid route found.");
            System.out.println();
            return;
        }

        System.out.print("Route: ");
        for (int i = 0; i < result.path.size(); i++) {
            Node n = this.findNodeById(result.path.get(i));
            if (n != null) {
                System.out.print("N" + n.getId() + " (r" + n.getRow() + ", c" + n.getCol() + ", " + n.getType() + ")");
                if (i < result.path.size() - 1) {
                    System.out.print(" -> ");
                }
            }
        }
        System.out.println();
        System.out.println("Treasure: " + result.treasureCount + " | Mystery: " + result.mysteryCount + " | Enemy: " + result.enemyCount);
        System.out.println("Runtime: " + nanoTime + " ns (" + (nanoTime / 1000000.0) + " ms)");
        System.out.println();
    }
    // 4. Display / Debug Methods -------------------------------------------------------
    public void printRoomCode(String type) {
        String code = "?";

        if (type.equals(ENEMY)) {
            code = "E";
        } else if (type.equals(MYSTERY)) {
            code = "M";
        } else if (type.equals(TREASURE)) {
            code = "T";
        } else if (type.equals(REST)) {
            code = "R";
        } else if (type.equals(MERCHANT)) {
            code = "Me";
        }

        if (code.length() == 1) {
            System.out.print("[" + code + "] ");
        } else {
            System.out.print("[" + code + "]");
        }
    }

    public void printGrid() {
        System.out.println("=== 8x12 SPIRE MAP (Row 7 top -> Row 0 bottom) ===");
        for (int r = ROWS - 1; r >= 0; r--) {
            System.out.print("Row " + r + " | ");
            for (int c = 0; c < COLS; c++) {
                Node n = this.map[r][c];
                if (n == null) {
                    System.out.print(" .  ");
                } else {
                    this.printRoomCode(n.getType());
                }
            }
            System.out.println();
        }
        System.out.println();
    }

    private void printConnectorsBetween(int lowerRow, int upperRow) {
        String[] slots = new String[COLS];
        for (int c = 0; c < COLS; c++) {
            slots[c] = "    ";
        }

        for (int c = 0; c < COLS; c++) {
            Node src = this.map[lowerRow][c];
            if (src != null) {
                ArrayList<Integer> targets = this.adjacencyList.get(src.getId());
                for (int i = 0; i < targets.size(); i++) {
                    Node dst = this.findNodeById(targets.get(i));
                    if (dst != null && dst.getRow() == upperRow) {
                        int midCol = (src.getCol() + dst.getCol()) / 2;
                        String symbol = "|";

                        if (dst.getCol() > src.getCol()) {
                            symbol = "/";
                        } else if (dst.getCol() < src.getCol()) {
                            symbol = "\\";
                        }

                        slots[midCol] = " " + symbol + "  ";
                    }
                }
            }
        }

        System.out.print("      | ");
        for (int c = 0; c < COLS; c++) {
            System.out.print(slots[c]);
        }
        System.out.println();
    }

    public void printGridWithConnectors() {
        System.out.println("=== 8x12 SPIRE MAP WITH CONNECTORS (Row 7 top -> Row 0 bottom) ===");
        for (int r = ROWS - 1; r >= 0; r--) {
            System.out.print("Row " + r + " | ");
            for (int c = 0; c < COLS; c++) {
                Node n = this.map[r][c];
                if (n == null) {
                    System.out.print(" .  ");
                } else {
                    this.printRoomCode(n.getType());
                }
            }
            System.out.println();

            if (r > 0) {
                this.printConnectorsBetween(r - 1, r);
            }
        }
        System.out.println();
    }

    public void printAdjacencyList() {
        System.out.println("=== ADJACENCY LIST ===");
        for (int i = 0; i < this.allNodes.size(); i++) {
            Node n = this.allNodes.get(i);
            ArrayList<Integer> neighbors = this.adjacencyList.get(n.getId());
            System.out.println(
                    "Node " + n.getId() + " (r" + n.getRow() + ", c" + n.getCol() + ", " + n.getType() + ") -> " + neighbors
            );
        }
        System.out.println();
    }

    public void printAdjacencyMatrix() {
        int total = this.allNodes.size();
        System.out.println("=== ADJACENCY MATRIX (" + total + "x" + total + ") ===");

        System.out.print("     ");
        for (int c = 0; c < total; c++) {
            System.out.printf("%3d", c);
        }
        System.out.println();

        for (int r = 0; r < total; r++) {
            System.out.printf("N%-3d ", r);
            for (int c = 0; c < total; c++) {
                System.out.printf("%3d", this.adjacencyMatrix[r][c]);
            }
            System.out.println();
        }
        System.out.println();
    }
}
