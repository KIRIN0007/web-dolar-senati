"""Entrena la regresión lineal con un tipo de cambio ficticio de S/ 3,75."""
from pathlib import Path

import joblib
from sklearn.linear_model import LinearRegression


def main():
    # Pares sintéticos. Cada S/ 75 equivale a US$ 20 en el ejemplo.
    soles = [[75 * i] for i in range(1, 11)]
    dolares = [20 * i for i in range(1, 11)]
    modelo = LinearRegression().fit(soles, dolares)

    ruta = Path(__file__).with_name("modelo_dolar.joblib")
    joblib.dump(modelo, ruta)
    print(f"Modelo guardado: {ruta.name}")
    print(f"S/ 150 equivalen a US$ {modelo.predict([[150]])[0]:.2f}")


if __name__ == "__main__":
    main()

