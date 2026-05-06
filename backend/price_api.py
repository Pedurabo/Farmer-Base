from flask import Flask, request, jsonify
from price_predictor import PricePredictor
import os

app = Flask(__name__)
predictor = PricePredictor()

@app.route('/predict-price', methods=['GET'])
def predict_price():
    """
    API Endpoint to predict future prices for a product in a region.
    Usage: /predict-price?product=maize&region=kampala
    """
    product = request.args.get('product')
    region = request.args.get('region')

    if not product or not region:
        return jsonify({"error": "Missing product or region parameters"}), 400

    try:
        prediction = predictor.predict(product.lower(), region.lower())
        return jsonify(prediction)
    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == '__main__':
    # Run the Flask app
    port = int(os.environ.get('PORT', 5001))
    app.run(host='0.0.0.0', port=port)
