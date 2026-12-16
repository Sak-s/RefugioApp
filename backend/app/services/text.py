"""Utilidades de texto para la búsqueda."""
import unicodedata


def normalize(text: str) -> str:
    """Pasa a minúsculas y quita tildes: 'Respiración' -> 'respiracion'."""
    decomposed = unicodedata.normalize("NFD", text.casefold())
    return "".join(char for char in decomposed if unicodedata.category(char) != "Mn")


def matches(query: str, *fields: str) -> bool:
    """True si todas las palabras de la consulta aparecen en algún campo."""
    words = normalize(query).split()
    haystack = " ".join(normalize(field) for field in fields)
    return all(word in haystack for word in words)
