-- PostgreSQL Database Setup Script for IPO Listing Gain Predictor

-- 1. Create target table for current predicted IPOs
CREATE TABLE IF NOT EXISTS ipo (
    id SERIAL PRIMARY KEY,
    ipo_name VARCHAR(150) NOT NULL UNIQUE,
    gmp_percent DOUBLE PRECISION NOT NULL,
    subscription_rate DOUBLE PRECISION NOT NULL,
    category VARCHAR(50) NOT NULL,
    predicted_gain DOUBLE PRECISION NOT NULL,
    recommendation VARCHAR(50) NOT NULL
);

-- 2. Create target table for historical comparison data
CREATE TABLE IF NOT EXISTS historical_ipo (
    id SERIAL PRIMARY KEY,
    ipo_name VARCHAR(150) NOT NULL UNIQUE,
    gmp_percent DOUBLE PRECISION NOT NULL,
    subscription_rate DOUBLE PRECISION NOT NULL,
    actual_listing_gain DOUBLE PRECISION NOT NULL
);

-- 3. Seed historical IPO dataset with realistic sample listings
INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Tata Technologies', 85.0, 69.4, 140.0)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('IdeaForge Technology', 60.0, 106.0, 93.0)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Mamaearth (Honasa)', 5.0, 7.6, 2.5)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Senco Gold', 40.0, 77.2, 56.0)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Utkarsh Small Finance', 50.0, 84.8, 92.0)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('IREDA', 35.0, 38.8, 87.5)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('JNK India', 12.0, 28.1, 49.5)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Indegene Ltd', 25.0, 70.3, 45.8)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Megatherm Induction (SME)', 75.0, 375.5, 98.0)
ON CONFLICT (ipo_name) DO NOTHING;

INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
VALUES 
    ('Royal Sense (SME)', 10.0, 8.5, -5.0)
ON CONFLICT (ipo_name) DO NOTHING;
