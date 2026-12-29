package com.cobaem.app.core.data

data class DashboardEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String
)

data class AlumnoPerfil(
    val matricula: String,
    val nombreCompleto: String,
    val estado: String,
    val inscrito: String,
    val capacitacion: String,
    val semestre: String,
    val grupoActual: String,
    val plantel: String,
    val fotoLocalPath: String,
    val updatedAt: Long,
    val valid: Boolean,
    val customNombre: String = "",
    val nombreMostrado: String = nombreCompleto,
    val customFotoPath: String = "",
    val fotoEfectivaPath: String = fotoLocalPath
)

data class SemesterSummaryDto(
    val semestre: Int,
    val total: Int,
    val aprobadas: Int,
    val elegiblesTf: Int,
    val promedio: Double
)

data class GradesSummaryDto(
    val totalMaterias: Int,
    val conCalificacion: Int,
    val aprobadas: Int,
    val elegiblesTf: Int,
    val conTf: Int,
    val conRecuperacion: Int,
    val promedioGeneral: Double,
    val porSemestre: List<SemesterSummaryDto>
)

data class CalificacionDto(
    val semestre: Int,
    val materiaId: String,
    val materia: String,
    val p1: Double?,
    val p2: Double?,
    val promedioParcial: Double?,
    val trabajoFinal: Double?, // null / vacío por defecto
    val exento: Boolean,
    val requiereTf: Boolean,
    val aplicaTfSumado: Boolean,
    val finalCalculado: Double?,
    val finalRedondeado: Int?,
    val finalOficial: String,
    val r1: String,
    val r2: String,
    val r3: String,
    val periodo: String,
    val enRecuperacion: Boolean
)

data class CalificacionesPayload(
    val summary: GradesSummaryDto,
    val items: List<CalificacionDto>
)

data class MateriaDto(
    val numero: Int,
    val nombre: String,
    val semestre: Int,
    val clave: String,
    val materiaId: String,
    val tipo: String
)

data class PagoDto(
    val fechaVigencia: String,
    val periodo: String,
    val referencia: String,
    val total: String,
    val concepto: String,
    val materia: String,
    val detalle: String,
    val detalleLink: String
)

data class DocenteDto(
    val numero: Int,
    val docente: String,
    val materia: String,
    val semestre: String
)

data class EvaluacionItemDto(
    val docente: String,
    val materia: String,
    val pendiente: Boolean
)

data class SeccionEstadoDto(
    val found: Boolean,
    val titulo: String,
    val mensaje: String,
    val manualUrl: String,
    val actionEndpoint: String,
    val updatedAt: Long,
    val items: List<EvaluacionItemDto> = emptyList()
)

data class SavedCredentials(
    val matricula: String,
    val dia: String,
    val mes: String,
    val anio: String
)
