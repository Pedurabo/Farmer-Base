from flask import Flask, request, jsonify
from credit_scorer import CreditScorer
import os

app = Flask(__name__)
scorer = CreditScorer()

@app.route('/credit-score', methods=['GET'])
def get_credit_score():
    """
    API Endpoint to retrieve the credit score and risk classification for a farmer.
    Usage: /credit-score?farmerId=123
    """
    farmer_id = request.args.get('farmerId')

    if not farmer_id:
        return jsonify({"error": "Missing farmerId parameter"}), 400

    try:
        score_data = scorer.calculate_score(farmer_id)
        return jsonify(score_data)
    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5003))
    app.run(host='0.0.0.0', port=port)
