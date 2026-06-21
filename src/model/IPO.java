package model;

/**
 * Domain model representing a current/upcoming IPO with prediction metrics.
 */
public class IPO {
    private int id;
    private String ipoName;
    private double gmpPercent;
    private double subscriptionRate;
    private String category; // e.g., "Mainboard" or "SME"
    private double predictedGain;
    private String recommendation; // e.g., "Apply", "Neutral", "Avoid"

    // Default constructor
    public IPO() {}

    // Constructor with parameters (without ID)
    public IPO(String ipoName, double gmpPercent, double subscriptionRate, String category) {
        this.ipoName = ipoName;
        this.gmpPercent = gmpPercent;
        this.subscriptionRate = subscriptionRate;
        this.category = category;
    }

    // Full constructor
    public IPO(int id, String ipoName, double gmpPercent, double subscriptionRate, String category, double predictedGain, String recommendation) {
        this.id = id;
        this.ipoName = ipoName;
        this.gmpPercent = gmpPercent;
        this.subscriptionRate = subscriptionRate;
        this.category = category;
        this.predictedGain = predictedGain;
        this.recommendation = recommendation;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getIpoName() {
        return ipoName;
    }

    public void setIpoName(String ipoName) {
        this.ipoName = ipoName;
    }

    public double getGmpPercent() {
        return gmpPercent;
    }

    public void setGmpPercent(double gmpPercent) {
        this.gmpPercent = gmpPercent;
    }

    public double getSubscriptionRate() {
        return subscriptionRate;
    }

    public void setSubscriptionRate(double subscriptionRate) {
        this.subscriptionRate = subscriptionRate;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getPredictedGain() {
        return predictedGain;
    }

    public void setPredictedGain(double predictedGain) {
        this.predictedGain = predictedGain;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    @Override
    public String toString() {
        return String.format(
            "IPO[ID=%d, Name='%s', GMP=%.1f%%, Subscription=%.2fx, Category='%s', PredictedGain=%.1f%%, Recommendation='%s']",
            id, ipoName, gmpPercent, subscriptionRate, category, predictedGain, recommendation
        );
    }
}
