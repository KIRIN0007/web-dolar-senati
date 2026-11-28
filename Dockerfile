FROM maven:3.10.2-eclipse-temurin-21-noble AS build
WORKDIR /src
COPY web-dolar-senati/pom.xml .
COPY web-dolar-senati/src ./src
RUN mvn -B -ntp package && cp target/web-dolar-senati-*.jar /web.jar

FROM eclipse-temurin:21-jre-noble AS jre

FROM python:3.14.10-slim-trixie
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    JAVA_HOME=/opt/java/openjdk \
    OPENBLAS_NUM_THREADS=1 \
    OMP_NUM_THREADS=1
ENV PATH="${JAVA_HOME}/bin:${PATH}"

RUN apt-get update \
    && apt-get install -y --no-install-recommends libstdc++6 zlib1g \
    && rm -rf /var/lib/apt/lists/*
COPY --from=jre /opt/java/openjdk /opt/java/openjdk
RUN java -version
WORKDIR /app
COPY 01_PYTHON_MODELO/requirements.txt requirements-render.txt /app/
RUN pip install --no-cache-dir --only-binary=:all: -r requirements.txt -r requirements-render.txt
COPY 01_PYTHON_MODELO/api_modelo.py 01_PYTHON_MODELO/entrenar_modelo.py /app/
RUN python entrenar_modelo.py
COPY --from=build /web.jar /app/web.jar
COPY start-render.sh /app/
USER 10001:10001
EXPOSE 10000
CMD ["bash", "/app/start-render.sh"]
