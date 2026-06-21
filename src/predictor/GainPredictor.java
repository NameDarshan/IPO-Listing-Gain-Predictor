package predictor;

import model.IPO;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Handles the business logic for calculating IPO listing gain predictions and recommendations.
 * Implements various DSA concepts (HashMap, ArrayList, PriorityQueue, Comparators, Java Streams).
 */
public class GainPredictor {

    // Weight constants for the prediction algorithm
    private static final double GMP_WEIGHT = 0.5;
    private static final double SUBSCRIPTION_WEIGHT = 0.3;
    private static final double CATEGORY_WEIGHT = 0.2;

    private static final double CATEGORY_SCORE_MAINBOARD = 100.0;
    private static final double CATEGORY_SCORE_SME = 70.0;

    /**
     * Calculates the predicted score and sets the predicted gain and recommendation for an IPO.
     * 
     * Predicted Score = (GMP Percentage * 0.5) + (Subscription Rate * 0.3) + (Category Score * 0.2)
     * Recommendation:
     *   - Score > 70 -> Apply
     *   - 40 <= Score <= 70 -> Neutral
     *   - Score < 40 -> Avoid
     */
    public void predict(IPO ipo) {
        double categoryScore = "SME".equalsIgnoreCase(ipo.getCategory()) 
                ? CATEGORY_SCORE_SME 
                : CATEGORY_SCORE_MAINBOARD;

        double gmp = ipo.getGmpPercent();
        double sub = ipo.getSubscriptionRate();

        // Calculate score
        double score = (gmp * GMP_WEIGHT) + (sub * SUBSCRIPTION_WEIGHT) + (categoryScore * CATEGORY_WEIGHT);
        score = Math.round(score * 100.0) / 100.0; // Round to 2 decimal places

        // The predicted gain is approximated as the score itself (clamped to realistic ranges if negative, but listing gains can be negative)
        ipo.setPredictedGain(score);

        // Recommendation logic
        if (score > 70) {
            ipo.setRecommendation("Apply");
        } else if (score >= 40) {
            ipo.setRecommendation("Neutral");
        } else {
            ipo.setRecommendation("Avoid");
        }
    }

    /**
     * Run prediction algorithms on a batch of IPOs.
     */
    public List<IPO> predictBatch(List<IPO> ipos) {
        for (IPO ipo : ipos) {
            predict(ipo);
        }
        return ipos;
    }

    /**
     * DSA: PriorityQueue (Max Heap)
     * Retrieves the top N IPOs based on predicted gain.
     * Utilizes a PriorityQueue constructed with a descending predicted gain comparator.
     */
    public List<IPO> getTopIPOs(List<IPO> ipos, int limit) {
        if (ipos == null || ipos.isEmpty()) {
            return new ArrayList<>();
        }

        // Max Heap: elements sorted by predicted gain descending
        PriorityQueue<IPO> maxHeap = new PriorityQueue<>((a, b) -> 
            Double.compare(b.getPredictedGain(), a.getPredictedGain())
        );

        maxHeap.addAll(ipos);

        List<IPO> topIPOs = new ArrayList<>();
        int count = 0;
        while (!maxHeap.isEmpty() && count < limit) {
            topIPOs.add(maxHeap.poll());
            count++;
        }

        return topIPOs;
    }

    /**
     * DSA: Comparators & Sorting
     * Sorts the collection of IPOs based on various criteria.
     * Criteria: "gmp" (GMP %), "gain" (Predicted Gain), "subscription" (Subscription Rate), "name" (Alphabetical)
     */
    public List<IPO> sortIPOs(List<IPO> ipos, String criteria, boolean ascending) {
        List<IPO> sortedList = new ArrayList<>(ipos);
        
        Comparator<IPO> comparator = switch (criteria.toLowerCase()) {
            case "gmp" -> Comparator.comparingDouble(IPO::getGmpPercent);
            case "gain" -> Comparator.comparingDouble(IPO::getPredictedGain);
            case "subscription" -> Comparator.comparingDouble(IPO::getSubscriptionRate);
            default -> Comparator.comparing(IPO::getIpoName, String.CASE_INSENSITIVE_ORDER);
        };

        if (!ascending) {
            comparator = comparator.reversed();
        }

        sortedList.sort(comparator);
        return sortedList;
    }

    /**
     * DSA: Java Streams
     * Filters IPO list by search keyword (case-insensitive name check) and optionally by category.
     */
    public List<IPO> filterIPOs(List<IPO> ipos, String searchQuery, String categoryFilter) {
        return ipos.stream()
                .filter(ipo -> searchQuery == null || searchQuery.isBlank() || 
                        ipo.getIpoName().toLowerCase().contains(searchQuery.toLowerCase().trim()))
                .filter(ipo -> categoryFilter == null || categoryFilter.isBlank() || "all".equalsIgnoreCase(categoryFilter) ||
                        ipo.getCategory().equalsIgnoreCase(categoryFilter.trim()))
                .collect(Collectors.toList());
    }

    /**
     * DSA: HashMap for Cache Storage
     * Creates a lookup table of IPO Name -> IPO object for O(1) operations.
     */
    public Map<String, IPO> createIPOMap(List<IPO> ipos) {
        Map<String, IPO> map = new HashMap<>();
        for (IPO ipo : ipos) {
            map.put(ipo.getIpoName().toLowerCase(), ipo);
        }
        return map;
    }

    /**
     * DSA: Java Streams for Statistics
     * Computes quick statistics on predictions (Apply count, Neutral count, Avoid count, Average Predicted Gain).
     */
    public Map<String, Object> computeStats(List<IPO> ipos) {
        Map<String, Object> stats = new HashMap<>();
        
        long applyCount = ipos.stream().filter(ipo -> "Apply".equalsIgnoreCase(ipo.getRecommendation())).count();
        long neutralCount = ipos.stream().filter(ipo -> "Neutral".equalsIgnoreCase(ipo.getRecommendation())).count();
        long avoidCount = ipos.stream().filter(ipo -> "Avoid".equalsIgnoreCase(ipo.getRecommendation())).count();
        
        double avgGain = ipos.stream()
                .mapToDouble(IPO::getPredictedGain)
                .average()
                .orElse(0.0);
        
        avgGain = Math.round(avgGain * 100.0) / 100.0;

        stats.put("applyCount", applyCount);
        stats.put("neutralCount", neutralCount);
        stats.put("avoidCount", avoidCount);
        stats.put("averagePredictedGain", avgGain);
        stats.put("totalCount", (long) ipos.size());

        return stats;
    }
}
