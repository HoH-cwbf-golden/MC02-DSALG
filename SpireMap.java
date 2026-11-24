import java.util.ArrayList;
import java.util.Random;

public class SpireMap {

    static final int ROWS = 8; //   [0 - 7]
    static final int COLS = 12; //  [0 - 11]

    static final String ENEMY = "ENEMY";
    static final String MYSTERY = "MYSTERY";
    static final String TREASURE = "TREASURE";
    static final String REST = "REST";
    static final String MERCHANT = "MERCHANT";

    private Node[][] map;
    private ArrayList<Node> allNodes;
    // Class fields (add these near the top of SpireMap)
    private ArrayList<ArrayList<Integer>> adjacencyList;
    private int[][] adjacencyMatrix;

    Random rand = new Random();

    public void generateMap() {
        this.spawnNode();
        this.setupAdjacencyList();
        this.connectRows();
        this.buildAdjacencyMatrix();
    }

    //1. Making the Map-------------------------------------------------------------------------
    public void spawnNode(){
        this.map = new Node[ROWS][COLS];
        this.allNodes = new ArrayList<>();
        this.allNodes.clear();

        int nextID = 0;

        // Placing the amount of nodes for each rows
        for (int r = 0; r < ROWS; r++) {
            int count = 0;

            if (r == 0 || r == ROWS - 1) // ROW 0 and ROW 7
                count = rand.nextInt(3) + 3; // (0 to 2) + 3 = 3, 4, or 5
            else // ROW 1 to ROW 6
                count = rand.nextInt(12) + 1; // (0 to 11) + 1 = 1 to 12

            int[] chosenCols = pickSelectedColumns(count);

            for (int i = 0; i < chosenCols.length; i++){
                int c = chosenCols[i];
                String type = chooseRoomType(r,c);
                Node node = new Node(nextID, r,c, type);

                this.map[r][c] = node;
                this.allNodes.add(node);
                nextID++;
            }
        }
    }

    public int[] pickSelectedColumns(int count){
        boolean[] occupied = new boolean[COLS]; // 0 to 11 boolean array
        int picked = 0;

        while (picked < count) { // assign which columns has a filled node
            int slot = rand.nextInt(COLS);
            if (!occupied[slot]) {
                occupied[slot] = true;
                picked++;
            }
        }

        int [] result = new int[count]; // int array of amount of node in a column
        int index = 0;
        for (int n = 0; n < COLS; n++) {
            if (occupied[n]){
                result[index] = n;
                index++;
            }
        }
        return result;
        /*
            VISUAL
            - count = 6 --> occupied == [0] [1] [2] [3] [4] [5] [6] [7] [8] [9] [10] [11]
            - while picked < count == [0] [1/] [2] [3/] [4/] [5] [6/] [7] [8/] [9] [10/] [11]
            - result == [][][][][][]
            - for loop --> result == [1][3][4][6][8][10]
         */
    }

    public String rollingRoomType(){
        int roll = rand.nextInt(100);
        String type;

        if (roll < 40)
            type = ENEMY;
        else if (roll < 65)
            type = MYSTERY;
        else if (roll < 80)
            type = TREASURE;
        else if (roll < 95)
            type = REST;
        else
            type = MERCHANT;

        return type;
    }

    public boolean isRestrictedtype(String type){
        boolean retVal = false;

        if(type.equals(REST) || type.equals(TREASURE) || type.equals(MERCHANT)) {
            retVal = true;
        }

        return retVal;
    }

    public boolean hasSameRestrictedBelow(int row, int col, String type){
        boolean restricted = isRestrictedtype(type);
        if (!restricted){
            return false;
        }

        int belowRow = row - 1;
        int prevCol = col - 1;
        int aftCol = col + 1;

        if (prevCol < 0)
            prevCol = 0;
        if (aftCol >= COLS)
            aftCol = COLS - 1;

        for (int c = prevCol; c <= aftCol; c++) { // checks the below adjacent if duplicate
            Node belowNode = this.map[belowRow][c];
            if (belowNode != null)
                if (belowNode.getType().equals(type))
                    return true;
        }

        return false;
    }


    public String chooseRoomType(int row, int col){
        if (row == 0) // First Row
            return ENEMY;
        if (row == ROWS - 1) // Last Row
            return REST;

        String type = rollingRoomType();
        int attempts = 0;

        if (row == ROWS - 2){ // Second to Last
            while (attempts < 10 && (hasSameRestrictedBelow(row, col, type) || type.equals(REST))){
                type = rollingRoomType();
                attempts++;
            }
            if (hasSameRestrictedBelow(row, col, type) || type.equals(REST)) {
                return MYSTERY;
            }
            return type;
        }

        while (attempts < 10 && hasSameRestrictedBelow(row, col, type)) {
            type = rollingRoomType();
            attempts++;
        }
        if (hasSameRestrictedBelow(row, col, type)) {
            return MYSTERY;
        }

        return type;
    }



    // 2. Adjacency List-----------------------------------------------------------------------
    public void setupAdjacencyList() {
        int totalNodes = this.allNodes.size();
        this.adjacencyList = new ArrayList<>();

        for (int i = 0; i < totalNodes; i++) {
            this.adjacencyList.add(new ArrayList<>());
        }
    }

    public void connectRows() {
        for (int r = 0; r < ROWS - 1; r++) {
            ArrayList<Node> currentRow = this.getNodesInRow(r);
            ArrayList<Node> nextRow = this.getNodesInRow(r + 1);

            int minNextIndex = 0;

            for (int i = 0; i < currentRow.size(); i++) {
                Node src = currentRow.get(i);

                // Find valid targets in nextRow within 2 columns and without crossing left
                ArrayList<Integer> candidates = new ArrayList<>();
                for (int j = minNextIndex; j < nextRow.size(); j++) {
                    Node dst = nextRow.get(j);
                    int colGap = dst.getCol() - src.getCol();
                    if (colGap < 0) {
                        colGap = -colGap;
                    }
                    if (colGap <= 2) {
                        candidates.add(j);
                    }
                }

                if (candidates.size() > 0) {
                    // Choose 1 or 2 outgoing edges (capped by available candidates)
                    int edgeCount = this.rand.nextInt(2) + 1;
                    if (edgeCount > candidates.size()) {
                        edgeCount = candidates.size();
                    }

                    // Shuffle candidates so picks are random
                    for (int k = 0; k < candidates.size(); k++) {
                        int swapIdx = this.rand.nextInt(candidates.size());
                        int temp = candidates.get(k);
                        candidates.set(k, candidates.get(swapIdx));
                        candidates.set(swapIdx, temp);
                    }

                    // Take `edgeCount` items and sort them left-to-right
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

                    // Add edges from src to each chosen node on nextRow
                    for (int k = 0; k < chosen.size(); k++) {
                        Node dst = nextRow.get(chosen.get(k));
                        this.addEdge(src.getId(), dst.getId());
                    }

                    // Advance minNextIndex so later nodes on currentRow don't cross over
                    minNextIndex = chosen.get(chosen.size() - 1);
                }
            }
        }
    }

    public void addEdge(int fromId, int toId) {
        ArrayList<Integer> neighbors = this.adjacencyList.get(fromId);
        if (!neighbors.contains(toId)) {
            neighbors.add(toId);
        }
    }

    public ArrayList<Node> getNodesInRow(int row) {
        ArrayList<Node> rowNodes = new ArrayList<>();
        for (int c = 0; c < COLS; c++) {
            if (this.map[row][c] != null) {
                rowNodes.add(this.map[row][c]);
            }
        }
        return rowNodes;
    }

    // 3. Adjacency Matrix---------------------------------------------------------------------
    public void buildAdjacencyMatrix() {
        int totalNodes = this.allNodes.size();
        this.adjacencyMatrix = new int[totalNodes][totalNodes];

        for (int fromId = 0; fromId < totalNodes; fromId++) {
            ArrayList<Integer> neighbors = this.adjacencyList.get(fromId);
            for (int i = 0; i < neighbors.size(); i++) {
                int toId = neighbors.get(i);
                this.adjacencyMatrix[fromId][toId] = 1;
            }
        }
    }
    //------------------------------------------------------------------------------------
}

