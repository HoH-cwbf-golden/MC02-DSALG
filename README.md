# MCO2 - Slay the Spire Map Generation and Traversal

CCDSALG Term 1, AY 2026–2027

Section: S40B

| Olvina, Lenard Matthew Olvina | Main, Nodes, and Map Generation |
| Dasal, Ralph Joshua Emmanuel Dasal | Fixed Map Generation |
| Diamitas, David | Traversal Algorithms |

Project Description

The program acts and runs like the map generation and traversal mechanics of Slay the Spire. It randomly generates an 8x12 map consisting of five different room types while following the restrictions provided in the project specifications.

The program also has Depth-First Search (DFS) and Breadth-First Search (BFS) to find the routes to the following

Most treasure rooms encountered
Most mystery rooms encountered
Safest route (least enemy rooms)
Most dangerous route (most enemy rooms)

Requirements

Java Development Kit (JDK)
Command Prompt or Terminal

Instructions for Running the Program

1. Download or clone the repository.
2. Open the Command Prompt within the project folder.
3. Compile the Java files:

   javac *.java

4. Run the program:

   java Main.java


Expected Output

Randomly generated 8x12 map
Adjacency list and adjacency matrix
DFS and BFS warm-up results
Final traversal results for all four objectives
Number of treasure, mystery, and enemy rooms encountered
Comparative runtimes in nanoseconds and milliseconds

The map, connections, routes, and runtimes may differ with each execution.
