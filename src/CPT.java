import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

// Represents a Conditional Probability Table (CPT) for a variable given its parents
class CPT {
    private Variable variable; // The variable associated with this CPT
    private List<Variable> parents; // The list of parent variables
    private double[] probabilities; // The probability values in the CPT

    public CPT(Variable variable, List<Variable> parents, double[] probabilities) {
        this.variable = variable;
        this.parents = new ArrayList<>(parents);
        this.probabilities = probabilities;
    }

    public Variable getVariable() {
        return variable;
    }

    public List<Variable> getParents() {
        return parents;
    }

    // Returns the list of variables in the order they appear in the probability table:
    // first the parents (in the order given), then the variable itself
    public List<Variable> getOrderedVariables() {
        List<Variable> ordered = new ArrayList<>(parents);
        ordered.add(variable);
        return ordered;
    }

    // Returns the probability for a specific assignment of values to the variables
    public double getProbability(Map<Variable, String> assignments) {
        int index = calculateIndex(assignments);
        return probabilities[index];
    }

    // Calculates the index into the probabilities array for the given assignment
    private int calculateIndex(Map<Variable, String> assignments) {
        int index = 0;
        int multiplier = 1;

        // Process the variable itself (least significant position)
        String selfValue = assignments.get(variable);
        int selfIndex = variable.getOutcomeIndex(selfValue);
        index += selfIndex * multiplier;
        multiplier *= variable.getOutcomes().size();

        // Process the parents in reverse order (from least to most significant)
        for (int i = parents.size() - 1; i >= 0; i--) {
            Variable parent = parents.get(i);
            String value = assignments.get(parent);
            int parentIndex = parent.getOutcomeIndex(value);
            index += parentIndex * multiplier;
            multiplier *= parent.getOutcomes().size();
        }

        return index;
    }
}
