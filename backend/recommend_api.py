from flask import Flask, request, jsonify
from crop_recommender import CropRecommender
import os

app = Flask(__name__)
recommender = CropRecommender()

@app.route('/recommend-crops', methods=['GET'])
def recommend_crops():
    """
    API Endpoint to recommend crops based on region and real-time market data.
    Usage: /recommend-crops?region=wakiso
    """
    region = request.args.get('region')

    if not region:
        return jsonify({"error": "Missing region parameter"}), 400

    try:
        recommendations = recommender.recommend(region.lower())
        return jsonify({
            "region": region,
            "month": datetime.now().strftime("%B"),
            "recommendations": recommendations
        })
    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == '__main__':
    from datetime import datetime
    port = int(os.environ.get('PORT', 5002))
    app.run(host='0.0.0.0', port=port)
