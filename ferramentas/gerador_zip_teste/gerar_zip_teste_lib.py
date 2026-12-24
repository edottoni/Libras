#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Gerador do ZIP de teste do app Lib.

Cria um ZIP no mesmo formato que o app exporta (manifesto.json + TXT + mídias), cheio de dados fictícios,
para testar IMPORTAR, a permanência dos dados, listas grandes, busca, prática, gramática e teoria.
Tudo é inventado: as fotos e os vídeos são imagens geradas (palavra sobre um fundo colorido), não sinais reais.

Requisitos: Python 3.9+, `pip install pillow numpy` e o programa `ffmpeg` no PATH (só para os vídeos).

Exemplos
  python gerar_zip_teste_lib.py                              # perfil medio (uns 200 MB)
  python gerar_zip_teste_lib.py --perfil pequeno             # uns 50 MB
  python gerar_zip_teste_lib.py --perfil grande              # 1,3 GB ou mais
  python gerar_zip_teste_lib.py --perfil grande --alvo-mb 3000   # 3 GB

Dentro do ZIP (mesmo padrão do exportador do app):
  manifesto.json                                   tamanho e SHA-256 de cada mídia
  Lib - Teste completo/<Exercicio>.txt             exercícios ([Pergunta], [correta], [1errada], [1dica], [E1])
  Lib - Teste completo/media/<Exercicio>/E1.jpg    mídias das questões
  Lib - Teste completo/Sinais de teste/sinais.txt  sinais (TXT versão 2) + midias/<sinal [id]>/<sinal>ftmed1.jpg ...
  Lib - Teste completo/Gramatica de teste/__gramatica__/gramatica.txt   (+ miniaturas)
  Lib - Teste completo/<pasta>/teoria.txt          blocos de teoria (+ miniaturas)
"""
import argparse
import colorsys
import hashlib
import io
import os
import random
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata
import uuid
import zipfile

try:
    import numpy as np
    from PIL import Image, ImageDraw, ImageFont
except ImportError:  # pragma: no cover
    sys.exit("Instale as dependências:  pip install pillow numpy")

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib_dados import (CLASS_CODE, CLASS_LABEL, COMPOSTOS, FATOS, MATERIAL_TEXTOS, VOCAB)  # noqa: E402

CURSO = "Lib - Teste completo"
FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    "C:/Windows/Fonts/arialbd.ttf", "C:/Windows/Fonts/segoeuib.ttf",
    "/System/Library/Fonts/Supplemental/Arial Bold.ttf", "/Library/Fonts/Arial Bold.ttf",
]


# ============================================================ utilidades de formato (iguais ao app)
def esc_text(s):
    return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")


def esc_item(s):
    return esc_text(s).replace(";", "\\;")


def join_list(items):
    return ";".join(esc_item(i) for i in items)


def one_line(s):
    return re.sub(r"\s*[\r\n]+\s*", " ", s).strip()


def norm(s):
    nfd = unicodedata.normalize("NFD", s.strip().lower())
    return "".join(c for c in nfd if unicodedata.category(c) != "Mn")


def base_name(name):
    b = "".join(c for c in norm(name) if ("a" <= c <= "z") or c.isdigit())
    return (b or "sinal")[:60]


def sanitize(name, fallback):
    s = re.sub(r'[\\/:*?"<>|\x00-\x1f]', " ", name)
    s = re.sub(r"\s+", " ", s).strip(" .")
    return s or fallback


def new_id():
    return str(uuid.uuid4())


def rich_code(lines):
    """lines: [(diretiva, [(estilos, texto), ...])]  ->  código LIBTEXTO=1."""
    out = ["[LIBTEXTO=1]"]
    for directive, runs in lines:
        d = "[#%s]" % directive if directive else ""
        body = ""
        for styles, text in runs:
            st = "[" + "+".join(styles) + "]" if styles else ""
            body += st + '"' + text.replace("\\", "\\\\").replace('"', '\\"') + '"'
        out.append(d + body)
    return "\n".join(out)


def youtube_id(rnd):
    alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-"
    return "".join(rnd.choice(alphabet) for _ in range(11))


# ============================================================ mídia
_font_path = next((p for p in FONT_CANDIDATES if os.path.exists(p)), None)


def _font(size):
    try:
        return ImageFont.truetype(_font_path, size) if _font_path else ImageFont.load_default()
    except Exception:
        return ImageFont.load_default()


def make_photo(word, hue_seed, seed, size=512, quality=84):
    """JPEG com gradiente, ruído e a palavra no centro. Cada chamada gera bytes diferentes."""
    rs = np.random.RandomState(seed % (2 ** 31))
    rnd = random.Random(seed)
    h = (hue_seed * 0.071 + rnd.random() * 0.06) % 1.0
    c1 = np.array([int(255 * x) for x in colorsys.hsv_to_rgb(h, 0.55, 0.9)], dtype=np.float32)
    c2 = np.array([int(255 * x) for x in colorsys.hsv_to_rgb((h + 0.14) % 1.0, 0.65, 0.42)], dtype=np.float32)
    t = np.linspace(0, 1, size, dtype=np.float32)
    grad = (t[:, None, None] * 0.5 + t[None, :, None] * 0.5)
    arr = c1[None, None, :] * (1 - grad) + c2[None, None, :] * grad
    arr = arr + rs.randint(-16, 16, (size, size, 3))
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    for _ in range(5):
        r = rnd.randint(size // 12, size // 4)
        x, y = rnd.randint(0, size), rnd.randint(0, size)
        d.ellipse([x - r, y - r, x + r, y + r], outline=(255, 255, 255), width=3)
    fs = int(size * 0.2)
    font = _font(fs)
    while fs > 14:
        box = d.textbbox((0, 0), word, font=font)
        if box[2] - box[0] <= size * 0.86:
            break
        fs -= 4
        font = _font(fs)
    box = d.textbbox((0, 0), word, font=font)
    x = (size - (box[2] - box[0])) // 2 - box[0]
    y = (size - (box[3] - box[1])) // 2 - box[1]
    d.text((x + 3, y + 3), word, font=font, fill=(0, 0, 0))
    d.text((x, y), word, font=font, fill=(255, 255, 255))
    buf = io.BytesIO()
    img.save(buf, "JPEG", quality=quality)
    return buf.getvalue()


def make_thumb(title, seed):
    return make_photo(title[:22], seed, seed + 7, size=320, quality=80)


class Video:
    def __init__(self, path):
        self.path = path
        self.size = os.path.getsize(path)
        h = hashlib.sha256()
        with open(path, "rb") as f:
            for chunk in iter(lambda: f.read(1 << 20), b""):
                h.update(chunk)
        self.sha = h.hexdigest()


def make_video_templates(tmp, ffmpeg, count, heavy_count, log):
    light, heavy = [], []
    if not ffmpeg:
        log("AVISO: ffmpeg não encontrado; o ZIP sai SEM vídeos.")
        return light, heavy

    def run(name, size, rate, secs, crf, noise, hue):
        out = os.path.join(tmp, name)
        src = "testsrc2=size=%s:rate=%d,hue=h=%d,noise=alls=%d:allf=t" % (size, rate, hue, noise)
        cmd = [ffmpeg, "-y", "-loglevel", "error", "-f", "lavfi", "-i", src, "-t", str(secs), "-c:v", "libx264",
               "-preset", "veryfast", "-crf", str(crf), "-pix_fmt", "yuv420p", "-an", "-movflags", "+faststart", out]
        subprocess.run(cmd, check=True)
        return Video(out)

    for k in range(count):
        light.append(run("leve%02d.mp4" % k, "480x270", 15, 3, 30, 22, (k * 17) % 360))
    for k in range(heavy_count):
        heavy.append(run("pesado%02d.mp4" % k, "1280x720", 24, 5, 24, 10 + (k % 5), (k * 41) % 360))
    log("Vídeos-modelo: %d leves (%.1f MB no total), %d pesados (%.1f MB)" % (
        len(light), sum(v.size for v in light) / 1e6, len(heavy), sum(v.size for v in heavy) / 1e6))
    return light, heavy


# ============================================================ pacote ZIP
class Pacote:
    def __init__(self, path):
        self.zf = zipfile.ZipFile(path, "w", allowZip64=True)
        self.files = []  # (caminho, tamanho, sha256)
        self.dirs = set()
        self.total = 0
        self.counts = {"sinais": 0, "midias": 0, "exercicios": 0, "questoes": 0, "gram_questoes": 0, "teoria": 0}

    def dir(self, p):
        key = p.rstrip("/") + "/"
        if key in self.dirs:
            return
        self.dirs.add(key)
        self.zf.writestr(key, b"")

    def text(self, p, s):
        data = s.encode("utf-8")
        self.zf.writestr(p, data, compress_type=zipfile.ZIP_DEFLATED)
        self.total += len(data)

    def blob(self, p, data):
        self.zf.writestr(p, data, compress_type=zipfile.ZIP_STORED)
        self.files.append((p, len(data), hashlib.sha256(data).hexdigest()))
        self.total += len(data)
        self.counts["midias"] += 1

    def video(self, p, v):
        self.zf.write(v.path, p, compress_type=zipfile.ZIP_STORED)
        self.files.append((p, v.size, v.sha))
        self.total += v.size
        self.counts["midias"] += 1

    def close(self):
        iso = "2026-01-01T00:00:00Z"
        sb = ["{\n", '"formato":"ESTUDOS_BACKUP",\n', '"versaoEsquema":4,\n', '"versaoApp":"0.8.0",\n',
              '"criadoEm":"%s",\n' % iso, '"cursos":1,\n', '"exercicios":%d,\n' % self.counts["exercicios"],
              '"questoes":%d,\n' % self.counts["questoes"], '"sinais":%d,\n' % self.counts["sinais"],
              '"conjuntosGramatica":0,\n', '"arquivos":[\n']
        for i, (p, size, sha) in enumerate(self.files):
            sb.append('{"caminho":"%s","tamanho":%d,"sha256":"%s"}%s\n' % (
                p.replace("\\", "\\\\").replace('"', '\\"'), size, sha, "," if i < len(self.files) - 1 else ""))
        sb.append("]\n}\n")
        self.zf.writestr("manifesto.json", "".join(sb).encode("utf-8"), compress_type=zipfile.ZIP_DEFLATED)
        self.zf.close()


# ============================================================ sinais
def meaning_texts(word, ctx, cls):
    w = word.lower()
    if cls == "V":
        d = "Sinal que expressa a ação de %s." % w
        ex = ["Eu quero %s agora." % w, "Ontem ela precisou %s." % w]
    elif cls == "A":
        d = "Sinal que descreve algo como %s." % w
        ex = ["O resultado ficou %s." % w, "Ela é muito %s." % w]
    elif cls == "I":
        d = "Expressão usada para dizer “%s”." % w
        ex = ["Ele disse “%s” ao chegar." % w]
    elif cls in ("D", "U", "Q", "P", "C", "R", "K", "O"):
        d = "Sinal de %s, usado no contexto %s." % (w, ctx.lower())
        ex = ["Usei o sinal de %s na conversa." % w, "Na aula de hoje apareceu %s." % w]
    else:
        d = "Sinal que representa “%s” no contexto %s." % (w, ctx.lower())
        ex = ["Eu vi o sinal de %s na aula." % w, "O professor mostrou %s para a turma." % w]
    return d, ex


def build_sign_records(rnd, per_context_limit=None):
    signs = []
    for ci, (ctx, words) in enumerate(VOCAB.items()):
        for word, cls in (words if per_context_limit is None else words[:per_context_limit]):
            d, ex = meaning_texts(word, ctx, cls)
            code = CLASS_CODE[cls]
            meanings = [dict(title=word, definition=d, examples=ex, classes=[code], notes=""
                             if rnd.random() < 0.7 else "Observe a expressão do rosto ao fazer o sinal.")]
            if rnd.random() < 0.10:
                meanings.append(dict(title=word + " (outro sentido)", definition="Segundo sentido de %s." % word.lower(),
                                     examples=["Aqui %s tem outro sentido." % word.lower()],
                                     classes=[CLASS_CODE["V"] if code == 1 else CLASS_CODE["N"]], notes=""))
            if rnd.random() < 0.03:
                meanings.append(dict(title=word + " (uso figurado)", definition="Uso figurado de %s." % word.lower(),
                                     examples=["Falou de %s de modo figurado." % word.lower()], classes=[code], notes=""))
            signs.append(dict(id=new_id(), name=word, ctx=ctx, ci=ci, meanings=meanings, simple=True, comp=[],
                              learned=rnd.random() < 0.45, notes="Sinal fictício para teste." if rnd.random() < 0.3 else "",
                              pastas="", media=[]))
    by_name = {}
    for s in signs:
        by_name.setdefault(s["name"], s)
    made = 0
    for name, comp in COMPOSTOS:
        parts = [by_name.get(c) for c in comp]
        if any(p is None for p in parts):
            continue
        d = "Sinal composto: %s." % " + ".join(c.lower() for c in comp)
        signs.append(dict(id=new_id(), name=name, ctx=parts[0]["ctx"], ci=parts[0]["ci"], simple=False, comp=parts,
                          meanings=[dict(title=name, definition=d, examples=["Eu usei o sinal de %s." % name.lower()],
                                         classes=[1], notes="")],
                          learned=rnd.random() < 0.35, notes="", pastas="", media=[]))
        made += 1
    return signs


def sign_txt(signs, folder_name):
    sb = ["[TIPO_ARQUIVO] SINAIS_LIBRAS\n", "[VERSAO_FORMATO] 2\n", "[NOME_PASTA] %s\n" % esc_text(folder_name), "\n"]
    for n, s in enumerate(signs, 1):
        union = sorted({c for m in s["meanings"] for c in m["classes"]})
        sb.append("[%dsinal] %s\n" % (n, esc_text(s["name"])))
        sb.append("[%dmedia] %s\n" % (n, join_list([m[0] for m in s["media"]])))
        sb.append("[%dsimples] %s\n" % (n, "1" if s["simple"] else "0"))
        sb.append("[%dcomposto] %s\n" % (n, "" if s["simple"] else join_list([p["name"] for p in s["comp"]])))
        sb.append("[%dclassificação] %s\n" % (n, ";".join(str(c) for c in union)))
        sb.append("[%dsignificados] %d\n" % (n, len(s["meanings"])))
        for m in s["meanings"]:
            sb.append("[%dm.nome] %s\n" % (n, esc_text(m["title"])))
            sb.append("[%dm.def] %s\n" % (n, esc_text(m["definition"])))
            for e in m["examples"]:
                sb.append("[%dm.ex] %s\n" % (n, esc_text(e)))
            sb.append("[%dm.cl] %s\n" % (n, ";".join(str(c) for c in sorted(set(m["classes"])))))
            sb.append("[%dm.obs] %s\n" % (n, esc_text(m["notes"])))
        sb.append("[%did] %s\n" % (n, s["id"]))
        sb.append("[%dcomposto_ids] %s\n" % (n, "" if s["simple"] else join_list([p["id"] for p in s["comp"]])))
        sb.append("[%dcontexto] %s\n" % (n, esc_text(s["ctx"])))
        sb.append("[%daprendido] %s\n" % (n, "1" if s["learned"] else "0"))
        sb.append("[%dobservacoes] %s\n" % (n, esc_text(s["notes"])))
        sb.append("[%dpasta] %s\n" % (n, esc_text(folder_name)))
        sb.append("\n")
    return "".join(sb)


def write_signs_folder(pk, base_path, folder_name, signs, rnd, videos, photo_prob2, video_prob, seed0, ctx_hue=True):
    """Gera as mídias de cada sinal e escreve sinais.txt + midias/."""
    path = "%s/%s" % (base_path, folder_name)
    pk.dir(path)
    pk.dir(path + "/midias")
    for k, s in enumerate(signs):
        names = []
        photos = 1 + (1 if rnd.random() < photo_prob2 else 0)
        n_video = 1 if (videos and rnd.random() < video_prob) else 0
        base = base_name(s["name"])
        dirkey = "%s [%s]" % (sanitize(s["name"], "sinal"), s["id"][:8])
        pk.dir("%s/midias/%s" % (path, dirkey))
        for p in range(photos):
            fname = "%sftmed%d.jpg" % (base, p + 1)
            pk.blob("%s/midias/%s/%s" % (path, dirkey, fname), make_photo(s["name"], s["ci"], seed0 + k * 5 + p))
            names.append((fname, "foto"))
        if n_video:
            fname = "%svdmed1.mp4" % base
            pk.video("%s/midias/%s/%s" % (path, dirkey, fname), videos[(k + seed0) % len(videos)])
            names.append((fname, "video"))
        s["media"] = names
    pk.text("%s/sinais.txt" % path, sign_txt(signs, folder_name))
    pk.counts["sinais"] += len(signs)


# ============================================================ exercícios
EXERCICIOS = [
    ("Saudações do dia a dia", ["Saudações", "Perguntas e pronomes"]),
    ("Família e casa", ["Família", "Casa", "Objetos"]),
    ("Escola e estudos", ["Escola", "Tecnologia"]),
    ("Comida e corpo", ["Comida", "Corpo", "Saúde"]),
    ("Animais e natureza", ["Animais", "Natureza"]),
    ("Verbos e ações", ["Verbos do dia a dia", "Tempo"]),
    ("Libras - fatos e leis", []),
    ("Cores e números", ["Cores", "Números", "Roupas"]),
    ("Lugares e transporte", ["Lugares", "Transporte", "Profissões"]),
    ("Emoções e ligações", ["Emoções", "Ligações", "Classificadores"]),
]


def distinct_wrong(rnd, correct, pool, n=3):
    c = norm(correct)
    seen, out = {c}, []
    for x in rnd.sample(pool, len(pool)):
        k = norm(x)
        if k not in seen:
            seen.add(k)
            out.append(x)
        if len(out) == n:
            break
    return out


def build_questions(rnd, signs, contexts, total, fatos_only):
    pool = [s for s in signs if s["ctx"] in contexts and s["simple"]]
    names_all = sorted({s["name"] for s in signs if s["simple"]})
    ctx_all = sorted(VOCAB.keys())
    qs = []
    if fatos_only or not pool:
        for t, correct, wrong, hints in FATOS:
            qs.append(dict(text=t, correct=correct, wrong=wrong, hints=hints, media=None))
        return qs
    kinds = ["sinal", "contexto", "classe", "sinal", "fato", "sinal", "contexto", "sinal"]
    i = 0
    fatos = list(FATOS)
    rnd.shuffle(fatos)
    guard = 0
    while len(qs) < total and guard < total * 20:
        guard += 1
        kind = kinds[i % len(kinds)]
        i += 1
        s = rnd.choice(pool)
        if kind == "sinal":
            wrong = distinct_wrong(rnd, s["name"], names_all)
            qs.append(dict(text="Qual é o nome do sinal mostrado na imagem?", correct=s["name"], wrong=wrong,
                           hints=["Pense no contexto %s." % s["ctx"], "O nome começa com “%s”." % s["name"][0]],
                           media=s))
        elif kind == "contexto":
            wrong = distinct_wrong(rnd, s["ctx"], ctx_all)
            qs.append(dict(text="Em qual contexto aparece o sinal de “%s”?" % s["name"], correct=s["ctx"], wrong=wrong,
                           hints=["O sinal fica numa das pastas de vocabulário."], media=None))
        elif kind == "classe":
            code = s["meanings"][0]["classes"][0]
            others = [CLASS_LABEL[c] for c in CLASS_LABEL if c != code]
            qs.append(dict(text="Qual é a classe gramatical de “%s” (primeiro significado)?" % s["name"],
                           correct=CLASS_LABEL[code], wrong=distinct_wrong(rnd, CLASS_LABEL[code], others),
                           hints=["Pense no que o sinal expressa: coisa, ação ou qualidade."], media=None))
        elif fatos:
            t, correct, wrong, hints = fatos.pop()
            qs.append(dict(text=t, correct=correct, wrong=wrong, hints=hints, media=None))
    return qs


def write_exercise(pk, folder_path, name, signs, contexts, total, rnd, videos, seed0, used_names):
    base = sanitize(name, "Exercício")
    while base.lower() in used_names:
        base += " 2"
    used_names.add(base.lower())
    qs = build_questions(rnd, signs, contexts, total, fatos_only=not contexts)
    lines = []
    support = ("Material de apoio: %s. Estes exercícios são fictícios e servem para testar o app. "
               "Leia a pergunta, observe a imagem (quando houver) e escolha a alternativa.\n"
               "Contextos: %s." % (name, ", ".join(contexts) if contexts else "fatos sobre a Libras"))
    lines.append("[Apoio] %s\n\n" % esc_text(support))
    media_dir = "%s/media/%s" % (folder_path, base)
    pk.dir(media_dir)
    code = 0
    for q in qs:
        code += 1
        if q.get("media") is not None or (code % 7 == 0):
            lines.append("[E%d]\n" % code)
            word = q["media"]["name"] if q.get("media") is not None else q["correct"][:20]
            ci = q["media"]["ci"] if q.get("media") is not None else code
            pk.blob("%s/E%d.jpg" % (media_dir, code), make_photo(word, ci, seed0 + code * 3))
            if code % 5 == 0:
                pk.blob("%s/E%d_2.jpg" % (media_dir, code), make_photo(word + " 2", ci + 3, seed0 + code * 3 + 1))
            if videos and code % 9 == 0:
                pk.video("%s/E%d_3.mp4" % (media_dir, code), videos[(code + seed0) % len(videos)])
        lines.append("[Pergunta] %s\n" % one_line(q["text"]))
        lines.append("[correta] %s\n" % one_line(q["correct"]))
        for i, w in enumerate(q["wrong"], 1):
            lines.append("[%derrada] %s\n" % (i, one_line(w)))
        for i, h in enumerate(q["hints"], 1):
            lines.append("[%ddica] %s\n" % (i, one_line(h)))
        lines.append("\n")
    pk.text("%s/%s.txt" % (folder_path, base), "".join(lines))
    pk.counts["exercicios"] += 1
    pk.counts["questoes"] += len(qs)


# ============================================================ teoria
def theory_txt(blocks, folder_name):
    sb = ["[TIPO_ARQUIVO] TEORIA_LIBRAS\n", "[VERSAO_FORMATO] 1\n", "[NOME_PASTA] %s\n" % esc_text(folder_name), "\n"]
    for b in blocks:
        sb.append("[INICIO_BLOCO] \n")
        sb.append("[ID] %s\n" % b["id"])
        sb.append("[TIPO] %s\n" % b["type"])
        sb.append("[TITULO] %s\n" % esc_text(b["title"]))
        sb.append("[CONTEUDO] %s\n" % esc_text(b.get("content", "")))
        sb.append("[URL] %s\n" % esc_text(b.get("url", "")))
        sb.append("[ID_VIDEO] %s\n" % b.get("video_id", ""))
        sb.append("[TITULO_MANUAL] %s\n" % ("1" if b.get("manual") else "0"))
        sb.append("[MINIATURA] %s\n" % esc_text(b.get("thumb", "")))
        sb.append("[FAVORITO] %s\n" % ("1" if b.get("fav") else "0"))
        sb.append("[FIM_BLOCO] \n\n")
    return "".join(sb)


VIDEO_TITULOS = ["Introdução à Libras - aula %d", "Alfabeto manual - parte %d", "Saudações em Libras - parte %d",
                 "Números em Libras - parte %d", "Expressões faciais - parte %d", "Cultura surda - episódio %d",
                 "Datilologia na prática - %d", "Família em Libras - %d"]


def video_block(rnd, k, seed):
    vid = youtube_id(rnd)
    title = VIDEO_TITULOS[k % len(VIDEO_TITULOS)] % (k // len(VIDEO_TITULOS) + 1)
    return dict(id=new_id(), type="VIDEO", title=title, url="https://www.youtube.com/watch?v=" + vid, video_id=vid,
                manual=(k % 2 == 0), thumb=vid + ".jpg", fav=(k % 4 == 0)), make_thumb(title, seed)


def write_theory(pk, folder_path, folder_name, rnd, n_text, n_video, seed0):
    pk.dir(folder_path)
    blocks = []
    textos = list(MATERIAL_TEXTOS)
    for k in range(n_text):
        title, lines = textos[k % len(textos)]
        if k >= len(textos):
            title += " (%d)" % (k // len(textos) + 1)
        blocks.append(dict(id=new_id(), type="TEXTO", title=title, content=rich_code(lines), fav=(k % 3 == 0)))
    thumbs = []
    for k in range(n_video):
        b, thumb = video_block(rnd, k + seed0, seed0 + k)
        blocks.append(b)
        thumbs.append((b["thumb"], thumb))
    pk.text("%s/teoria.txt" % folder_path, theory_txt(blocks, folder_name))
    if thumbs:
        pk.dir("%s/miniaturas" % folder_path)
        for name, data in thumbs:
            pk.blob("%s/miniaturas/%s" % (folder_path, name), data)
    pk.counts["teoria"] += len(blocks)


# ============================================================ gramática
SUJ = [("EU", "eu", "Pessoa", 1), ("VOCÊ", "você", "Pessoa", 2), ("ELE", "ele", "Pessoa", 2), ("NÓS", "nós", "Pessoa", 3),
       ("MEU IRMÃO", "meu irmão", "Pessoa", 2), ("MINHA MÃE", "minha mãe", "Pessoa", 2), ("A PROFESSORA", "a professora", "Pessoa", 2)]
# (sinal, [1ª pessoa singular, 3ª pessoa singular, 1ª pessoa plural], objeto em sinal, objeto em português)
VERBOS_OBJ = [("COMER", ["como", "come", "comemos"], "PÃO", "pão"), ("BEBER", ["bebo", "bebe", "bebemos"], "SUCO", "suco"),
              ("LER", ["leio", "lê", "lemos"], "LIVRO", "um livro"), ("COMPRAR", ["compro", "compra", "compramos"], "SAPATO", "um sapato"),
              ("ABRIR", ["abro", "abre", "abrimos"], "PORTA", "a porta"), ("VER", ["vejo", "vê", "vemos"], "FILME", "um filme"),
              ("QUERER", ["quero", "quer", "queremos"], "ÁGUA", "água"), ("ESCREVER", ["escrevo", "escreve", "escrevemos"], "CARTA", "uma carta")]
TEMPOS = [("HOJE", "hoje"), ("AMANHÃ", "amanhã"), ("ONTEM", "ontem"), ("AGORA", "agora")]
DISTRATORES = ["DORMIR", "CORRER", "VELHO", "SOL", "VENDER", "CHORAR", "MUITO", "NOITE"]


def pieces_for(labels_cats, distractors):
    pcs = []
    for label, cat in labels_cats:
        pcs.append(dict(id=new_id(), label=label, cat=cat, dis=False))
    for d in distractors:
        pcs.append(dict(id=new_id(), label=d, cat="Distratora", dis=True))
    return pcs


def basic_question(rnd, level):
    sig, subj_pt, cat, person = rnd.choice(SUJ)
    verb, forms, obj, obj_pt = rnd.choice(VERBOS_OBJ)
    form = forms[person - 1]
    parts = [(sig, cat), (obj, "Objeto"), (verb, "Verbo")]
    alt = [[0, 2, 1]]
    hints = ["Comece pela pessoa.", "Em Libras, o verbo costuma vir depois do objeto."]
    core = "%s %s %s" % (subj_pt, form, obj_pt)
    if level >= 2:
        sinal_tempo, tempo_pt = rnd.choice(TEMPOS)
        parts = [(sinal_tempo, "Tempo")] + parts
        sentence = "%s %s." % (tempo_pt.capitalize(), core)
        alt = [[0, 1, 3, 2]]
    else:
        sentence = core[0].upper() + core[1:] + "."
    if level >= 3:
        parts = parts + [("NÃO", "Negação")]
        sentence = sentence.replace(" %s " % form, " não %s " % form, 1)
        alt = []
    distract = rnd.sample([d for d in DISTRATORES if d not in [p[0] for p in parts]], 1 + (level > 1))
    pcs = pieces_for(parts, distract)
    ids = [p["id"] for p in pcs[:len(parts)]]
    answers = [ids] + [[ids[i] for i in a] for a in alt]
    return dict(id=new_id(), sentence=sentence,
                instruction="Monte a frase em Libras tocando nas peças na ordem.",
                explanation="A ordem pode variar conforme o contexto; as ordens aceitas aparecem nas respostas cadastradas.",
                hints=hints, note="Questão de teste gerada automaticamente.", pieces=pcs, answers=answers,
                eval_seq=True, space_mode="NENHUM", eval_space=False, rule="", referents=[], relations=[])


REL = [("LEFT_OF", "à esquerda de"), ("RIGHT_OF", "à direita de"), ("ABOVE", "acima de"), ("BELOW", "abaixo de"),
       ("NEAR", "perto de"), ("FAR", "longe de")]
ITENS = ["PESSOA", "CARRO", "CASA", "ÁRVORE", "CACHORRO", "BOLA", "MESA", "LIVRO"]


def zone_for(rnd):
    l, t = rnd.choice([0.05, 0.1, 0.55, 0.6]), rnd.choice([0.05, 0.1, 0.55, 0.6])
    return "%s;%s;%s;%s" % (l, t, round(l + 0.3, 2), round(t + 0.3, 2))


def space_question(rnd, level):
    a, b, c = rnd.sample(ITENS, 3)
    ra = dict(id=new_id(), label=a, x=0.5, y=0.8, zone="")
    rb = dict(id=new_id(), label=b, x=0.3, y=0.8, zone="")
    rc = dict(id=new_id(), label=c, x=0.7, y=0.8, zone="")
    base = dict(id=new_id(), instruction="Posicione os referentes no quadro.", hints=["Use o quadro de sinalização."],
                note="Questão de teste gerada automaticamente.", pieces=[], answers=[], eval_seq=False)
    if level == 1:
        ra["zone"] = zone_for(rnd)
        return dict(base, sentence="Posicione %s na zona indicada." % a.lower(),
                    explanation="O referente deve ficar dentro da zona-alvo.", space_mode="ZONAS", eval_space=True,
                    rule="", referents=[ra], relations=[])
    kind, label = rnd.choice(REL)
    if level == 2:
        return dict(base, sentence="%s fica %s %s." % (a.capitalize(), label, b.lower()),
                    explanation="Posicione %s %s %s." % (a.lower(), label, b.lower()), space_mode="RELATIVO",
                    eval_space=True, rule="%s %s %s" % (a, label, b), referents=[ra, rb],
                    relations=[dict(id=new_id(), a=ra["id"], kind=kind, b=rb["id"])])
    kind2, label2 = rnd.choice(REL)
    pcs = pieces_for([(a, "Objeto"), (b, "Objeto"), ("FICAR", "Verbo")], ["ANDAR"])
    ids = [p["id"] for p in pcs[:3]]
    return dict(base, sentence="%s fica %s %s e %s %s %s." % (a.capitalize(), label, b.lower(), c.lower(), label2, b.lower()),
                explanation="Monte a frase e depois posicione os referentes.", space_mode="RELATIVO", eval_space=True,
                rule="Duas relações com %s." % b, referents=[ra, rb, rc], pieces=pcs, answers=[ids, [ids[0], ids[2], ids[1]]],
                eval_seq=True, relations=[dict(id=new_id(), a=ra["id"], kind=kind, b=rb["id"]),
                                          dict(id=new_id(), a=rc["id"], kind=kind2, b=rb["id"])])


def grammar_question_txt(q):
    sb = []

    def put(k, v=""):
        sb.append("[%s] %s\n" % (k, v))

    put("INICIO_QUESTAO")
    put("ID", q["id"])
    put("FRASE_PORTUGUES", esc_text(q["sentence"]))
    put("INSTRUCAO", esc_text(q["instruction"]))
    put("EXPLICACAO", esc_text(q["explanation"]))
    for h in q["hints"]:
        put("DICA", esc_text(h))
    put("OBSERVACAO_RESPONSAVEL", esc_text(q["note"]))
    for p in q["pieces"]:
        put("INICIO_PECA")
        put("ID", p["id"])
        put("TEXTO", esc_text(p["label"]))
        put("CATEGORIA", esc_text(p["cat"]))
        put("DISTRATOR", "1" if p["dis"] else "0")
        put("FIM_PECA")
    answers = q["answers"]
    put("ORDEM_CORRETA", join_list(answers[0]) if answers else "")
    for a in answers[1:]:
        put("ORDEM_ALTERNATIVA", join_list(a))
    put("AVALIAR_SEQUENCIA", "1" if q["eval_seq"] else "0")
    put("MODO_ESPACIAL", q["space_mode"])
    put("AVALIAR_ESPACO", "1" if q["eval_space"] else "0")
    put("REGRA_ESPACIAL", esc_text(q["rule"]))
    for r in q["referents"]:
        put("INICIO_REFERENTE")
        put("ID", r["id"])
        put("TEXTO", esc_text(r["label"]))
        put("X", str(r["x"]))
        put("Y", str(r["y"]))
        put("ZONA", r["zone"])
        put("FIM_REFERENTE")
    for r in q["relations"]:
        put("INICIO_RELACAO")
        put("ID", r["id"])
        put("A", r["a"])
        put("RELACAO", r["kind"])
        put("B", r["b"])
        put("FIM_RELACAO")
    put("FIM_QUESTAO")
    return "".join(sb)


def write_grammar(pk, folder_path, rnd, per_set, seed0):
    pk.dir(folder_path)
    pk.dir(folder_path + "/__gramatica__")
    sb = ["[TIPO_ARQUIVO] GRAMATICA_LIBRAS\n", "[VERSAO_FORMATO] 1\n", "[ESCOPO] PASTA\n", "[NOME_PASTA] Gramática de teste\n", "\n"]
    thumbs = []
    for mode_txt, maker, label in (("BASICO", basic_question, "Gramática prática"), ("ESPACO", space_question, "Gramática teórica")):
        sb.append("[INICIO_MODO] \n[CHAVE] %s\n" % mode_txt)
        # materiais: textos formatados + vídeos
        for k, (title, lines) in enumerate(MATERIAL_TEXTOS):
            sb.append("[INICIO_MATERIAL] \n[ID] %s\n[TIPO] TEXTO\n[TITULO] %s\n[CONTEUDO] %s\n[URL] \n[ID_VIDEO] \n"
                      "[TITULO_MANUAL] 0\n[MINIATURA] \n[FAVORITO] %s\n[FIM_MATERIAL] \n" % (
                          new_id(), esc_text("%s - %s" % (label, title)), esc_text(rich_code(lines)), "1" if k == 0 else "0"))
        for k in range(3):
            b, thumb = video_block(rnd, k + (0 if mode_txt == "BASICO" else 3), seed0 + k + (0 if mode_txt == "BASICO" else 9))
            thumbs.append((b["thumb"], thumb))
            sb.append("[INICIO_MATERIAL] \n[ID] %s\n[TIPO] VIDEO\n[TITULO] %s\n[CONTEUDO] \n[URL] %s\n[ID_VIDEO] %s\n"
                      "[TITULO_MANUAL] %s\n[MINIATURA] %s\n[FAVORITO] 0\n[FIM_MATERIAL] \n" % (
                          new_id(), esc_text(b["title"]), b["url"], b["video_id"], "1" if b["manual"] else "0", b["thumb"]))
        # exercícios por dificuldade
        for diff, level, n_sets in (("FACIL", 1, 3), ("MEDIO", 2, 3), ("DIFICIL", 3, 2)):
            for s in range(n_sets):
                shuffle = "1" if s % 2 == 0 else "0"
                sb.append("[INICIO_EXERCICIO] \n[ID] %s\n[NOME] %s\n[DIFICULDADE] %s\n[EMBARALHAR] %s\n[QUANTIDADE_ALVO] \n" % (
                    new_id(), esc_text("%s %s %d" % ("Frases" if mode_txt == "BASICO" else "Espaço", diff.capitalize(), s + 1)),
                    diff, shuffle))
                for _ in range(per_set):
                    sb.append(grammar_question_txt(maker(rnd, level)))
                    pk.counts["gram_questoes"] += 1
                sb.append("[FIM_EXERCICIO] \n")
        sb.append("[FIM_MODO] \n\n")
    pk.text(folder_path + "/__gramatica__/gramatica.txt", "".join(sb))
    pk.dir(folder_path + "/__gramatica__/miniaturas")
    for name, data in thumbs:
        pk.blob("%s/__gramatica__/miniaturas/%s" % (folder_path, name), data)


# ============================================================ principal
def main():
    ap = argparse.ArgumentParser(description="Gera o ZIP de teste do app Lib.")
    ap.add_argument("--saida", default="Lib_teste_completo.zip")
    ap.add_argument("--perfil", choices=["pequeno", "medio", "grande"], default="medio")
    ap.add_argument("--alvo-mb", type=int, default=None, help="Tamanho mínimo do ZIP (perfil grande: padrão 1300).")
    ap.add_argument("--semente", type=int, default=2026)
    ap.add_argument("--ffmpeg", default=shutil.which("ffmpeg"))
    a = ap.parse_args()

    log = lambda m: print(m, flush=True)  # noqa: E731
    rnd = random.Random(a.semente)
    prof = {"pequeno": dict(ex_q=30, photo2=0.2, video=0.25, limit=8, templ=8),
            "medio": dict(ex_q=50, photo2=0.4, video=0.45, limit=None, templ=24),
            "grande": dict(ex_q=50, photo2=0.4, video=0.45, limit=None, templ=24)}[a.perfil]
    target = (a.alvo_mb or 1300) * 1024 * 1024 if a.perfil == "grande" else 0

    tmp = tempfile.mkdtemp(prefix="lib_teste_")
    try:
        light, heavy = make_video_templates(tmp, a.ffmpeg, prof["templ"], 6 if a.perfil == "grande" else 0, log)
        pk = Pacote(a.saida)
        pk.dir(CURSO)
        pk.dir(CURSO + "/media")

        signs = build_sign_records(rnd, prof["limit"])
        log("Sinais: %d (%d compostos)" % (len(signs), sum(1 for s in signs if not s["simple"])))
        write_signs_folder(pk, CURSO, "Sinais de teste", signs, rnd, light, prof["photo2"], prof["video"], 1000)

        used_by_folder = {}
        n_ex = 4 if a.perfil == "pequeno" else len(EXERCICIOS)
        homes = [CURSO, CURSO + "/Teoria 01 - Fundamentos", CURSO + "/Teoria 02 - Vocabulário",
                 CURSO + "/Teoria 02 - Vocabulário/Família e casa", CURSO + "/Teoria 02 - Vocabulário/Comida e corpo",
                 CURSO + "/Revisão para prova"]
        for h in homes[1:]:
            pk.dir(h)
            pk.dir(h + "/media")
        write_theory(pk, homes[1], "Teoria 01 - Fundamentos", rnd, 5, 5, 0)
        write_theory(pk, homes[5], "Revisão para prova", rnd, 3, 2, 20)
        for i, (name, ctxs) in enumerate(EXERCICIOS[:n_ex]):
            home = homes[i % len(homes)]
            write_exercise(pk, home, name, signs, ctxs, prof["ex_q"], rnd, light, 5000 + i * 400,
                           used_by_folder.setdefault(home, set()))
        write_grammar(pk, CURSO + "/Gramática de teste", rnd, 12 if a.perfil != "pequeno" else 6, 9000)
        log("Exercícios: %d · questões: %d · gramática: %d questões · blocos de teoria: %d" % (
            pk.counts["exercicios"], pk.counts["questoes"], pk.counts["gram_questoes"], pk.counts["teoria"]))

        k = 0
        while target and pk.total < target and heavy:
            k += 1
            extra = []
            for i in range(10):
                word = "Carga %03d-%03d" % (k, i + 1)
                extra.append(dict(id=new_id(), name=word, ctx="Carga de teste %02d" % ((k - 1) % 6 + 1), ci=k + i, simple=True,
                                  comp=[], meanings=[dict(title=word, definition="Sinal de carga para teste de armazenamento.",
                                                          examples=["Exemplo de carga %d." % i], classes=[1], notes="")],
                                  learned=i % 3 == 0, notes="", pastas="", media=[]))
            write_signs_folder(pk, CURSO, "Carga %02d" % k, extra, rnd, heavy, 0.6, 0.9, 20000 + k * 1000)
            log("  carga %02d: ZIP com %.0f MB de dados" % (k, pk.total / 1048576))
        pk.close()
        size = os.path.getsize(a.saida)
        log("Pronto: %s (%.1f MB, %d mídias, %d sinais)" % (a.saida, size / 1048576, pk.counts["midias"], pk.counts["sinais"]))
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
