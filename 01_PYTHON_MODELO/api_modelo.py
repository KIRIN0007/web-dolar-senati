"""API local del modelo didáctico de conversión."""
from math import isfinite
from pathlib import Path

import joblib
from flask import Flask, request


def crear_app():
    app = Flask(__name__)
    ruta = Path(__file__).with_name("modelo_dolar.joblib")
    modelo = joblib.load(ruta)

    @app.get("/predecir")
    def predecir():
        soles = request.args.get("soles", type=float)
        if soles is None or not isfinite(soles) or soles < 0:
            return "Ingrese un monto finito mayor o igual que cero.", 400

        dolares = max(0.0, float(modelo.predict([[soles]])[0]))
        return f"{dolares:.2f}", 200, {"Content-Type": "text/plain; charset=utf-8"}

    return app


if __name__ == "__main__":
    crear_app().run(host="127.0.0.1", port=5000)

