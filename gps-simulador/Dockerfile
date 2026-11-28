FROM python:3.12-alpine
WORKDIR /app
RUN pip install --no-cache-dir pika==1.3.2
COPY gps_simulador.py test_gps_simulador.py ./
RUN python -m unittest -q test_gps_simulador
ENV PYTHONUNBUFFERED=1
USER nobody
CMD ["python", "gps_simulador.py"]
