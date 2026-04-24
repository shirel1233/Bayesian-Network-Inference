// Main class as specified in the assignment
public class Ex1 {
    public static void main(String[] args) {
        try {
            // Read the input file and parse the network
            Network network = InputParser.parseInput("input.txt");

            // Process each query and write results to output file
            network.processQueries();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}