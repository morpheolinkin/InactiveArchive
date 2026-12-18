#!/usr/bin/env python3
"""
Converte a planilha de alunos inativos (Excel) para o CSV de carga inicial
da aplicação:  id;nome;data_nascimento

Uso:
    pip install openpyxl
    python scripts/converter-excel.py alunos.xlsx
    python scripts/converter-excel.py alunos.xlsx --saida dados-iniciais.local.csv

A planilha deve ter colunas identificáveis de número da pasta (id/N/Nº),
nome e data de nascimento (NASC/nascimento). Linhas inválidas NÃO são
importadas com dados inventados: elas são listadas no relatório final.
O arquivo gerado contém dados pessoais: não versione (o .gitignore já
cobre *.local.csv).
"""
import argparse
import csv
import re
import sys
import unicodedata
from datetime import date, datetime


def normalizar(texto):
    texto = unicodedata.normalize("NFKD", str(texto or ""))
    texto = "".join(c for c in texto if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]", "", texto.lower())


def identificar_colunas(cabecalho):
    colunas = {}
    for indice, titulo in enumerate(cabecalho):
        nome = normalizar(titulo)
        if nome in ("n", "no", "numero", "numerodapasta", "pasta", "id", "codigo"):
            colunas.setdefault("id", indice)
        elif "nome" in nome:
            colunas.setdefault("nome", indice)
        elif "nasc" in nome or nome in ("datanascimento", "nascimento"):
            colunas.setdefault("nascimento", indice)
    return colunas


def converter_data(valor):
    if isinstance(valor, datetime):
        return valor.date()
    if isinstance(valor, date):
        return valor
    texto = str(valor or "").strip()
    for formato in ("%d/%m/%Y", "%Y-%m-%d", "%d-%m-%Y", "%d/%m/%y"):
        try:
            return datetime.strptime(texto, formato).date()
        except ValueError:
            continue
    return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("planilha", help="Arquivo .xlsx com os alunos")
    parser.add_argument("--saida", default="dados-iniciais.local.csv")
    parser.add_argument("--aba", default=None, help="Nome da aba (padrão: primeira)")
    args = parser.parse_args()

    try:
        from openpyxl import load_workbook
    except ImportError:
        sys.exit("Instale a dependência: pip install openpyxl")

    wb = load_workbook(args.planilha, read_only=True, data_only=True)
    ws = wb[args.aba] if args.aba else wb.active
    linhas = list(ws.iter_rows(values_only=True))
    if not linhas:
        sys.exit("Planilha vazia.")

    colunas = identificar_colunas(linhas[0])
    faltando = {"id", "nome", "nascimento"} - colunas.keys()
    if faltando:
        sys.exit(f"Não identifiquei as colunas {sorted(faltando)} no cabeçalho: {linhas[0]}")

    validos, invalidos, ids_vistos = [], [], set()
    for numero, linha in enumerate(linhas[1:], start=2):
        bruto_id = linha[colunas["id"]]
        nome = str(linha[colunas["nome"]] or "").strip().upper()
        nascimento = converter_data(linha[colunas["nascimento"]])
        try:
            pasta = int(str(bruto_id).strip())
        except (TypeError, ValueError):
            pasta = None

        if pasta is None or not nome or nascimento is None:
            invalidos.append((numero, "id, nome ou data inválidos", linha))
        elif pasta in ids_vistos:
            invalidos.append((numero, f"número de pasta duplicado: {pasta}", linha))
        else:
            ids_vistos.add(pasta)
            validos.append((pasta, nome, nascimento))

    validos.sort(key=lambda item: item[0])
    with open(args.saida, "w", newline="", encoding="utf-8") as arquivo:
        escritor = csv.writer(arquivo, delimiter=";")
        escritor.writerow(["N", "NOME", "NASC"])
        for pasta, nome, nascimento in validos:
            escritor.writerow([pasta, nome, nascimento.isoformat()])

    print(f"OK: {len(validos)} alunos gravados em {args.saida}")
    if invalidos:
        print(f"\n{len(invalidos)} linha(s) NÃO importada(s) — corrija na planilha e rode de novo:")
        for numero, motivo, linha in invalidos[:30]:
            print(f"  linha {numero}: {motivo} -> {linha}")
        if len(invalidos) > 30:
            print(f"  ... e mais {len(invalidos) - 30}")


if __name__ == "__main__":
    main()
