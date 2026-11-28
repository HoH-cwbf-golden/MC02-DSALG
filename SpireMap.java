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
        this.clearMapData();

        this.spawnRow(0);
        for (int r = 0; r < ROWS - 1; r++) {
            this.spawnRow(r + 1);
            this.connectAdjacentRows(r, r + 1);
        }

        this.buildAdjacencyMatrix();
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
            count = this.rand.nextInt(5) + 4; // 4 to 8 nodes on intermediate rows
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
            int swapIdx = this.rand.nextInt(COLS);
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
            int roll = this.rand.nextInt(100);
            if (roll < 45) {
                roomType = ENEMY;
            } else if (roll < 70) {
                roomType = MYSTERY;
            } else if (roll < 82) {
                roomType = TREASURE;
            } else if (roll < 92) {
                roomType = MERCHANT;
            } else {
                roomType = REST;
            }
        }
        return roomType;
    }

    // 2. Graph Edge Construction -------------------------------------------------------
    private void connectAdjacentRows(int lowerRow, int upperRow) {
        ArrayList<Node> currentRow = this.getNodesInRow(lowerRow);
        ArrayList<Node> nextRow = this.getNodesInRow(upperRow);

        int minNextIndex = 0;

        for (int i = 0; i < currentRow.size(); i++) {
            Node src = currentRow.get(i);

            ArrayList<Integer> candidates = new ArrayList<>();
            for (int j = minNextIndex; j < nextRow.size(); j++) {
                Node dst = nextRow.get(j);
                int gap = dst.getCol() - src.getCol();
                if (gap < 0) {
                    gap = -gap;
                }
                if (gap <= 2) {
                    candidates.add(j);
                }
            }

            if (!candidates.isEmpty()) {
                int edgeCount = this.rand.nextInt(2) + 1;
                if (edgeCount > candidates.size()) {
                    edgeCount = candidates.size();
                }

                for (int k = 0; k < candidates.size(); k++) {
                    int swapIdx = this.rand.nextInt(candidates.size());
                    int temp = candidates.get(k);
                    candidates.set(k, candidates.get(swapIdx));
                    candidates.set(swapIdx, temp);
                }

                ArrayList<Integer> chosen = new ArrayList<>();
                for (int k = 0; k < edgeCount; k++) {
                    chosen.add(candidates.get(k));
                }

                for (int a = 0; a < chosen.size(); a++) {
                    for (int b = a + 1; b < chosen.size(); b++) {
                        if (chosen.get(a) > chosen.get(b)) {
                            int temp = chosen.get(a);
                            chosen.set(a, chosen.get(b));
                            chosen.set(b, temp);
                        }
                    }
                }

                for (int k = 0; k < chosen.size(); k++) {
                    Node dst = nextRow.get(chosen.get(k));
                    this.addEdge(src.getId(), dst.getId());
                }

                minNextIndex = chosen.get(chosen.size() - 1);
            }
        }

        // Pass 1: Connect unreached nodes within 2 columns without crossing existing edges
        this.connectOrphans(currentRow, nextRow, 2);

        // Pass 2: Connect any remaining unreached nodes to closest source without crossing
        this.connectOrphans(currentRow, nextRow, COLS);
    }

    private void connectOrphans(ArrayList<Node> currentRow, ArrayList<Node> nextRow, int maxGap) {
        for (int j = 0; j < nextRow.size(); j++) {
            Node target = nextRow.get(j);
            boolean hasIncoming = false;

            for (int i = 0; i < currentRow.size(); i++) {
                Node src = currentRow.get(i);
                if (this.adjacencyList.get(src.getId()).contains(target.getId())) {
                    hasIncoming = true;
                }
            }

            if (!hasIncoming) {
                Node bestSrc = null;
                int bestGap = COLS + 1;

                for (int i = 0; i < currentRow.size(); i++) {
                    Node src = currentRow.get(i);
                    int gap = target.getCol() - src.getCol();
                    if (gap < 0) {
                        gap = -gap;
                    }
                    if (
                            gap <= maxGap
                                    && gap < bestGap
                                    && !this.wouldCrossExistingEdge(currentRow, nextRow, src, target)
                    ) {
                        bestGap = gap;
                        bestSrc = src;
                    }
                }

                if (bestSrc != null) {
                    this.addEdge(bestSrc.getId(), target.getId());
                }
            }
        }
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
    public void runDfsFromStart() {
        System.out.println("=== DFS TRAVERSAL (From Row 0 Start Nodes) ===");
        int total = this.allNodes.size();
        boolean[] visited = new boolean[total];
        ArrayList<Integer> order = new ArrayList<>();

        ArrayList<Node> startNodes = this.getNodesInRow(0);
        for (int i = 0; i < startNodes.size(); i++) {
            int startId = startNodes.get(i).getId();
            if (!visited[startId]) {
                this.dfsRecursive(startId, visited, order);
            }
        }

        System.out.println("Visit order: " + order);
        System.out.println();
    }

    private void dfsRecursive(int currentId, boolean[] visited, ArrayList<Integer> order) {
        visited[currentId] = true;
        order.add(currentId);

        ArrayList<Integer> neighbors = this.adjacencyList.get(currentId);
        for (int i = 0; i < neighbors.size(); i++) {
            int nextId = neighbors.get(i);
            if (!visited[nextId]) {
                this.dfsRecursive(nextId, visited, order);
            }
        }
    }

    public void runBfsFromStart() {
        System.out.println("=== BFS TRAVERSAL (From Row 0 Start Nodes) ===");
        int total = this.allNodes.size();
        boolean[] visited = new boolean[total];
        Queue<Integer> queue = new LinkedList<>();
        ArrayList<Integer> order = new ArrayList<>();

        ArrayList<Node> startNodes = this.getNodesInRow(0);
        for (int i = 0; i < startNodes.size(); i++) {
            int startId = startNodes.get(i).getId();
            if (!visited[startId]) {
                visited[startId] = true;
                queue.add(startId);
            }
        }

        while (!queue.isEmpty()) {
            int currentId = queue.poll();
            order.add(currentId);

            ArrayList<Integer> neighbors = this.adjacencyList.get(currentId);
            for (int i = 0; i < neighbors.size(); i++) {
                int nextId = neighbors.get(i);
                if (!visited[nextId]) {
                    visited[nextId] = true;
                    queue.add(nextId);
                }
            }
        }

        System.out.println("Visit order: " + order);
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