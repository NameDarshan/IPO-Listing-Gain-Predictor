package util;

import model.IPO;
import model.HistoricalIPO;

import java.util.List;

/**
 * Utility helper to format and display IPO details in a neat ASCII table on the console.
 * Highly useful for backend logging and command-line verification.
 */
public class DisplayHelper {

    /**
     * Prints a collection of predicted IPOs in a structured console table.
     */
    public static void printIPOTable(List<IPO> ipos) {
        if (ipos == null || ipos.isEmpty()) {
            System.out.println("No IPO data to display.");
            return;
        }

        String border = "+-----+-------------------------------+---------+--------------+-----------+----------------+----------------+";
        String header = "| ID  | IPO Name                      | GMP %   | Subscription | Category  | Predicted Gain | Recommendation |";
        
        System.out.println(border);
        System.out.println(header);
        System.out.println(border);

        for (IPO ipo : ipos) {
            System.out.printf("| %-3d | %-29s | %-7.1f | %-12.2f | %-9s | %-14.1f | %-14s |%n",
                    ipo.getId(),
                    ipo.getIpoName(),
                    ipo.getGmpPercent(),
                    ipo.getSubscriptionRate(),
                    ipo.getCategory(),
                    ipo.getPredictedGain(),
                    ipo.getRecommendation()
            );
        }
        System.out.println(border);
    }

    /**
     * Prints historical IPOs in a console table.
     */
    public static void printHistoricalTable(List<HistoricalIPO> ipos) {
        if (ipos == null || ipos.isEmpty()) {
            System.out.println("No historical IPO data to display.");
            return;
        }

        String border = "+-----+-------------------------------+---------+--------------+---------------------+";
        String header = "| ID  | IPO Name                      | GMP %   | Subscription | Actual Listing Gain |";
        
        System.out.println(border);
        System.out.println(header);
        System.out.println(border);

        for (HistoricalIPO ipo : ipos) {
            System.out.printf("| %-3d | %-29s | %-7.1f | %-12.2f | %-19.1f |%n",
                    ipo.getId(),
                    ipo.getIpoName(),
                    ipo.getGmpPercent(),
                    ipo.getSubscriptionRate(),
                    ipo.getActualListingGain()
            );
        }
        System.out.println(border);
    }
}
