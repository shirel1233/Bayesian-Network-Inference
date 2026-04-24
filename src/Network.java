import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Represents the Bayesian network including its variables, CPTs, and queries
class Network {
    Map<String, Variable> variables = new HashMap<>();
    Map<String, CPT> cpts = new HashMap<>();
    List<String> queries = new ArrayList<>();

    // Adds a variable to the network
    public void addVariable(Variable var) {
        variables.put(var.getName(), var);
    }

    // Retrieves a variable by name
    public Variable getVariable(String name) {
        return variables.get(name);
    }

    // Adds a CPT (conditional probability table) to the network
    public void addCPT(CPT cpt) {
        cpts.put(cpt.getVariable().getName(), cpt);
    }

    // Retrieves the CPT for a given variable
    public CPT getCPT(String variableName) {
        return cpts.get(variableName);
    }

    // Adds an edge between parent and child variables
    public void addEdge(Variable parent, Variable child) {
        parent.addChild(child);
        child.addParent(parent);
    }

    // Adds a query string to the list of queries to process later
    public void addQuery(String query) {
        queries.add(query);
    }

    // Processes each query and writes the result to "output.txt"
    public void processQueries() throws IOException {
        BufferedWriter writer = new BufferedWriter(new FileWriter("output.txt"));
        DecimalFormat df = new DecimalFormat("0.00000"); // Formatter for 5 decimal places

        int queryIndex = 0;
        for (String query : queries) {
            if (query.trim().isEmpty()) {
                continue; // Skip empty lines
            }

            // Use QueryProcessor to calculate the result for the current query
            QueryProcessor processor = new QueryProcessor(this, query);
            Result result = processor.processQuery();

            // Format the probability result with 5 decimal places
            String formattedProbability;
            if (result.probability < 0.00001) {
                // Very small probability, use fallback formatting
                formattedProbability = String.format("%.5f", result.probability);
            } else {
                formattedProbability = df.format(result.probability);
            }

            // Ensure a leading zero before the decimal point (e.g., .12345 → 0.12345)
            if (formattedProbability.startsWith(".")) {
                formattedProbability = "0" + formattedProbability;
            }

            // Create the output line: probability, number of additions, number of multiplications
            String line = formattedProbability + "," + result.additions + "," + result.multiplications;
            writer.write(line);

            // Write newline unless it's the last query
            if (queryIndex < queries.size() - 1) {
                writer.write("\n");
            }

            queryIndex++;
        }

        writer.close(); // Close the file once all queries are processed
    }
}
