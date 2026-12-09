"""Inicia Spring e Uvicorn e encerra os dois processos quando o contêiner para."""
import json
import os
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path
from urllib.error import URLError
from urllib.request import ProxyHandler, build_opener


APP = Path(__file__).resolve().parents[1]
PORTA_PYTHON = 8000
PARAR = threading.Event()
HTTP_LOCAL = build_opener(ProxyHandler({}))


def preparar_dados():
    dados = APP / "dados"
    dados.mkdir(exist_ok=True)
    if hasattr(os, "geteuid") and os.geteuid() == 0:
        import pwd

        usuario = pwd.getpwnam("sentinela")
        # O volume do Render é montado antes de iniciar o contêiner.
        os.chown(dados, usuario.pw_uid, usuario.pw_gid)
        os.initgroups(usuario.pw_name, usuario.pw_gid)
        os.setgid(usuario.pw_gid)
        os.setuid(usuario.pw_uid)


def aguardar_python(processo):
    prazo = time.monotonic() + 60
    while not PARAR.is_set() and processo.poll() is None and time.monotonic() < prazo:
        try:
            with HTTP_LOCAL.open(f"http://127.0.0.1:{PORTA_PYTHON}/saude", timeout=1) as resposta:
                if json.load(resposta).get("status") == "ok":
                    return True
        except (URLError, TimeoutError, ValueError):
            pass
        PARAR.wait(0.25)
    return False


def encerrar(processos):
    for processo in processos:
        if processo.poll() is None:
            processo.terminate()
    prazo = time.monotonic() + 20
    for processo in processos:
        try:
            processo.wait(timeout=max(0, prazo - time.monotonic()))
        except subprocess.TimeoutExpired:
            processo.kill()
            processo.wait()


def principal():
    preparar_dados()
    porta_spring = os.environ.get("PORT", "10000")
    if porta_spring == str(PORTA_PYTHON):
        raise SystemExit("A porta 8000 é reservada para a API Python interna.")
    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, lambda *_: PARAR.set())

    processos = []
    try:
        segredos_spring = {"GROQ_API_KEY", "SENTINELA_JWT_SECRET", "SENTINELA_ANALISTA_BOOTSTRAP_KEY"}
        python = subprocess.Popen(
            [sys.executable, "-m", "uvicorn", "api:app", "--host", "127.0.0.1",
             "--port", str(PORTA_PYTHON)],
            cwd=APP / "ml",
            env={chave: valor for chave, valor in os.environ.items() if chave not in segredos_spring},
        )
        processos.append(python)
        if not aguardar_python(python):
            if PARAR.is_set():
                return 0
            print("A API Python não ficou disponível.", file=sys.stderr)
            return 1

        spring = subprocess.Popen(
            ["java", "-jar", str(APP / "app.jar")],
            cwd=APP,
            env={**os.environ, "SERVER_PORT": porta_spring},
        )
        processos.append(spring)
        while not PARAR.wait(0.5):
            for nome, processo in (("Spring", spring), ("Python", python)):
                codigo = processo.poll()
                if codigo is not None:
                    print(f"{nome} encerrou com código {codigo}.", file=sys.stderr)
                    return 1
        return 0
    finally:
        encerrar(processos)


if __name__ == "__main__":
    raise SystemExit(principal())
