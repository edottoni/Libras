# -*- coding: utf-8 -*-
"""Confere o ZIP de teste com as mesmas regras de formato que o app usa (manifesto, marcadores, vínculos)."""
import hashlib, re, sys, zipfile

def main(path):
    z = zipfile.ZipFile(path)
    names = z.namelist()
    erros, avisos = [], []
    man = z.read("manifesto.json").decode("utf-8")
    assert '"versaoEsquema":4' in man
    entries = re.findall(r'\{"caminho":"((?:[^"\\]|\\.)*)","tamanho":(\d+),"sha256":"([0-9a-f]+)"\}', man)
    info = {i.filename: i for i in z.infolist()}
    for p, size, sha in entries:
        if p not in info:
            erros.append("manifesto cita arquivo ausente: " + p); continue
        if info[p].file_size != int(size):
            erros.append("tamanho diferente: " + p)
    # amostra de hashes (todos se o ZIP for pequeno)
    todos = len(entries) < 2000
    for p, size, sha in (entries if todos else entries[:300]):
        h = hashlib.sha256()
        with z.open(p) as f:
            for chunk in iter(lambda: f.read(1 << 20), b""):
                h.update(chunk)
        if h.hexdigest() != sha:
            erros.append("sha256 errado: " + p)
    mset = {p for p, _, _ in entries}
    midias = [n for n in names if not n.endswith("/") and re.search(r"\.(jpg|mp4)$", n)]
    for n in midias:
        if n not in mset:
            erros.append("mídia fora do manifesto: " + n)

    # sinais
    for n in names:
        if n.endswith("/sinais.txt"):
            base = n[:-len("sinais.txt")]
            txt = z.read(n).decode("utf-8").split("\n")
            recs = {}
            for ln in txt:
                m = re.match(r"^\[(\d+)([^\]]*)\] ?(.*)$", ln)
                if m:
                    recs.setdefault(int(m.group(1)), []).append((m.group(2), m.group(3)))
            ids = {}
            for k, fields in recs.items():
                d = dict(fields)
                ids[d["id"]] = d["sinal"]
            for k, fields in recs.items():
                d = {a: b for a, b in fields}
                for need in ["sinal", "media", "simples", "composto", "classificação", "significados", "id", "composto_ids", "contexto", "aprendido", "observacoes", "pasta"]:
                    if need not in d:
                        erros.append("%s registro %d sem [%s]" % (n, k, need))
                if int(d["significados"]) != sum(1 for a, _ in fields if a == "m.nome"):
                    erros.append("%s registro %d: contagem de significados" % (n, k))
                sid = d["id"]
                pref = [p for p in mset if p.startswith(base + "midias/") and "[" + sid[:8] + "]" in p]
                nomes = [x for x in re.split(r"(?<!\\);", d["media"]) if x]
                achados = {p.rsplit("/", 1)[1] for p in pref}
                if set(nomes) != achados:
                    erros.append("%s registro %d: mídias do TXT %s != arquivos %s" % (n, k, nomes, achados))
                if d["simples"] == "0":
                    for cid in re.split(r"(?<!\\);", d["composto_ids"]):
                        if cid not in ids:
                            erros.append("%s registro %d: componente %s inexistente" % (n, k, cid))
            avisos.append("%s: %d sinais" % (n, len(recs)))

    # exercícios
    for n in names:
        if n.endswith(".txt") and not n.endswith(("sinais.txt", "teoria.txt", "gramatica.txt")):
            folder, fname = n.rsplit("/", 1)
            base = fname[:-4]
            lines = z.read(n).decode("utf-8").split("\n")
            q = 0; codes = []; cur = None
            for i, ln in enumerate(lines, 1):
                if not ln.strip():
                    continue
                m = re.match(r"^\[([^\]]+)\] ?(.*)$", ln)
                if not m:
                    erros.append("%s:%d linha sem marcador" % (n, i)); continue
                mk = m.group(1)
                if mk == "Pergunta":
                    q += 1; cur = {"c": 0, "w": 0}
                elif mk == "correta":
                    cur["c"] += 1
                elif re.fullmatch(r"\d+errada", mk):
                    cur["w"] += 1
                elif re.fullmatch(r"E\d+", mk):
                    codes.append(int(mk[1:]))
                elif mk in ("Apoio",) or re.fullmatch(r"\d+dica", mk):
                    pass
                else:
                    erros.append("%s:%d marcador desconhecido [%s]" % (n, i, mk))
            for c in codes:
                if not any(p.startswith("%s/media/%s/E%d." % (folder, base, c)) or p.startswith("%s/media/%s/E%d_" % (folder, base, c)) for p in mset):
                    erros.append("%s: [E%d] sem arquivo de mídia" % (n, c))
            avisos.append("%s: %d questões" % (n, q))

    # gramática
    for n in names:
        if n.endswith("gramatica.txt"):
            t = z.read(n).decode("utf-8").split("\n")
            pieces, correct, stack, qn = {}, [], [], 0
            cur_pieces, cur_answers, eval_seq = [], [], False
            for ln in t:
                m = re.match(r"^\[([A-Z_]+)\] ?(.*)$", ln)
                if not m:
                    continue
                k, v = m.groups()
                if k.startswith("INICIO_"):
                    stack.append(k[7:])
                    if k == "INICIO_QUESTAO":
                        cur_pieces, cur_answers, eval_seq, qn = [], [], False, qn + 1
                    if k == "INICIO_PECA":
                        cur = {}
                elif k.startswith("FIM_"):
                    if not stack or stack.pop() != k[4:]:
                        erros.append("%s: bloco desbalanceado em %s" % (n, k))
                    if k == "FIM_QUESTAO" and eval_seq:
                        good = {p[0] for p in cur_pieces if not p[1]}
                        for a in cur_answers:
                            if set(re.split(r"(?<!\\);", a)) != good:
                                erros.append("%s: questão %d com resposta que não usa exatamente as peças corretas" % (n, qn))
                elif k == "ID" and stack and stack[-1] == "PECA":
                    cur["id"] = v
                elif k == "DISTRATOR" and stack and stack[-1] == "PECA":
                    cur_pieces.append((cur["id"], v == "1"))
                elif k in ("ORDEM_CORRETA", "ORDEM_ALTERNATIVA") and v:
                    cur_answers.append(v)
                elif k == "AVALIAR_SEQUENCIA":
                    eval_seq = v == "1"
            if stack:
                erros.append(n + ": blocos sem fechar " + str(stack))
            avisos.append("%s: %d questões de gramática" % (n, qn))

    for a in avisos: print("ok  ", a)
    print("mídias:", len(midias), "| entradas no manifesto:", len(entries))
    if erros:
        print("ERROS (%d):" % len(erros)); [print(" -", e) for e in erros[:30]]; sys.exit(1)
    print("VALIDAÇÃO OK")

main(sys.argv[1])
