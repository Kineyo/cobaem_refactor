package com.cobaem.app.core.data

object SiadesEndpoints {
    const val BASE_URL = "https://saesc.cobaemex.edu.mx"
    const val LOGIN_VALIDAR = "/siades/login/validar"
    const val LOGOUT = "/siades/login/logout"
    const val DASHBOARD = "/siades/dashboard"
    const val CALIFICACIONES = "/siades/alumno/calificaciones"
    const val MATERIAS = "/siades/alumno/materias"
    const val PAGOS = "/siades/alumno/pagos"
    const val DOCENTES = "/siades/alumno/docentes"
    const val EVALUACION_DOCENTE = "/siades/docente/evaluacion"
    const val SOLICITUD_CONSTANCIA = "/siades/alumno/solicitud/constancia"
    const val SOLICITUD_CONSTANCIA_NUEVA = "/siades/alumno/solicitud/solicitud_cons"
    const val SOLICITUD_CREDENCIAL = "/siades/alumno/solicitud/credencial"
    const val SOLICITUD_CREDENCIAL_NUEVA = "/siades/alumno/solicitud/solicitud_cred"
    const val FOTO_ALUMNO_PREFIX = "/fotos/alumnos/"
    const val LEGACY_ANDROID_PHP = "/android/android.php"

    const val PORTAL_WEB_URL = "$BASE_URL$DASHBOARD"
    const val PORTAL_DOCENTES_URL = "$BASE_URL/siades/login"
    const val REDES_FACEBOOK_URL = "https://www.facebook.com/profile.php?id=100089308399150"
}
