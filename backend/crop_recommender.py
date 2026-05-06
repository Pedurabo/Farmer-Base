import pandas as pd
import numpy as np
from datetime import datetime
import firebase_admin
from firebase_admin import firestore

class CropRecommender:
    def __init__(self):
        # Assumes firebase_admin is initialized elsewhere (e.g., in the API entry point)
        self.db = firestore.client()

        # Rule-based Seasonality Data (Simplified for Uganda context)
        # 1: March-May (Long rains), 2: Sept-Nov (Short rains)
        self.seasonal_suitability = {
            "maize": [3, 4, 5, 9, 10, 11],
            "beans": [3, 4, 9, 10],
            "coffee": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], # Perennial
            "tomatoes": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], # Irrigation often used
            "cassava": [3, 4, 5, 9, 10, 11]
        }

    def get_market_metrics(self, region):
        """
        Aggregates market data from Firestore to identify high-demand and high-value crops.
        """
        # 1. Fetch recent orders (last 30 days) to gauge demand
        thirty_days_ago = datetime.now() - pd.Timedelta(days=30)
        orders_ref = self.db.collection('orders') \
            .where('region', '==', region) \
            .where('timestamp', '>=', thirty_days_ago)

        orders = [doc.to_dict() for doc in orders_ref.get()]
        demand_df = pd.DataFrame(orders)

        demand_scores = {}
        if not demand_df.empty:
            demand_scores = demand_df.groupby('product')['quantity'].sum().to_dict()

        # 2. Fetch price trends (Simplified: comparing last 2 weeks vs previous 2 weeks)
        prices_ref = self.db.collection('historical_prices') \
            .where('region', '==', region) \
            .where('timestamp', '>=', datetime.now() - pd.Timedelta(days=60))

        prices = [doc.to_dict() for doc in prices_ref.get()]
        price_df = pd.DataFrame(prices)

        price_trends = {}
        if not price_df.empty:
            # Calculate average price per product
            for product in price_df['product'].unique():
                prod_prices = price_df[price_df['product'] == product].sort_values('timestamp')
                if len(prod_prices) > 2:
                    # Simple trend: (latest - oldest) / oldest
                    trend = (prod_prices['price'].iloc[-1] - prod_prices['price'].iloc[0]) / prod_prices['price'].iloc[0]
                    price_trends[product] = trend

        return demand_scores, price_trends

    def recommend(self, region):
        """
        Rule-based recommendation logic.
        """
        current_month = datetime.now().month
        demand, trends = self.get_market_metrics(region)

        recommendations = []

        # Scoring logic:
        # Score = (Demand Weight * Normalized Demand) + (Trend Weight * Price Trend)
        for crop, months in self.seasonal_suitability.items():
            if current_month in months:
                # Base score for being in season
                score = 50

                # Bonus for market demand
                crop_demand = demand.get(crop, 0)
                score += min(crop_demand * 0.5, 30) # Cap demand bonus

                # Bonus/Penalty for price trends
                trend = trends.get(crop, 0)
                score += trend * 100 # +10% trend adds 10 points

                recommendations.append({
                    "crop": crop,
                    "score": round(score, 2),
                    "reason": self._generate_reason(crop, current_month, crop_demand, trend)
                })

        # Sort by score descending
        return sorted(recommendations, key=lambda x: x['score'], reverse=True)

    def _generate_reason(self, crop, month, demand, trend):
        reasons = [f"Currently in optimal planting season for Month {month}."]
        if demand > 100:
            reasons.append("High market demand observed in your region.")
        if trend > 0.05:
            reasons.append(f"Price trend is bullish (+{round(trend*100, 1)}%).")
        elif trend < -0.05:
            reasons.append(f"Note: Prices have dipped recently ({round(trend*100, 1)}%).")

        return " ".join(reasons)

# --- ML Upgrade Suggestion ---
# Instead of static scores, use a Multi-Label Classification model (e.g., Random Forest or XGBoost).
# Features: [Region_Encoded, Month, Avg_Temp, Rainfall_Forecast, Historical_Demand_Lag1, Market_Price_Trend]
# Target: Crop with highest ROI in 3-6 months.
# Logic: Train on historical 'Profitability' data where Profit = (SoldPrice * Quantity) - CostOfProduction.
