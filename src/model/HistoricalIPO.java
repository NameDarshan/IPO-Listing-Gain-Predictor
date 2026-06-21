package model;

/**
 * Domain model representing a closed/historical IPO with actual listing results.
 */
public class HistoricalIPO {
    private int id;
    private String ipoName;
    private double gmpPercent;
    private double subscriptionRate;
    private double actualListingGain;

    // Default constructor
    public HistoricalIPO() {}

    // Constructor with parameters (without ID)
    public HistoricalIPO(String ipoName, double gmpPercent, double subscriptionRate, double actualListingGain) {
        this.ipoName = ipoName;
        this.gmpPercent = gmpPercent;
        this.subscriptionRate = subscriptionRate;
        this.actualListingGain = actualListingGain;
    }

    // Full constructor
    public HistoricalIPO(int id, String ipoName, double gmpPercent, double subscriptionRate, double actualListingGain) {
        this.id = id;
        this.ipoName = ipoName;
        this.gmpPercent = gmpPercent;
        this.subscriptionRate = subscriptionRate;
        this.actualListingGain = actualListingGain;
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

    public double getActualListingGain() {
        return actualListingGain;
    }

    public void setActualListingGain(double actualListingGain) {
        this.actualListingGain = actualListingGain;
    }

    @Override
    public String toString() {
        return String.format(
            "HistoricalIPO[ID=%d, Name='%s', GMP=%.1f%%, Subscription=%.2fx, ActualListingGain=%.1f%%]",
            id, ipoName, gmpPercent, subscriptionRate, actualListingGain
        );
    }
}
