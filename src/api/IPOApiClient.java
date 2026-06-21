package api;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import model.IPO;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Handles fetching IPO data from external APIs.
 * Utilizes Java 17 HttpClient and Gson.
 * Incorporates a realistic mock data fallback for reliable offline operations and demonstrations.
 */
public class IPOApiClient {
    private static final String API_URL = "https://raw.githubusercontent.com/MockIPOData/mock-api/main/live_ipos.json";
    private final HttpClient httpClient;
    private final Gson gson;

    public IPOApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.gson = new Gson();
    }

    /**
     * Fetches live IPO data. Attempts to hit the REST endpoint, falling back to a dynamic mock
     * generator on failure (e.g., no internet connection).
     */
    public List<IPO> fetchLiveIPOs() {
        try {
            System.out.println("[API] Attempting to fetch live IPOs from: " + API_URL);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                Type listType = new TypeToken<ArrayList<IPO>>(){}.getType();
                List<IPO> fetchedList = gson.fromJson(response.body(), listType);
                System.out.println("[API] Successfully fetched " + fetchedList.size() + " IPOs from live API.");
                return fetchedList;
            } else {
                System.out.println("[API] Non-200 HTTP code received. Using smart local simulation fallback.");
            }
        } catch (Exception e) {
            System.out.println("[API] Could not connect to API (" + e.getMessage() + "). Initializing mock data fallback.");
        }

        return generateMockLiveIPOs();
    }

    /**
     * Generates a collection of realistic upcoming Indian IPOs with randomized pricing metrics
     * to showcase real-time dashboard updates during syncs.
     */
    private List<IPO> generateMockLiveIPOs() {
        System.out.println("[API] Generating dynamic mock IPO data for demonstration...");
        List<IPO> mockList = new ArrayList<>();
        Random rand = new Random();

        // Standard dynamic seed listings
        String[] mainboardNames = {
            "Ola Electric Mobility", 
            "FirstCry (Brainbees)", 
            "Unicommerce eSolutions",
            "Premier Energies",
            "Kross Limited",
            "Tolins Tyres",
            "Bajaj Housing Finance"
        };
        
        String[] smeNames = {
            "Saraswati Lifespaces (SME)",
            "Broach Lifecare (SME)",
            "Boss Packaging (SME)",
            "Gconnect Logitech (SME)"
        };

        // Mainboards (with varying subscription and GMP rates)
        for (String name : mainboardNames) {
            // GMP between -10% and +120%
            double gmp = -10.0 + (rand.nextDouble() * 130.0);
            gmp = Math.round(gmp * 10.0) / 10.0;
            
            // Subscription rate between 0.5x and 120x
            double sub = 0.5 + (rand.nextDouble() * 120.0);
            sub = Math.round(sub * 100.0) / 100.0;
            
            mockList.add(new IPO(name, gmp, sub, "Mainboard"));
        }

        // SMEs (often higher GMP and subscription rates, but also higher risk)
        for (String name : smeNames) {
            // GMP between 15% and 250%
            double gmp = 15.0 + (rand.nextDouble() * 235.0);
            gmp = Math.round(gmp * 10.0) / 10.0;

            // Subscription rate between 5x and 500x
            double sub = 5.0 + (rand.nextDouble() * 495.0);
            sub = Math.round(sub * 100.0) / 100.0;

            mockList.add(new IPO(name, gmp, sub, "SME"));
        }

        return mockList;
    }
}
