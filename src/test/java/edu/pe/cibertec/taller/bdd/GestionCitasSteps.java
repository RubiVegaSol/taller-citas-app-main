package edu.pe.cibertec.taller.bdd;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import edu.pe.cibertec.taller.excepcion.HorarioOcupadoException;
import edu.pe.cibertec.taller.modelo.Cita;
import edu.pe.cibertec.taller.modelo.EstadoCita;
import edu.pe.cibertec.taller.modelo.Mecanico;
import edu.pe.cibertec.taller.modelo.TipoServicio;
import edu.pe.cibertec.taller.repositorio.RepositorioCitas;
import edu.pe.cibertec.taller.repositorio.RepositorioMecanicos;
import edu.pe.cibertec.taller.servicio.impl.ServicioCitasImpl;
import edu.pe.cibertec.taller.util.ProveedorFechaHora;
import edu.pe.cibertec.taller.util.ServicioNotificaciones;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class GestionCitasSteps {

	private RepositorioMecanicos repositorioMecanicos;
	private RepositorioCitas repositorioCitas;
	private ProveedorFechaHora proveedorFechaHora;
	private ServicioNotificaciones servicioNotificaciones;
	private ServicioCitasImpl servicioCitas;

	private Cita cita;
	private Exception exception;
	private Mecanico mecanico;

	@Before
	public void inicializar() {
		repositorioMecanicos = mock(RepositorioMecanicos.class);
		repositorioCitas = mock(RepositorioCitas.class);
		proveedorFechaHora = mock(ProveedorFechaHora.class);
		servicioNotificaciones = mock(ServicioNotificaciones.class);
		servicioCitas = new ServicioCitasImpl(repositorioMecanicos, repositorioCitas,
				proveedorFechaHora, servicioNotificaciones);
	}

	@Given("existe un mecánico disponible distinto al ocupado")
	public void existeUnMecanicoDisponibleDistintoAlOcupado() {

		mecanico = new Mecanico();
		mecanico.setId(2L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.MANTENIMIENTO_LIGERO);

		when(repositorioMecanicos.findById(2L))
				.thenReturn(Optional.of(mecanico));

		when(repositorioCitas.findByMecanicoIdAndEstado(
				2L, EstadoCita.PROGRAMADA))
				.thenReturn(List.of());

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));
	}

	@Given("el vehículo tiene la placa {string}")
	public void elVehiculoTieneLaPlaca(String placa) {
	}

	@When("se registra una cita de MANTENIMIENTO_LIGERO para el 11/09/2026 a las 10:00")
	public void registrarMantenimientoLigero() {

		cita = servicioCitas.agendarCita(
				2L,
				"VEG-711",
				TipoServicio.MANTENIMIENTO_LIGERO,
				LocalDateTime.of(2026,9,11,10,0));
	}

	@Then("la cita queda PROGRAMADA")
	public void laCitaQuedaProgramada() {

		assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
	}

	@Then("se notifica la cita")
	public void seNotificaLaCita() {

		verify(servicioNotificaciones)
				.notificarCitaAgendada(any(Cita.class));
	}

	@Given("existe un mecánico con una cita programada de 10:00 a 12:00")
	public void existeUnMecanicoOcupado() {

		mecanico = new Mecanico();
		mecanico.setId(1L);
		mecanico.setNombre("Keiko Vega");
		mecanico.setEspecialidad(TipoServicio.MANTENIMIENTO_LIGERO);

		Cita ocupada = new Cita();
		ocupada.setFechaHoraInicio(LocalDateTime.of(2026,9,11,10,0));
		ocupada.setDuracionHoras(2);

		when(repositorioMecanicos.findById(1L))
				.thenReturn(Optional.of(mecanico));

		when(repositorioCitas.findByMecanicoIdAndEstado(
				1L, EstadoCita.PROGRAMADA))
				.thenReturn(List.of(ocupada));
	}

	@When("se intenta registrar una cita para el 11/09/2026 a las 11:00")
	public void registrarAOnce() {

		exception = assertThrows(
				HorarioOcupadoException.class,
				() -> servicioCitas.agendarCita(
						1L,
						"VEG-711",
						TipoServicio.MANTENIMIENTO_LIGERO,
						LocalDateTime.of(2026,9,11,11,0))
		);
	}

	@Then("la operación es rechazada por traslape de horario")
	public void operacionRechazada() {

		assertTrue(exception instanceof HorarioOcupadoException);
	}

	@When("se intenta registrar una cita para el 11/09/2026 a las 12:00")
	public void registrarADoce() {

		when(repositorioCitas.save(any(Cita.class)))
				.thenAnswer(i -> i.getArgument(0));

		cita = servicioCitas.agendarCita(
				1L,
				"VEG-711",
				TipoServicio.MANTENIMIENTO_LIGERO,
				LocalDateTime.of(2026,9,11,12,0));
	}

	@Then("la cita se registra correctamente")
	public void citaRegistradaCorrectamente() {

		assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
	}
}
