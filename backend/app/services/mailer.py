"""Envío de correos de Refugio (un solo punto de salida).

Si están definidas REFUGIO_SMTP_HOST, REFUGIO_SMTP_PORT, REFUGIO_SMTP_USER,
REFUGIO_SMTP_PASSWORD y REFUGIO_MAIL_FROM, envía por SMTP cifrado (SSL directo en el
puerto 465; STARTTLS en los demás). Si falta alguna, escribe el correo en el log del
servidor (logger ``refugio.mail``, nivel WARNING) para poder probar en local.

Las credenciales solo se leen del entorno: nunca se escriben en archivos.
"""
from __future__ import annotations

import logging
import os
import smtplib
import ssl
from dataclasses import dataclass
from email.message import EmailMessage

logger = logging.getLogger("refugio.mail")

SMTP_VARIABLES = ("REFUGIO_SMTP_HOST", "REFUGIO_SMTP_PORT", "REFUGIO_SMTP_USER",
                  "REFUGIO_SMTP_PASSWORD", "REFUGIO_MAIL_FROM")
SMTP_TIMEOUT_SECONDS = 10
IMPLICIT_TLS_PORT = 465


class MailDeliveryError(Exception):
    """El servidor SMTP no aceptó el correo."""


@dataclass(frozen=True)
class SmtpSettings:
    host: str
    port: int
    user: str
    password: str
    sender: str


def smtp_settings() -> SmtpSettings | None:
    """Lee la configuración SMTP del entorno en cada envío; None si está incompleta."""
    values = [os.getenv(name, "").strip() for name in SMTP_VARIABLES]
    if not all(values):
        return None
    host, port, user, password, sender = values
    return SmtpSettings(host, int(port), user, password, sender)


def send_mail(to: str, subject: str, body: str) -> None:
    """Envía el correo o lo registra en el log. Lanza MailDeliveryError si el SMTP falla."""
    config = smtp_settings()
    if config is None:
        logger.warning("Correo sin SMTP configurado\nPara: %s\nAsunto: %s\n%s", to, subject, body)
        return
    try:
        _deliver(config, _build_message(config.sender, to, subject, body))
    except (smtplib.SMTPException, OSError) as error:
        logger.error("No se pudo enviar el correo a %s: %s", to, error)
        raise MailDeliveryError(str(error)) from error


def send_notice(to: str, subject: str, body: str) -> None:
    """Como send_mail, pero un fallo solo queda en el log (avisos que no deben frenar la acción)."""
    try:
        send_mail(to, subject, body)
    except MailDeliveryError:
        pass  # Ya quedó registrado en send_mail.


def _build_message(sender: str, to: str, subject: str, body: str) -> EmailMessage:
    message = EmailMessage()
    message["From"] = sender
    message["To"] = to
    message["Subject"] = subject
    message.set_content(body)
    return message


def _deliver(config: SmtpSettings, message: EmailMessage) -> None:
    context = ssl.create_default_context()
    if config.port == IMPLICIT_TLS_PORT:
        server = smtplib.SMTP_SSL(config.host, config.port, timeout=SMTP_TIMEOUT_SECONDS, context=context)
    else:
        server = smtplib.SMTP(config.host, config.port, timeout=SMTP_TIMEOUT_SECONDS)
    with server:
        if config.port != IMPLICIT_TLS_PORT:
            server.starttls(context=context)
        server.login(config.user, config.password)
        server.send_message(message)
