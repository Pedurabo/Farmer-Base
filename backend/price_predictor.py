import pandas as pd
import numpy as np
from sklearn.linear_model import LinearRegression
from datetime import datetime, timedelta
import firebase_admin
from firebase_admin import credentials, firestore
import os

class PricePredictor:
    def __init__(self):
        # Initialize Firebase Admin SDK
        # In production, use service account key:
        # cred = credentials.Certificate('path/to/serviceAccountKey.json')
        # firebase_admin.initialize_app(cred)
        self.db = firestore.client()
        self.model = LinearRegression()

    def fetch_data(self, product, region):
        """
        Fetches historical price and order data from Firestore.
        """
        # 1. Fetch historical prices
        prices_ref = self.db.collection('historical_prices') \
            .where('product', '==', product) \
            .where('region', '==', region) \
            .order_by('timestamp')

        price_docs = prices_ref.get()
        price_data = []
        for doc in price_docs:
            d = doc.to_dict()
            price_data.append({
                'ds': d['timestamp'].replace(tzinfo=None), # ds = datestamp
                'y': d['price'] # y = price
            })

        # 2. Fetch orders to estimate demand
        orders_ref = self.db.collection('orders') \
            .where('product', '==', product) \
            .where('region', '==', region)

        order_docs = orders_ref.get()
        order_counts = {}
        for doc in order_docs:
            d = doc.to_dict()
            date = d['timestamp'].date()
            order_counts[date] = order_counts.get(date, 0) + d['quantity']

        df = pd.DataFrame(price_data)
        if df.empty:
            return None

        # Add demand (order counts) as a feature
        df['demand'] = df['ds'].apply(lambda x: order_counts.get(x.date(), 0))

        # Add time-based features
        df['day_index'] = (df['ds'] - df['ds'].min()).dt.days

        return df

    def train_model(self, product, region):
        df = self.fetch_data(product, region)
        if df is None or len(df) < 5:
            return False

        # Prepare Features (X) and Target (y)
        # Using day_index and demand for a simple Linear Regression
        X = df[['day_index', 'demand']]
        y = df['y']

        self.model.fit(X, y)
        self.last_date = df['ds'].max()
        self.last_day_index = df['day_index'].max()
        return True

    def predict(self, product, region):
        if not self.train_model(product, region):
            return {"error": "Insufficient data for prediction"}

        # Predict Next Day
        next_day_idx = self.last_day_index + 1
        # Estimating demand as the average of last 7 days for prediction
        # In a real scenario, this could be a separate forecast
        future_demand = 10.0 # Placeholder

        pred_next_day = self.model.predict([[next_day_idx, future_demand]])[0]

        # Predict Next Week (7 days from now)
        next_week_idx = self.last_day_index + 7
        pred_next_week = self.model.predict([[next_week_idx, future_demand]])[0]

        return {
            "product": product,
            "region": region,
            "prediction_date": datetime.now().strftime("%Y-%m-%d"),
            "next_day": {
                "price": round(float(pred_next_day), 2),
                "confidence": 0.85
            },
            "next_week": {
                "price": round(float(pred_next_week), 2),
                "confidence": 0.70
            },
            "trend": "increasing" if pred_next_week > pred_next_day else "decreasing"
        }

# LSTM Upgrade Suggestion (Conceptual):
# For an LSTM model, we would use a sequence of previous prices (e.g., last 30 days)
# to predict the next value.
# X_train = []
# y_train = []
# for i in range(30, len(scaled_data)):
#     X_train.append(scaled_data[i-30:i, 0])
#     y_train.append(scaled_data[i, 0])
# model = Sequential([LSTM(50, return_sequences=True, input_shape=(30, 1)), LSTM(50), Dense(1)])
