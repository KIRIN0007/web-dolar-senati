#!/usr/bin/env bash
set -euo pipefail

api_pid=
web_pid=
cleanup() {
    if [[ -n "$web_pid" ]]; then kill "$web_pid" 2>/dev/null || true; fi
    if [[ -n "$api_pid" ]]; then kill "$api_pid" 2>/dev/null || true; fi
    wait || true
}
trap cleanup EXIT
trap 'exit 143' TERM
trap 'exit 130' INT

gunicorn --workers 1 --threads 2 --bind 127.0.0.1:5000 \
    --worker-tmp-dir /tmp --no-control-socket --preload 'api_modelo:crear_app()' &
api_pid=$!

java -Xms32m -Xmx176m -XX:+UseSerialGC -XX:ActiveProcessorCount=2 \
    -jar /app/web.jar "--server.port=${PORT:-10000}" \
    --server.address=0.0.0.0 --server.tomcat.threads.max=16 \
    --spring.thymeleaf.cache=true &
web_pid=$!

if wait -n "$api_pid" "$web_pid"; then
    echo "Un servicio del conversor terminó." >&2
fi
exit 1
