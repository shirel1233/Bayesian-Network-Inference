import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Represents a variable (node) in a Bayesian network
class Variable {
    private String name; // Variable name
    private List<String> outcomes; // Possible outcomes (values) for this variable
    private List<Variable> children = new ArrayList<>(); // Child variables in the network
    private List<Variable> parents = new ArrayList<>();  // Parent variables in the network
    private Map<String, Integer> outcomeToIndex; // Maps outcome value to its index

    public Variable(String name, List<String> outcomes) {
        this.name = name;
        this.outcomes = outcomes;
        this.outcomeToIndex = new HashMap<>();
        for (int i = 0; i < outcomes.size(); i++) {
            outcomeToIndex.put(outcomes.get(i), i);
        }
    }

    // Returns the index of a given outcome string, or -1 if not found
    public int getOutcomeIndex(String outcome) {
        return outcomeToIndex.getOrDefault(outcome, -1);
    }

    public String getName() {
        return name;
    }

    public List<String> getOutcomes() {
        return outcomes;
    }

    // Returns the outcome value corresponding to a given index, or null if out of range
    public String getOutcomeByIndex(int index) {
        if (index >= 0 && index < outcomes.size()) {
            return outcomes.get(index);
        }
        return null;
    }

    // Returns the number of possible outcomes
    public int getOutcomeCount() {
        return outcomes.size();
    }

    // Adds a child variable (if not already added)
    public void addChild(Variable child) {
        if (!children.contains(child)) {
            children.add(child);
        }
    }

    // Adds a parent variable (if not already added)
    public void addParent(Variable parent) {
        if (!parents.contains(parent)) {
            parents.add(parent);
        }
    }

    public List<Variable> getChildren() {
        return children;
    }

    public List<Variable> getParents() {
        return parents;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Variable)) return false;
        Variable variable = (Variable) o;
        return name.equals(variable.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}
