package co.edu.cun.refugio.desktop.ui;

import java.util.List;

/** Los mismos textos de {@code web/terminos.html} y {@code web/privacidad.html}: si cambian allá, cambiar aquí. */
final class LegalTexts {
    private LegalTexts() { }

    /** Un apartado; sin encabezado es un párrafo suelto y {@code highlight} lo resalta. */
    record Section(String heading, String body, boolean highlight) { }

    record Document(String title, List<Section> sections, String footnote) { }

    static final Document TERMS = new Document("Términos de uso", List.of(
            new Section("", "Refugio ofrece ejercicios y recomendaciones de bienestar para el manejo del estrés. No es un servicio médico ni psicológico y no reemplaza la valoración ni el tratamiento de un profesional.", false),
            new Section("", "Si estás en crisis o en riesgo, usa el botón SOS o llama a la Línea 106 (salud mental) o al 123 (emergencias).", true),
            new Section("", "Eres responsable de la confidencialidad de tu contraseña. Puedes dejar de usar el servicio y eliminar tu cuenta en cualquier momento.", false)),
            "Proyecto académico · Ingeniería de Sistemas · CUN.");

    static final Document PRIVACY = new Document("Política de privacidad", List.of(
            new Section("", "Refugio trata tus datos personales conforme a la Ley Estatutaria 1581 de 2012 de protección de datos personales de Colombia.", true),
            new Section("Qué datos recogemos", "Nombre, correo electrónico, contraseña (guardada con hash bcrypt, nunca en texto plano), registros de estado de ánimo, entradas del diario y ejercicios favoritos o completados.", false),
            new Section("Si no tienes cuenta", "Si no tienes cuenta, guardamos un identificador aleatorio en tu navegador para contar visitas de forma anónima y saber si ya usaste tu ejercicio de prueba. No está asociado a tu nombre ni a tu correo, y al crear una cuenta se borra.", false),
            new Section("Para qué los usamos", "Solo para prestarte el servicio: guardar tu diario, mostrar tu evolución y personalizar las recomendaciones. No vendemos ni compartimos tus datos.", false),
            new Section("Cómo los protegemos", "Las entradas del diario se cifran antes de guardarse. Cada persona solo accede a su propia información. Los reportes del administrador son agregados y anónimos.", false),
            new Section("Tus derechos", "Puedes conocer, actualizar y suprimir tus datos. Desde Mi espacio puedes eliminar tu cuenta y toda tu información de forma inmediata.", false)),
            "Refugio es un proyecto académico de bienestar y no presta servicios de salud.");
}
