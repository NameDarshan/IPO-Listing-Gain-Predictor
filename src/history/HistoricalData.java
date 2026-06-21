package history;

import database.DatabaseManager;
import model.HistoricalIPO;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles operations and statistical analysis on historical IPO data.
 * Features correlation calculations (GMP/Subscription vs Actual Listing Gains) using Java Streams.
 */
public class HistoricalData {
    private final DatabaseManager dbManager;

    public HistoricalData(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    /**
     * Fetch historical IPO list from the database.
     */
    public List<HistoricalIPO> getHistoricalIPOs() {
        return dbManager.getHistoricalIPOs();
    }

    /**
     * Finds comparable historical IPOs that had a similar GMP percentage (+/- threshold).
     * Demonstration of filtering using Streams.
     */
    public List<HistoricalIPO> getComparableIPOsByGmp(double targetGmp, double tolerance) {
        List<HistoricalIPO> allHistory = getHistoricalIPOs();
        return allHistory.stream()
                .filter(hipo -> Math.abs(hipo.getGmpPercent() - targetGmp) <= tolerance)
                .collect(Collectors.toList());
    }

    /**
     * Calculates the Pearson Correlation Coefficient between GMP % and Actual Listing Gain %.
     * 
     * Formula: cov(X, Y) / (stdDev(X) * stdDev(Y))
     */
    public double calculateGmpListingGainCorrelation() {
        List<HistoricalIPO> data = getHistoricalIPOs();
        if (data.size() < 2) return 0.0;

        double[] x = data.stream().mapToDouble(HistoricalIPO::getGmpPercent).toArray();
        double[] y = data.stream().mapToDouble(HistoricalIPO::getActualListingGain).toArray();

        return calculatePearsonCorrelation(x, y);
    }

    /**
     * Calculates the Pearson Correlation Coefficient between Subscription Rate and Actual Listing Gain %.
     */
    public double calculateSubscriptionListingGainCorrelation() {
        List<HistoricalIPO> data = getHistoricalIPOs();
        if (data.size() < 2) return 0.0;

        double[] x = data.stream().mapToDouble(HistoricalIPO::getSubscriptionRate).toArray();
        double[] y = data.stream().mapToDouble(HistoricalIPO::getActualListingGain).toArray();

        return calculatePearsonCorrelation(x, y);
    }

    /**
     * Helper to compute the Pearson correlation between two double arrays.
     */
    private double calculatePearsonCorrelation(double[] x, double[] y) {
        int n = x.length;
        
        double sumX = 0.0, sumY = 0.0, sumXY = 0.0;
        double sumX2 = 0.0, sumY2 = 0.0;

        for (int i = 0; i < n; i++) {
            sumX += x[i];
            sumY += y[i];
            sumXY += x[i] * y[i];
            sumX2 += x[i] * x[i];
            sumY2 += y[i] * y[i];
        }

        double numerator = (n * sumXY) - (sumX * sumY);
        double denominator = Math.sqrt(((n * sumX2) - (sumX * sumX)) * ((n * sumY2) - (sumY * sumY)));

        if (denominator == 0) return 0.0;

        double result = numerator / denominator;
        return Math.round(result * 100.0) / 100.0; // Round to 2 decimals
    }
}
