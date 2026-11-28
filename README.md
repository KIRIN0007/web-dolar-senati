# Conversor recursivo de soles a dólares

**Artificial Intelligence with Machine Learning in Java (Oracle)**  
SENATI · PIAD-428 · Tarea 09 · HT-02

El producto de la Semana 15 convierte montos individuales y lotes de hasta 20 montos. En el modo por lotes, Java divide las entradas en dos mitades, consulta el modelo Python para cada monto y reúne los subtotales. La interfaz muestra las conversiones y la traza de la recursividad.

La tasa de S/ 3,75 por dólar es ficticia y se usa para la práctica.

## Ejecución en Windows

Con Java 21 y Python 3.14 instalados, ejecuta estos comandos desde la raíz del proyecto.

~~~powershell
python -m pip install -r 01_PYTHON_MODELO/requirements.txt
~~~

Abre **Iniciar conversor.cmd**. El lanzador compila la aplicación si hace falta, vuelve a entrenar el modelo, inicia Java y Python y abre el navegador. En **Conversión por lotes**, selecciona **Cargar ejemplo** y **Convertir lote**. El ejemplo suma S/ 750,00 y obtiene US$ 200,00 en siete pasos.

## Despliegue en Render

El Dockerfile compila la web en Java 21 y entrena el modelo en Python. Un servicio web aloja la interfaz Spring Boot y la API Flask. Java recibe las solicitudes públicas en el puerto configurado por Render. Flask escucha en la red local del contenedor.

La aplicación está disponible en la ruta `/dolar`.
