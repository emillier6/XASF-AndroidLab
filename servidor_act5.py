import socket
import threading
import random
from datetime import datetime

HOST = "0.0.0.0"
PORT = 5000

# Estado global del sistema
actuador = 0


# ---------------------------------------------------
# Genera temperatura simulada
# ---------------------------------------------------
def obtener_temperatura():
    return round(random.uniform(21.0, 29.5), 1)


# ---------------------------------------------------
# Imprimir logs bonitos
# ---------------------------------------------------
def log(msg):
    hora = datetime.now().strftime("%H:%M:%S")
    print(f"[{hora}] {msg}")


# ---------------------------------------------------
# Gestionar cliente
# ---------------------------------------------------
def manejar_cliente(conn, addr):
    global actuador

    ip = addr[0]
    puerto = addr[1]

    log(f"Cliente conectado: {ip}:{puerto}")

    try:
        data = conn.recv(1024).decode().strip()

        log(f"Comando recibido: {data}")

        respuesta = "ERROR"

        if data == "PING":
            respuesta = "PONG"

        elif data == "GET TEMP":
            temp = obtener_temperatura()
            respuesta = f"TEMP={temp}"

        elif data == "SET ACT 1":
            actuador = 1
            respuesta = "OK ACT=1"

        elif data == "SET ACT 0":
            actuador = 0
            respuesta = "OK ACT=0"

        elif data == "GET ACT":
            respuesta = f"ACT={actuador}"

        conn.send((respuesta + "\n").encode())

        log(f"Respuesta enviada: {respuesta}")

    except Exception as e:
        log(f"Error: {e}")

    finally:
        conn.close()
        log(f"Cliente desconectado: {ip}:{puerto}")
        print("-" * 50)


# ---------------------------------------------------
# Servidor principal
# ---------------------------------------------------
def iniciar_servidor():
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)

    server.bind((HOST, PORT))
    server.listen(5)

    print("=" * 50)
    print(" SERVIDOR IoT INICIADO ")
    print("=" * 50)
    print(f"Escuchando en puerto {PORT}")
    print("Esperando conexiones...\n")

    while True:
        conn, addr = server.accept()

        hilo = threading.Thread(
            target=manejar_cliente,
            args=(conn, addr)
        )

        hilo.start()


# ---------------------------------------------------
if __name__ == "__main__":
    iniciar_servidor()