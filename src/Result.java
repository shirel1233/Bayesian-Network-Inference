// Result class to store algorithm results
class Result {
    public double probability;       // The computed probability for the query
    public int additions;            // Number of additions performed during computation
    public int multiplications;      // Number of multiplications performed during computation

    // Constructor to initialize the result with the computed values
    public Result(double probability, int additions, int multiplications) {
        this.probability = probability;
        this.additions = additions;
        this.multiplications = multiplications;
    }
}
