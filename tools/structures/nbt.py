"""NBT mínimo (formato binário do Minecraft) em Python puro, sem dependências.

Usado pelos scripts de estrutura para gerar e conferir arquivos `.nbt` de templates.
Mapeamento de tipos ao escrever:
  dict -> Compound · str -> String · int -> Int · float -> Double · list -> List (tipo do 1º item)
  Byte(v) -> Byte (ex.: booleanos do Minecraft, como PersistenceRequired)
"""
import gzip
import io
import struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class Byte(int):
    """Inteiro que deve ser gravado como tag Byte (1 byte)."""


def _tag_type(value):
    if isinstance(value, Byte):
        return BYTE
    if isinstance(value, bool):
        raise TypeError("use Byte(0|1) para booleanos")
    if isinstance(value, int):
        return INT
    if isinstance(value, float):
        return DOUBLE
    if isinstance(value, str):
        return STRING
    if isinstance(value, list):
        return LIST
    if isinstance(value, dict):
        return COMPOUND
    raise TypeError(f"tipo sem tag NBT: {type(value)!r}")


def _write_string(out, s):
    data = s.encode("utf-8")
    out.write(struct.pack(">H", len(data)))
    out.write(data)


def _write_payload(out, value):
    t = _tag_type(value)
    if t == BYTE:
        out.write(struct.pack(">b", value))
    elif t == INT:
        out.write(struct.pack(">i", value))
    elif t == DOUBLE:
        out.write(struct.pack(">d", value))
    elif t == STRING:
        _write_string(out, value)
    elif t == LIST:
        if not value:
            out.write(struct.pack(">bi", END, 0))
            return
        item_type = _tag_type(value[0])
        if any(_tag_type(v) != item_type for v in value):
            raise TypeError("lista NBT com tipos misturados")
        out.write(struct.pack(">bi", item_type, len(value)))
        for v in value:
            _write_payload(out, v)
    elif t == COMPOUND:
        for key, v in value.items():
            out.write(struct.pack(">b", _tag_type(v)))
            _write_string(out, key)
            _write_payload(out, v)
        out.write(struct.pack(">b", END))


def dumps(root: dict) -> bytes:
    """Serializa o compound raiz (nome vazio) e compacta com gzip determinístico (mtime=0)."""
    raw = io.BytesIO()
    raw.write(struct.pack(">b", COMPOUND))
    _write_string(raw, "")
    _write_payload(raw, root)
    out = io.BytesIO()
    with gzip.GzipFile(fileobj=out, mode="wb", mtime=0) as gz:
        gz.write(raw.getvalue())
    return out.getvalue()


def loads(data: bytes):
    """Lê um `.nbt` gzip e devolve o compound raiz (Byte vira Byte; demais ints viram int)."""
    f = io.BytesIO(gzip.decompress(data))

    def unpack(fmt):
        size = struct.calcsize(fmt)
        return struct.unpack(">" + fmt, f.read(size))[0]

    def string():
        return f.read(unpack("H")).decode("utf-8")

    def payload(t):
        if t == BYTE:
            return Byte(unpack("b"))
        if t == SHORT:
            return unpack("h")
        if t == INT:
            return unpack("i")
        if t == LONG:
            return unpack("q")
        if t == FLOAT:
            return unpack("f")
        if t == DOUBLE:
            return unpack("d")
        if t == BYTE_ARRAY:
            return list(f.read(unpack("i")))
        if t == STRING:
            return string()
        if t == LIST:
            item_type = unpack("b")
            n = unpack("i")
            return [payload(item_type) for _ in range(n)] if item_type != END else []
        if t == COMPOUND:
            d = {}
            while True:
                tt = unpack("b")
                if tt == END:
                    return d
                key = string()  # a chave vem ANTES do valor no arquivo
                d[key] = payload(tt)
        if t == INT_ARRAY:
            return [unpack("i") for _ in range(unpack("i"))]
        if t == LONG_ARRAY:
            return [unpack("q") for _ in range(unpack("i"))]
        raise ValueError(f"tag desconhecida: {t}")

    if unpack("b") != COMPOUND:
        raise ValueError("raiz não é compound")
    string()
    return payload(COMPOUND)
