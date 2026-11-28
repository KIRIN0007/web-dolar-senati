"""Inicia los dos servicios locales del conversor de Semana 15."""

import argparse
import os
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import tempfile
import time
from http.client import HTTPConnection
import webbrowser


RAIZ = Path(__file__).resolve().parent
PYTHON_MODELO = RAIZ / "01_PYTHON_MODELO"
SPRING = RAIZ / "web-dolar-senati"
JAR = RAIZ / "web-dolar-senati.jar"
HOST = "127.0.0.1"
PUERTO_PYTHON = 5000
PUERTO_JAVA = 8080


def buscar_java():
    casa_java = os.environ.get("JAVA_HOME")
    if casa_java:
        java = Path(casa_java) / "bin" / "java.exe"
        if java.is_file():
            return str(java)
    java = shutil.which("java")
    if java:
        return java
    raise RuntimeError("Instala Java 21 o configura JAVA_HOME con la carpeta del JDK 21.")


def encontrar_jar():
    if JAR.is_file():
        return JAR

    print("Compilando la aplicación con Maven...", flush=True)
    maven = shutil.which("mvn.cmd") or str(SPRING / "mvnw.cmd")
    subprocess.run([maven, "-q", "package"], cwd=SPRING, check=True)
    jars = list((SPRING / "target").glob("web-dolar-senati-*.jar"))
    if len(jars) != 1:
        raise RuntimeError("No se encontró un único JAR del conversor en target.")
    return jars[0]


def comprobar_puerto(puerto):
    with socket.socket() as conexion:
        if hasattr(socket, "SO_EXCLUSIVEADDRUSE"):
            conexion.setsockopt(socket.SOL_SOCKET, socket.SO_EXCLUSIVEADDRUSE, 1)
        try:
            conexion.bind((HOST, puerto))
        except OSError as error:
            raise RuntimeError(f"El puerto local {puerto} está ocupado o bloqueado.") from error


def esperar_http(proceso, puerto, ruta, servicio):
    limite = time.monotonic() + 45
    while time.monotonic() < limite:
        codigo = proceso.poll()
        if codigo is not None:
            raise RuntimeError(f"{servicio} terminó con el código {codigo}.")

        conexion = HTTPConnection(HOST, puerto, timeout=1)
        try:
            conexion.request("GET", ruta)
            respuesta = conexion.getresponse()
            if respuesta.status == 200:
                return
        except OSError:
            pass
        finally:
            conexion.close()
        time.sleep(0.35)
    raise RuntimeError(f"{servicio} no respondió en el puerto {puerto}.")


def cerrar(proceso):
    if proceso.poll() is None:
        proceso.terminate()
        try:
            proceso.wait(timeout=4)
        except subprocess.TimeoutExpired:
            proceso.kill()
            proceso.wait()


def iniciar(abrir_navegador):
    comprobar_puerto(PUERTO_PYTHON)
    comprobar_puerto(PUERTO_JAVA)
    java = buscar_java()
    jar = encontrar_jar()
    procesos = []
    with tempfile.TemporaryDirectory(prefix="senati-conversor-") as temporal:
        trabajo = Path(temporal)
        for nombre in ("api_modelo.py", "entrenar_modelo.py"):
            shutil.copyfile(PYTHON_MODELO / nombre, trabajo / nombre)

        print("Entrenando el modelo local...", flush=True)
        subprocess.run([sys.executable, "-B", "entrenar_modelo.py"], cwd=trabajo, check=True)

        try:
            api = subprocess.Popen([sys.executable, "-B", "api_modelo.py"], cwd=trabajo)
            procesos.append(api)
            esperar_http(api, PUERTO_PYTHON, "/predecir?soles=0", "Python")

            web = subprocess.Popen([
                java, "-jar", str(jar),
                f"--server.address={HOST}", f"--server.port={PUERTO_JAVA}",
            ], cwd=RAIZ)
            procesos.append(web)
            esperar_http(web, PUERTO_JAVA, "/dolar", "Java")

            enlace = f"http://{HOST}:{PUERTO_JAVA}/dolar"
            print(f"\nConversor disponible en {enlace}\nPresiona Ctrl+C para cerrar.\n", flush=True)
            if abrir_navegador:
                webbrowser.open(enlace)

            while all(proceso.poll() is None for proceso in procesos):
                time.sleep(0.4)
            raise RuntimeError("Uno de los servicios terminó. Revisa los mensajes de esta ventana.")
        finally:
            for proceso in reversed(procesos):
                cerrar(proceso)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sin-navegador", action="store_true")
    opciones = parser.parse_args()
    try:
        iniciar(not opciones.sin_navegador)
    except KeyboardInterrupt:
        print("\nConversor cerrado.")
    except subprocess.CalledProcessError as error:
        print(f"\nNo se pudo completar el arranque: {error}", file=sys.stderr)
        print("Verifica Java 21 y las dependencias de 01_PYTHON_MODELO/requirements.txt.", file=sys.stderr)
        return 1
    except (OSError, RuntimeError) as error:
        print(f"\nNo se pudo completar el arranque: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
