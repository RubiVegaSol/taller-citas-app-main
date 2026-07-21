package edu.pe.cibertec.taller.servicio;

import edu.pe.cibertec.taller.excepcion.CitaNoCancelableException;
import edu.pe.cibertec.taller.excepcion.EspecialidadIncorrectaException;
import edu.pe.cibertec.taller.excepcion.HorarioNoPermitidoException;
import edu.pe.cibertec.taller.excepcion.MecanicoNoEncontradoException;
import edu.pe.cibertec.taller.modelo.*;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioCitasImplTest {

	@Mock
	private RepositorioMecanicos repositorioMecanicos;

	@Mock
	private RepositorioCitas repositorioCitas;

	@Mock
	private ProveedorFechaHora proveedorFechaHora;

	@Mock
	private ServicioNotificaciones servicioNotificaciones;

	private ServicioCitasImpl servicioCitas;

	@BeforeEach
	void inicializar() {
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);

		when(proveedorFechaHora.ahora())
				.thenReturn(LocalDateTime.of(2026, 9, 10, 8, 0));
	}

	@Test
	@DisplayName("Agendar una cita valida la guarda, notifica y la retorna en estado PROGRAMADA")
	void agendarCitaExitosa() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.CAMBIO_ACEITE);

		LocalDateTime fecha = LocalDateTime.of(2026, 9, 11, 10, 0);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		when(repositorioCitas.findByMecanicoIdAndEstado(
				1L, EstadoCita.PROGRAMADA))
				.thenReturn(List.of());

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		// Act
		Cita cita = servicioCitas.agendarCita(
				1L,
				"VEG-711",
				TipoServicio.CAMBIO_ACEITE,
				fecha);

		// Assert
		assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
		assertEquals(
				TipoServicio.CAMBIO_ACEITE.getDuracionHoras(),
				cita.getDuracionHoras());

		verify(repositorioCitas, times(1)).save(any(Cita.class));
		verify(servicioNotificaciones, times(1))
				.notificarCitaAgendada(any(Cita.class));
	}

	@Test
	@DisplayName("Agendar con un mecanico inexistente lanza MecanicoNoEncontradoException")
	void agendarConMecanicoInexistente() {

		// Arrange
		when(repositorioMecanicos.findById(99L))
				.thenReturn(Optional.empty());

		// Act y Assert
		assertThrows(
				MecanicoNoEncontradoException.class,
				() -> servicioCitas.agendarCita(
						99L,
						"VEG-711",
						TipoServicio.CAMBIO_ACEITE,
						LocalDateTime.of(2026, 9, 11, 10, 0)
				)
		);

		verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Agendar cuando la especialidad no coincide lanza EspecialidadIncorrectaException")
	void agendarConEspecialidadIncorrecta() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.CAMBIO_ACEITE);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		// Act y Assert
		assertThrows(
				EspecialidadIncorrectaException.class,
				() -> servicioCitas.agendarCita(
						1L,
						"VEG-711",
						TipoServicio.REPARACION_MOTOR,
						LocalDateTime.of(2026, 9, 11, 10, 0)
				)
		);

		verify(repositorioCitas, never()).save(any(Cita.class));
	}

	@Test
	@DisplayName("Una reparacion de motor a las 07:00 se rechaza")
	void agendarReparacionMotor0700() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		// Act + Assert
		assertThrows(
				HorarioNoPermitidoException.class,
				() -> servicioCitas.agendarCita(
						1L,
						"VEG-711",
						TipoServicio.REPARACION_MOTOR,
						LocalDateTime.of(2026,9,11,7,0)
				)
		);

		verify(repositorioCitas, never()).save(any());
	}

	@Test
	@DisplayName("Una reparacion de motor a las 08:00 se acepta")
	void agendarReparacionMotor0800() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA))
				.thenReturn(List.of());

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act
		Cita cita = servicioCitas.agendarCita(
				1L,
				"VEG-711",
				TipoServicio.REPARACION_MOTOR,
				LocalDateTime.of(2026,9,11,8,0));

		// Assert
		assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
		verify(repositorioCitas).save(any(Cita.class));
	}

	@Test
	@DisplayName("Una reparacion de motor a las 11:00 se acepta")
	void agendarReparacionMotor1100() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		when(repositorioCitas.findByMecanicoIdAndEstado(1L, EstadoCita.PROGRAMADA))
				.thenReturn(List.of());

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act
		Cita cita = servicioCitas.agendarCita(
				1L,
				"VEG-711",
				TipoServicio.REPARACION_MOTOR,
				LocalDateTime.of(2026,9,11,11,0));

		// Assert
		assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
		verify(repositorioCitas).save(any(Cita.class));
	}

	@Test
	@DisplayName("Una reparacion de motor a las 12:00 se rechaza")
	void agendarReparacionMotor1200() {

		// Arrange
		Mecanico mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.REPARACION_MOTOR);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		// Act + Assert
		assertThrows(
				HorarioNoPermitidoException.class,
				() -> servicioCitas.agendarCita(
						1L,
						"VEG-711",
						TipoServicio.REPARACION_MOTOR,
						LocalDateTime.of(2026,9,11,12,0)
				)
		);

		verify(repositorioCitas, never()).save(any());
	}

	@Test
	@DisplayName("Cancelar exactamente con 24 horas no genera penalidad")
	void cancelarCon24Horas() {

		// Arrange
		when(proveedorFechaHora.ahora())
				.thenReturn(LocalDateTime.of(2026,9,10,10,0));

		Cita cita = new Cita();
		cita.setId(1L);
		cita.setEstado(EstadoCita.PROGRAMADA);
		cita.setFechaHoraInicio(LocalDateTime.of(2026,9,11,10,0));

		when(repositorioCitas.findById(1L))
				.thenReturn(Optional.of(cita));

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act
		ResultadoCancelacion resultado =
				servicioCitas.cancelarCita(1L);

		// Assert
		assertEquals(0.0, resultado.getMontoPenalidad());
		assertEquals(EstadoCita.CANCELADA, cita.getEstado());

		verify(servicioNotificaciones)
				.notificarCitaCancelada(cita);
	}

	@Test
	@DisplayName("Cancelar con dos horas aplica penalidad")
	void cancelarCon2Horas() {

		// Arrange
		when(proveedorFechaHora.ahora())
				.thenReturn(LocalDateTime.of(2026,9,11,8,0));

		Cita cita = new Cita();
		cita.setId(1L);
		cita.setEstado(EstadoCita.PROGRAMADA);
		cita.setFechaHoraInicio(LocalDateTime.of(2026,9,11,10,0));

		when(repositorioCitas.findById(1L))
				.thenReturn(Optional.of(cita));

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act
		ResultadoCancelacion resultado =
				servicioCitas.cancelarCita(1L);

		// Assert
		assertEquals(50.0, resultado.getMontoPenalidad());
	}

	@Test
	@DisplayName("Cancelar una cita atendida lanza CitaNoCancelableException")
	void cancelarCitaAtendida() {

		// Arrange
		Cita cita = new Cita();
		cita.setId(1L);
		cita.setEstado(EstadoCita.ATENDIDA);

		when(repositorioCitas.findById(1L))
				.thenReturn(Optional.of(cita));

		// Act + Assert
		assertThrows(
				CitaNoCancelableException.class,
				() -> servicioCitas.cancelarCita(1L)
		);
	}
}
