# syntax=docker/dockerfile:1
FROM maven:3.10.2-eclipse-temurin-21-noble AS build-spring
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress -Dmaven.test.skip=true package \
    && cp target/sentinelabank-*.jar /build/app.jar

FROM eclipse-temurin:21-jre-noble
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 python3-venv \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 sentinela \
    && useradd --uid 10001 --gid 10001 --create-home --no-log-init sentinela

COPY ml/requirements.txt /app/ml/requirements.txt
RUN python3 -m venv /opt/venv \
    && /opt/venv/bin/python -m pip install --no-cache-dir -r /app/ml/requirements.txt

COPY --from=build-spring /build/app.jar /app/app.jar
COPY ml/api.py ml/atributos.py ml/treinar_modelo.py /app/ml/
COPY ml/dados/transacoes_equipe_11.csv /app/ml/dados/
COPY docker/start.py /app/docker/start.py

ENV SERVER_ADDRESS=0.0.0.0 \
    SENTINELA_ML_URL=http://127.0.0.1:8000 \
    SENTINELA_ML_HABILITADO=true \
    SPRING_DATASOURCE_URL=jdbc:h2:file:/app/dados/sentinelabank \
    SPRING_JPA_SHOW_SQL=false \
    PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    OPENBLAS_NUM_THREADS=1 \
    OMP_NUM_THREADS=1

EXPOSE 10000
CMD ["/opt/venv/bin/python", "/app/docker/start.py"]
