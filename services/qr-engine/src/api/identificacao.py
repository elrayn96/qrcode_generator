import re
from uuid import uuid4

from fastapi import Request

_FORMATO = re.compile(r"(?:req_)?[0-9a-f]{32}\Z")


def identificar_pedido(request: Request | None = None) -> str:
    if request is not None:
        valores = request.headers.getlist("x-request-id")
        if len(valores) == 1 and _FORMATO.fullmatch(valores[0]):
            return valores[0]
    return f"req_{uuid4().hex}"
