# IPO Listing Gain Predictor

An interactive, web-based analytics dashboard that predicts IPO (Initial Public Offering) listing gains and generates investment suggestions using a weighted scoring algorithm. Built as a self-contained, Core Java 17 application with a premium, responsive glassmorphism web dashboard.

---

## 🚀 Key Features

1. **Live IPO Ingestion**: Fetches active IPO metrics (GMP, subscription volumes, and categorization) from a JSON API using Java HttpClient.
2. **Dynamic Predictive Modeling**: Employs a weighted prediction algorithm factoring in Grey Market Premium (GMP), Subscription Multiples, and Market Cap categorization.
3. **Responsive Web Dashboard**: Displays statistics, Top 5 rankings, live filter/search, and historical analysis comparison charts.
4. **Historical Pearson Correlation Analysis**: Performs real-time Pearson Correlation Coefficient ($\rho$) calculations on the Java backend to gauge GMP and subscription predictive strength.
5. **Self-Healing PostgreSQL Persistence**: Auto-detects local environments; creates database catalogs, tables, and seeds historical comparison datasets on startup without manual SQL scripting.
6. **Built-in Web Server**: Runs on Java's native `com.sun.net.httpserver.HttpServer` on port `8080` (no Spring Boot dependencies).

---

## 🛠️ Technology Stack

* **Language**: Java 17 (Core Platform)
* **Dependency Manager**: Apache Maven
* **Database**: PostgreSQL (via JDBC)
* **Libraries**: Google Gson (JSON processing)
* **Frontend**: HTML5, CSS3 (Custom Glassmorphism), Javascript (ES6)
* **Visualization**: Chart.js (via CDN)

---

## 🧠 Data Structures & Algorithms (DSA) Integrations

This project implements fundamental computer science concepts directly mapping to business logic:

1. **`PriorityQueue` (Max Heap)**:
   * **Location**: [GainPredictor.java](file:///C:/Users/darsh/.gemini/antigravity/scratch/IPOPredictor/src/predictor/GainPredictor.java) in `getTopIPOs()`.
   * **Usage**: Maintains a Max Heap of active IPOs sorted descending by predicted listing gain. Fetches the top 5 listings in $O(K \log N)$ complexity.
2. **`HashMap` (O(1) Cache)**:
   * **Location**: [GainPredictor.java](file:///C:/Users/darsh/.gemini/antigravity/scratch/IPOPredictor/src/predictor/GainPredictor.java) in `createIPOMap()`.
   * **Usage**: Indexes IPO objects by name as key-value pairs to allow constant time lookup, duplicate checking, and fast lookups.
3. **`ArrayList`**:
   * **Location**: Used extensively throughout the project (`model.IPO`, `model.HistoricalIPO`) for list collections.
4. **`Comparator` Interface**:
   * **Location**: [GainPredictor.java](file:///C:/Users/darsh/.gemini/antigravity/scratch/IPOPredictor/src/predictor/GainPredictor.java) in `sortIPOs()`.
   * **Usage**: Leverages Java lambdas to build custom comparison strategies enabling sorting by Name, GMP, Subscription, or Predicted Gains.
5. **Java Streams API**:
   * **Location**: [GainPredictor.java](file:///C:/Users/darsh/.gemini/antigravity/scratch/IPOPredictor/src/predictor/GainPredictor.java) and [HistoricalData.java](file:///C:/Users/darsh/.gemini/antigravity/scratch/IPOPredictor/src/history/HistoricalData.java).
   * **Usage**: Chains functional pipelines to execute text searching, category filtering, stat summaries (counts and averages), and standard deviations for correlation coefficients.

---

## 📊 Prediction & Recommendation Formula

### 1. Weighted Scoring Algorithm
The listing gain score is computed based on weights allocated to market indicators:
$$\text{Predicted Score} = (\text{GMP Percentage} \times 0.5) + (\text{Subscription Rate} \times 0.3) + (\text{Category Score} \times 0.2)$$

Where:
* **GMP Percentage**: Expected premium on grey market (e.g. `85%` $\to$ `85.0`)
* **Subscription Rate**: Number of times the IPO is oversubscribed (e.g. `69.4x` $\to$ `69.4`)
* **Category Score**:
  * `Mainboard` (Large Cap listings) = **100**
  * `SME` (Small & Medium Enterprises) = **70**

### 2. Suggestion Output
* **Score > 70** $\to$ `Apply` 🟢 (Strong interest, high GMP, and solid subscription demand)
* **Score between 40 and 70** $\to$ `Neutral` 🟡 (Moderate listing expectations)
* **Score < 40** $\to$ `Avoid` 🔴 (High listing-discount/negative gain risks)

---

## 📡 REST API Documentation

The server exposes lightweight JSON endpoints:

| Endpoint | Method | Description | URL Parameters |
|:---|:---|:---|:---|
| `/api/ipos` | `GET` | Fetches active predictions and dashboard stats. | `search` (string), `category` (Mainboard/SME), `sort` (name/gmp/subscription/gain), `order` (asc/desc) |
| `/api/ipos/top` | `GET` | Retrieves Top 5 IPOs from PriorityQueue heap. | None |
| `/api/ipos/historical` | `GET` | Returns historical listing logs and Pearson values. | None |
| `/api/ipos/sync` | `GET`/`POST`| Refetches live inputs, recalculates, and saves to DB. | None |

---

## ⚙️ Setup and Installation

### 1. Prerequisites
* **Java Development Kit (JDK) 17** or above installed.
* **Apache Maven** installed.
* **PostgreSQL** server running locally (default port `5432`).

### 2. Configure Database Credentials
Open the file `src/db.properties` and configure your credentials if they differ from the defaults:
```properties
db.url=jdbc:postgresql://localhost:5432/ipo_db
db.user=postgres
db.password=YOUR_POSTGRES_PASSWORD
```
> [!NOTE]
> You do **not** need to manually create the database `ipo_db` or execute SQL files. The Java backend will check if the database exists, create it dynamically if missing, construct the `ipo` and `historical_ipo` tables, and seed them with historical records.

### 3. Build & Run Application
From the project root directory (`C:\Users\darsh\.gemini\antigravity\scratch\IPOPredictor\`), execute the following commands in your terminal:

* **Compile the code**:
  ```bash
  mvn clean compile
  ```

* **Run the application**:
  ```bash
  mvn exec:java -Dexec.mainClass="Main"
  ```

Once running, you should see console logs confirming the database connection, table structures, and a text representation of the synced records.

### 4. Access the Dashboard
Open your web browser and navigate to:
```
http://localhost:8080
```

---

## 📂 Project Structure

```
IPOPredictor/
├── pom.xml                   # Maven project dependencies
├── db_setup.sql              # SQL Schema & Seed dataset references
├── src/
│   ├── db.properties         # Database connection configuration
│   ├── Main.java             # Web server entry & routing controllers
│   ├── model/
│   │   ├── IPO.java          # Live IPO data model
│   │   └── HistoricalIPO.java# Seeding data model
│   ├── api/
│   │   └── IPOApiClient.java # Live API data fetcher
│   ├── database/
│   │   └── DatabaseManager.java # PostgreSQL connection & tables manager
│   ├── predictor/
│   │   └── GainPredictor.java # Business algorithms & DSA sorting/filtering
│   ├── history/
│   │   └── HistoricalData.java# Historical correlation analytics
│   └── util/
│       └── DisplayHelper.java # Console logging table formatter
├── web/
│   ├── index.html            # Dashboard markup layout
│   ├── style.css             # Glassmorphism styling and themes
│   └── script.js             # API Client, filters, and Chart.js integration
└── README.md                 # Setup manual
```
