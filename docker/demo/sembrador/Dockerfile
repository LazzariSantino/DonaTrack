FROM python:3.12-alpine
WORKDIR /app
COPY sembrador/requirements.txt ./
RUN apk add --no-cache tzdata && pip install --no-cache-dir -r requirements.txt
COPY insignias /demo/insignias
COPY fotos /demo/fotos
COPY sembrador/*.py ./
RUN python -m unittest -q test_cliente test_datos test_base test_fechas test_fotos
ENV PYTHONUNBUFFERED=1
USER nobody
CMD ["python", "sembrador.py"]
