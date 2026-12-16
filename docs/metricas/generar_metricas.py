"""Genera el reporte de métricas de producto de los cuatro componentes de Refugio.

Uso (desde la raíz del repositorio):
    pip install lizard radon
    python docs/metricas/generar_metricas.py

Produce docs/metricas/metricas-producto.md y metricas-producto.json.
"""
import csv
import io
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(__file__).resolve().parent
COMPONENTS = {
    "API (Python)": ["backend/app"],
    "Sitio web (JavaScript)": ["web/js"],
    "Escritorio (Java)": ["desktop/src/main"],
    "Móvil (Kotlin)": ["mobile/app/src/main"],
}
CCN_LIMIT = 10


def lizard_rows(paths: list[str]) -> list[dict]:
    """Ejecuta lizard en modo CSV y devuelve una fila por función."""
    result = subprocess.run(["lizard", "--csv", *paths], cwd=ROOT, capture_output=True, text=True, check=True)
    fields = ["nloc", "ccn", "tokens", "params", "length", "location", "file", "name", "long_name", "start", "end"]
    return [dict(zip(fields, row)) for row in csv.reader(io.StringIO(result.stdout))]


def summarize(rows: list[dict]) -> dict:
    ccn = [int(row["ccn"]) for row in rows]
    nloc = sum(int(row["nloc"]) for row in rows)
    files = {row["file"] for row in rows}
    return {
        "archivos": len(files),
        "funciones": len(rows),
        "nloc_en_funciones": nloc,
        "ccn_promedio": round(sum(ccn) / len(ccn), 2) if ccn else 0,
        "ccn_maximo": max(ccn, default=0),
        "funciones_sobre_limite": sum(1 for value in ccn if value > CCN_LIMIT),
        "nloc_promedio_por_funcion": round(nloc / len(rows), 1) if rows else 0,
    }


def main() -> None:
    report = {name: summarize(lizard_rows(paths)) for name, paths in COMPONENTS.items()}
    (OUT / "metricas-producto.json").write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    lines = [
        "# Métricas de producto (generado con lizard)",
        "",
        f"Límite de complejidad ciclomática por función: {CCN_LIMIT}",
        "",
        "| Componente | Archivos | Funciones | NLOC | CCN prom. | CCN máx. | > límite | NLOC/función |",
        "|---|---|---|---|---|---|---|---|",
    ]
    for name, data in report.items():
        lines.append(
            f"| {name} | {data['archivos']} | {data['funciones']} | {data['nloc_en_funciones']} | "
            f"{data['ccn_promedio']} | {data['ccn_maximo']} | {data['funciones_sobre_limite']} | "
            f"{data['nloc_promedio_por_funcion']} |"
        )
    (OUT / "metricas-producto.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
