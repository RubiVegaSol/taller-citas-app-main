Feature: Gestion de citas del taller mecanico

  Scenario: Registrar exitosamente un mantenimiento ligero con otro mecánico
    Given existe un mecánico disponible distinto al ocupado
    And el vehículo tiene la placa "VEG-711"
    When se registra una cita de MANTENIMIENTO_LIGERO para el 11/09/2026 a las 10:00
    Then la cita queda PROGRAMADA
    And se notifica la cita

  Scenario: Intentar registrar una cita con un mecánico ocupado iniciando a las 11:00
    Given existe un mecánico con una cita programada de 10:00 a 12:00
    And el vehículo tiene la placa "VEG-711"
    When se intenta registrar una cita para el 11/09/2026 a las 11:00
    Then la operación es rechazada por traslape de horario

  Scenario: Intentar registrar una cita con un mecánico ocupado iniciando a las 12:00
    Given existe un mecánico con una cita programada de 10:00 a 12:00
    And el vehículo tiene la placa "VEG-711"
    When se intenta registrar una cita para el 11/09/2026 a las 12:00
    Then la cita se registra correctamente