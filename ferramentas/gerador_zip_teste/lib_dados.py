# -*- coding: utf-8 -*-
"""Vocabulário e textos usados pelo gerador do ZIP de teste do Lib (dados fictícios para testar o app)."""

# Classes: N=Substantivo(1) V=Verbo(2) A=Adjetivo(3) D=Advérbio(4) P=Pronome(5) U=Numeral(6)
# Q=Articulador de pergunta(7) C=Conjunção(8) R=Preposição(9) I=Interjeição(10) K=Classificador(11) O=Outro(0)
CLASS_CODE = {"O": 0, "N": 1, "V": 2, "A": 3, "D": 4, "P": 5, "U": 6, "Q": 7, "C": 8, "R": 9, "I": 10, "K": 11}
CLASS_LABEL = {0: "Outro", 1: "Substantivo", 2: "Verbo", 3: "Adjetivo", 4: "Advérbio", 5: "Pronome", 6: "Numeral",
               7: "Articulador de pergunta", 8: "Conjunção", 9: "Preposição", 10: "Interjeição", 11: "Classificador"}


def _parse(block, default):
    out = []
    for item in [x.strip() for x in block.replace("\n", ",").split(",") if x.strip()]:
        if "|" in item:
            w, c = item.split("|")
            out.append((w.strip(), c.strip()))
        else:
            out.append((item, default))
    return out


VOCAB = {
    "Saudações": _parse("Oi, Olá, Tchau, Bom dia, Boa tarde, Boa noite, Obrigado, Por favor, Desculpa, De nada, Com licença, "
                        "Parabéns, Bem-vindo, Até logo, Tudo bem, Prazer, Saudade|N, Sim|D, Não|D", "I"),
    "Família": _parse("Pai, Mãe, Filho, Filha, Irmão, Irmã, Avô, Avó, Tio, Tia, Primo, Prima, Marido, Esposa, Bebê, Neto, "
                      "Sobrinho, Família, Amigo, Vizinho", "N"),
    "Escola": _parse("Escola, Aula, Professor, Aluno, Caderno, Livro, Lápis, Caneta, Prova, Lição, Biblioteca, Recreio, "
                     "Estudar|V, Aprender|V, Ensinar|V, Ler|V, Escrever|V, Nota, Turma, Mochila", "N"),
    "Casa": _parse("Casa, Cozinha, Quarto, Banheiro, Sala, Janela, Porta, Cama, Mesa, Cadeira, Sofá, Geladeira, Fogão, Chave, "
                   "Telhado, Jardim, Vela, Lâmpada, Espelho", "N"),
    "Objetos": _parse("Banco, Garrafa, Copo, Prato, Faca, Garfo, Panela, Tesoura, Caixa, Cesta, Guarda-chuva, Escova", "N"),
    "Comida": _parse("Pão, Leite, Café, Água, Arroz, Feijão, Carne, Frango, Peixe, Ovo, Queijo, Fruta, Maçã, Banana, Laranja, "
                     "Manga, Suco, Bolo, Sopa, Comer|V, Beber|V", "N"),
    "Corpo": _parse("Cabeça, Cabelo, Olho, Nariz, Boca, Orelha, Mão, Braço, Perna, Pé, Barriga, Coração, Dente, Língua, Pele, "
                    "Dedo, Costas, Pescoço", "N"),
    "Animais": _parse("Cachorro, Gato, Pássaro, Cavalo, Vaca, Porco, Galinha, Peixe, Coelho, Macaco, Leão, Tartaruga, "
                      "Borboleta, Abelha, Cobra, Elefante, Girafa", "N"),
    "Natureza": _parse("Sol, Lua, Estrela, Chuva, Vento, Árvore, Flor, Rio, Mar, Praia, Montanha, Nuvem, Fogo, Terra, "
                       "Floresta, Folha", "N"),
    "Cores": _parse("Azul, Verde, Amarelo, Vermelho, Preto, Branco, Rosa, Roxo, Laranja, Marrom, Cinza", "A"),
    "Números": _parse("Um, Dois, Três, Quatro, Cinco, Seis, Sete, Oito, Nove, Dez, Cem, Mil, Primeiro, Metade", "U"),
    "Verbos do dia a dia": _parse("Ir, Vir, Ver, Falar, Ouvir, Dormir, Acordar, Andar, Correr, Pular, Brincar, Trabalhar, "
                                  "Ajudar, Querer, Gostar, Precisar, Pensar, Esperar, Perguntar, Responder, Comprar, Vender, "
                                  "Abrir, Fechar, Sentar, Chorar, Sorrir", "V"),
    "Lugares": _parse("Cidade, Rua, Hospital, Mercado, Igreja, Banco, Praça, Parque, Loja, Restaurante, Cinema, Farmácia, "
                      "Padaria, Escritório, Aeroporto, Hotel", "N"),
    "Profissões": _parse("Médico, Enfermeira, Intérprete, Motorista, Cozinheiro, Padeiro, Policial, Bombeiro, Advogado, "
                         "Engenheiro, Artista, Cabo, Pintor, Fazendeiro", "N"),
    "Tempo": _parse("Hoje|D, Amanhã|D, Ontem|D, Agora|D, Manhã|N, Tarde|N, Noite|N, Semana|N, Mês|N, Ano|N, "
                    "Segunda-feira|N, Sábado|N, Domingo|N, Sempre|D, Nunca|D, Depois|D, Antes|D", "N"),
    "Transporte": _parse("Carro, Ônibus, Bicicleta, Moto, Trem, Avião, Barco, Táxi, Ponte, Estrada, Semáforo, Vela, Metrô", "N"),
    "Emoções": _parse("Feliz|A, Triste|A, Bravo|A, Medo|N, Amor|N, Cansado|A, Calmo|A, Ansioso|A, Orgulho|N, Vergonha|N, "
                      "Surpresa|N", "N"),
    "Roupas": _parse("Camisa, Calça, Vestido, Sapato, Meia, Chapéu, Bolsa, Casaco, Óculos, Relógio, Anel, Manga, Cinto", "N"),
    "Saúde": _parse("Doente|A, Remédio, Dor, Febre, Vacina, Gripe, Tosse, Saudável|A, Consulta", "N"),
    "Tecnologia": _parse("Celular, Computador, Internet, Vídeo, Foto, Mensagem, Tela, Teclado, Câmera, Aplicativo, Senha, "
                         "Bateria, Cabo, Rede", "N"),
    "Perguntas e pronomes": _parse("Quem|Q, O que|Q, Onde|Q, Quando|Q, Por que|Q, Como|Q, Quanto|Q, Eu|P, Você|P, Ele|P, "
                                   "Nós|P, Meu|P", "Q"),
    "Ligações": _parse("E|C, Mas|C, Ou|C, Porque|C, Com|R, Para|R, Em|R, De|R, Sem|R, Sobre|R", "C"),
    "Classificadores": _parse("Classificador de pessoa|K, Classificador de veículo|K, Classificador de objeto plano|K, "
                              "Soletrar nome|O, Sinal-nome|O", "K"),
}

# Sinais compostos: (nome, [nomes dos componentes]) — só entram os que tiverem todos os componentes no vocabulário.
COMPOSTOS = [
    ("Casa de praia", ["Casa", "Praia"]), ("Pai e mãe", ["Pai", "Mãe"]), ("Escola de música", ["Escola", "Ouvir"]),
    ("Café da manhã", ["Café", "Manhã"]), ("Almoço", ["Comer", "Tarde"]), ("Jantar", ["Comer", "Noite"]),
    ("Carro de polícia", ["Carro", "Policial"]), ("Hospital de criança", ["Hospital", "Bebê"]),
    ("Aula de leitura", ["Aula", "Ler"]), ("Livro de escola", ["Livro", "Escola"]), ("Suco de laranja", ["Suco", "Laranja"]),
    ("Bolo de banana", ["Bolo", "Banana"]), ("Dia de chuva", ["Sol", "Chuva"]), ("Noite de lua", ["Noite", "Lua"]),
    ("Prova de escola", ["Prova", "Escola"]), ("Médico de família", ["Médico", "Família"]),
    ("Telefone", ["Celular", "Ouvir"]), ("Mensagem de vídeo", ["Mensagem", "Vídeo"]), ("Foto de família", ["Foto", "Família"]),
    ("Ônibus da escola", ["Ônibus", "Escola"]), ("Avião de papel", ["Avião", "Folha"]), ("Rio e mar", ["Rio", "Mar"]),
    ("Gato e cachorro", ["Gato", "Cachorro"]), ("Dia e noite", ["Sol", "Noite"]), ("Avô e avó", ["Avô", "Avó"]),
    ("Tio e tia", ["Tio", "Tia"]), ("Irmão e irmã", ["Irmão", "Irmã"]), ("Pão com queijo", ["Pão", "Queijo"]),
    ("Arroz e feijão", ["Arroz", "Feijão"]), ("Bom dia, tudo bem", ["Bom dia", "Tudo bem"]),
    ("Sala de aula", ["Sala", "Aula"]), ("Porta da casa", ["Porta", "Casa"]), ("Chave de casa", ["Chave", "Casa"]),
    ("Cama de bebê", ["Cama", "Bebê"]), ("Sapato e meia", ["Sapato", "Meia"]), ("Camisa azul", ["Camisa", "Azul"]),
    ("Flor amarela", ["Flor", "Amarelo"]), ("Cabelo preto", ["Cabelo", "Preto"]), ("Olho verde", ["Olho", "Verde"]),
    ("Dor de cabeça", ["Dor", "Cabeça"]), ("Dor de dente", ["Dor", "Dente"]), ("Senha do celular", ["Senha", "Celular"]),
    ("Rede da escola", ["Rede", "Escola"]), ("Internet em casa", ["Internet", "Casa"]),
]

FATOS = [
    ("A Libras foi reconhecida como meio legal de comunicação e expressão pela lei de que ano?",
     "2002", ["1988", "1996", "2010"], ["É a Lei nº 10.436.", "Foi regulamentada depois, por decreto."]),
    ("Qual lei federal reconhece a Libras?", "Lei nº 10.436/2002", ["Lei nº 8.069/1990", "Lei nº 9.394/1996", "Lei nº 12.319/2010"],
     ["Ela é de 2002.", "É a Lei da Libras."]),
    ("Que decreto regulamenta a Lei da Libras?", "Decreto nº 5.626/2005", ["Decreto nº 1.000/1990", "Decreto nº 7.611/2011", "Decreto nº 3.298/1999"],
     ["Ele é de 2005."]),
    ("Qual lei regulamenta a profissão de tradutor e intérprete de Libras?", "Lei nº 12.319/2010", ["Lei nº 10.436/2002", "Lei nº 8.213/1991", "Lei nº 13.146/2015"],
     ["É uma lei de 2010."]),
    ("Em que data se comemora o Dia Nacional dos Surdos?", "26 de setembro", ["21 de abril", "12 de outubro", "3 de dezembro"],
     ["É no mês de setembro."]),
    ("Qual destes é um parâmetro da Libras?", "Configuração de mão", ["Cor da roupa", "Tamanho da sala", "Volume da voz"],
     ["Pense na forma que a mão faz."]),
    ("Qual destes NÃO é um parâmetro da Libras?", "Volume da voz", ["Movimento", "Orientação da palma", "Ponto de articulação"],
     ["A Libras é uma língua visual-espacial."]),
    ("A Libras é uma língua…", "Visual-espacial", ["Apenas oral", "Universal", "Igual ao português escrito"],
     ["Ela usa as mãos, o corpo e o rosto."]),
    ("Para que serve a datilologia (alfabeto manual)?", "Soletrar nomes próprios e palavras sem sinal", ["Substituir toda a Libras", "Falar mais rápido", "Representar números grandes"],
     ["Cada letra tem uma configuração de mão."]),
    ("Para que servem as expressões faciais e corporais na Libras?", "Dar sentido gramatical, como perguntas e intensidade", ["Apenas enfeitar", "Substituir as mãos sempre", "Nada, são opcionais"],
     ["Elas fazem parte da gramática."]),
    ("O que são classificadores na Libras?", "Configurações de mão que descrevem forma, tamanho ou movimento", ["Letras do alfabeto manual", "Nomes de pessoas", "Sinais só para números"],
     ["Eles ajudam a descrever coisas."]),
    ("A Libras é a mesma língua em todos os países?", "Não, cada país tem sua língua de sinais", ["Sim, é universal", "Sim, só muda o sotaque", "Só existe no Brasil"],
     ["Há várias línguas de sinais no mundo."]),
    ("Qual é a melhor forma de chamar a atenção de uma pessoa surda?", "Tocar de leve no ombro ou acenar", ["Gritar", "Jogar um objeto", "Puxar pelo cabelo"],
     ["Use sinais visuais ou toque leve."]),
    ("O que significa a sigla Libras?", "Língua Brasileira de Sinais", ["Linguagem Brasileira de Sons", "Língua de Brasileiros Surdos", "Livro de Sinais"],
     ["A segunda palavra é Brasileira."]),
    ("Em Libras, o que é o sinal-nome?", "Um sinal que identifica uma pessoa", ["O nome escrito em letras", "Um sinal para cumprimentar", "Um número de telefone"],
     ["Costuma ser dado por pessoas surdas."]),
    ("Em uma conversa em Libras, para onde se deve olhar?", "Para o rosto de quem está sinalizando", ["Para o chão", "Para o celular", "Para as próprias mãos"],
     ["O rosto traz informações importantes."]),
]

MATERIAL_TEXTOS = [
    ("O que é Libras?", [
        ("T1", [([], "O que é Libras?")]),
        ("", [([], "A "), (["NEGRITO"], "Língua Brasileira de Sinais"), ([], " é uma língua visual-espacial, com gramática própria.")]),
        ("LISTA", [([], "Usa as mãos, o corpo e o rosto.")]),
        ("LISTA", [([], "Não é português sinalizado.")]),
        ("LISTA", [(["ITALICO"], "Cada país tem a sua língua de sinais.")]),
    ]),
    ("Os cinco parâmetros", [
        ("T1", [([], "Os cinco parâmetros")]),
        ("NUM", [(["NEGRITO"], "Configuração de mão"), ([], " — a forma que a mão faz.")]),
        ("NUM", [(["NEGRITO"], "Ponto de articulação"), ([], " — onde o sinal é feito.")]),
        ("NUM", [(["NEGRITO"], "Movimento"), ([], " — como a mão se move.")]),
        ("NUM", [(["NEGRITO"], "Orientação"), ([], " — para onde a palma aponta.")]),
        ("NUM", [(["NEGRITO"], "Expressões não manuais"), ([], " — rosto e corpo.")]),
    ]),
    ("Dicas de estudo", [
        ("T2", [(["COR=#4338CA"], "Dicas de estudo")]),
        ("", [([], "Pratique "), (["SUBLINHADO"], "pouco a cada dia"), ([], ". Revise os sinais antigos e use "), (["DESTAQUE=#FACC15"], "contextos"), ([], " para memorizar.")]),
        ("CENTRO", [(["TAMANHO=18"], "Constância vence a pressa.")]),
    ]),
    ("Espaço de sinalização", [
        ("T1", [([], "Espaço de sinalização")]),
        ("JUSTIFICADO", [([], "O espaço à frente do corpo é usado para marcar pessoas, lugares e relações. Posicionar um referente à esquerda e outro à direita ajuda a mostrar quem faz o quê.")]),
        ("RECUO=1", [([], "Exemplo: a pessoa A está à esquerda de B.")]),
    ]),
    ("Expressões faciais", [
        ("T1", [([], "Expressões faciais")]),
        ("", [([], "Sobrancelhas e olhar mudam o sentido da frase: perguntas, negação e intensidade são marcadas no rosto.")]),
        ("LISTA", [([], "Pergunta com “quem/o quê”: sobrancelhas franzidas.")]),
        ("LISTA", [([], "Pergunta de sim ou não: sobrancelhas erguidas.")]),
    ]),
]
