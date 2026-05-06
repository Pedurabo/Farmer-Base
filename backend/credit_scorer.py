import pandas as pd
import numpy as np
from datetime import datetime, timedelta
import firebase_admin
from firebase_admin import firestore

class CreditScorer:
    def __init__(self):
        # Assumes firebase_admin is initialized elsewhere
        self.db = firestore.client()

    def get_farmer_metrics(self, farmer_id):
        """
        Gathers raw performance data for a farmer from Firestore.
        """
        # 1. Fetch all orders for this farmer
        orders_ref = self.db.collection('orders').where('farmerId', '==', farmer_id).get()
        orders = [doc.to_dict() for doc in orders_ref]

        if not orders:
            return None

        df_orders = pd.DataFrame(orders)

        # 2. Completed Orders Count
        completed_orders = df_orders[df_orders['status'] == 'delivered']
        n_completed = len(completed_orders)

        # 3. Delivery Success Rate
        total_assigned = len(df_orders[df_orders['status'].isin(['delivered', 'cancelled', 'returned'])])
        success_rate = n_completed / total_assigned if total_assigned > 0 else 0.0

        # 4. Payment Reliability
        # Ratio of orders that reached 'paid' status vs total delivered
        paid_orders = len(completed_orders[completed_orders['paymentStatus'] == 'paid'])
        payment_reliability = paid_orders / n_completed if n_completed > 0 else 0.0

        # 5. Earnings Consistency (Last 6 months)
        six_months_ago = datetime.now() - timedelta(days=180)
        # Ensure timestamp is datetime
        completed_orders['dt'] = pd.to_datetime(completed_orders['timestamp'])
        recent_earnings = completed_orders[completed_orders['dt'] >= six_months_ago]

        monthly_earnings = recent_earnings.resample('M', on='dt')['totalPrice'].sum()

        consistency_score = 1.0
        if len(monthly_earnings) >= 3:
            # Using 1 - Coefficient of Variation as a proxy for consistency
            cv = monthly_earnings.std() / monthly_earnings.mean() if monthly_earnings.mean() > 0 else 1.0
            consistency_score = max(0, 1 - cv)
        elif n_completed < 3:
            consistency_score = 0.5 # Default for new users

        return {
            "n_completed": n_completed,
            "success_rate": success_rate,
            "payment_reliability": payment_reliability,
            "consistency_score": consistency_score
        }

    def calculate_score(self, farmer_id):
        metrics = self.get_farmer_metrics(farmer_id)
        if not metrics:
            return {
                "farmerId": farmer_id,
                "score": 0,
                "riskLevel": "High Risk",
                "reason": "No transaction history found."
            }

        # Weighting Logic (Total 100)
        # 1. Volume (30 pts): Maxed at 50 orders
        volume_score = min(metrics['n_completed'] / 50.0, 1.0) * 30

        # 2. Success Rate (30 pts)
        sr_score = metrics['success_rate'] * 30

        # 3. Payment Reliability (20 pts)
        pr_score = metrics['payment_reliability'] * 20

        # 4. Consistency (20 pts)
        consist_score = metrics['consistency_score'] * 20

        total_score = volume_score + sr_score + pr_score + consist_score

        # Classification
        if total_score > 75:
            risk = "Low Risk"
        elif total_score > 45:
            risk = "Medium Risk"
        else:
            risk = "High Risk"

        return {
            "farmerId": farmer_id,
            "score": round(total_score, 1),
            "riskLevel": risk,
            "metrics": {
                "completedOrders": metrics['n_completed'],
                "successRate": f"{round(metrics['success_rate']*100, 1)}%",
                "paymentReliability": f"{round(metrics['payment_reliability']*100, 1)}%",
                "consistency": round(metrics['consistency_score'], 2)
            },
            "recommendation": self._get_recommendation(risk)
        }

    def _get_recommendation(self, risk):
        if risk == "Low Risk":
            return "Eligible for low-interest production loans and advanced equipment financing."
        if risk == "Medium Risk":
            return "Eligible for standard input financing with proof of collateral."
        return "Not eligible for credit. Suggest participating in financial literacy workshops and completing more orders."
