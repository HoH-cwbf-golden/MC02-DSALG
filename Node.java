public class Node {
    private int id;
    private int row;
    private int col;
    private String type;

    public Node(int id, int row, int col, String type) {
        this.id = id;
        this.row = row;
        this.col = col;
        this.type = type;
    }

    public String getType() {
        return type;
    }

    public int getId() {
        return id;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }
}
