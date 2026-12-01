package app.service;

import app.model.Garantia;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.domain.Specification;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Issue #147: filtros del listado por los datos de alojamiento para estudiantes. */
class PropiedadServiceEstudiantesTest {

    private PropiedadRepository propiedadRepository;
    private PropiedadService service;

    private Root<Propiedad> root;
    private CriteriaQuery<?> query;
    private CriteriaBuilder cb;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        propiedadRepository = mock(PropiedadRepository.class);
        service = new PropiedadService(propiedadRepository, mock(UsuarioRepository.class), mock(AlertaService.class));
        root = mock(Root.class);
        query = mock(CriteriaQuery.class);
        cb = mock(CriteriaBuilder.class);
    }

    /** Llama al listado con esos filtros y aplica la Specification resultante sobre los mocks. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void listarYAplicar(FiltrosPropiedad filtros) {
        ArgumentCaptor<Specification<Propiedad>> captor = ArgumentCaptor.forClass((Class) Specification.class);
        when(propiedadRepository.findAll(captor.capture())).thenReturn(List.of());

        service.listar(filtros);

        captor.getValue().toPredicate(root, query, cb);
    }

    private static FiltrosPropiedad filtros(Set<TipoAlojamiento> tipos, Boolean amoblado,
                                            Boolean servicios, Set<Garantia> garantias) {
        return new FiltrosPropiedad(null, null, null, null, null, null, tipos, amoblado, servicios, garantias);
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtraPorUnoOVariosTiposDeAlojamiento() {
        Path<Object> tipo = mock(Path.class);
        when(root.get("tipoAlojamiento")).thenReturn(tipo);
        Set<TipoAlojamiento> tipos = EnumSet.of(TipoAlojamiento.RESIDENCIA, TipoAlojamiento.PENSION);

        listarYAplicar(filtros(tipos, null, null, null));

        verify(tipo).in(tipos);
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtraPorAmobladoYServiciosIncluidos() {
        Path<Object> amoblado = mock(Path.class);
        Path<Object> servicios = mock(Path.class);
        when(root.get("amoblado")).thenReturn(amoblado);
        when(root.get("serviciosIncluidos")).thenReturn(servicios);

        listarYAplicar(filtros(null, true, false, null));

        verify(cb).equal(amoblado, true);
        verify(cb).equal(servicios, false);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void filtraPorGarantiasConAlMenosUnaCoincidenciaSinRepetirPropiedades() {
        Join garantia = mock(Join.class);
        when(root.join("garantiasAceptadas")).thenReturn(garantia);
        Set<Garantia> garantias = EnumSet.of(Garantia.RECIBO_SUELDO, Garantia.SEGURO_CAUCION);

        listarYAplicar(filtros(null, null, null, garantias));

        verify(garantia).in(garantias);
        // una propiedad que acepta las dos garantías no tiene que aparecer dos veces
        verify(query).distinct(true);
    }

    @Test
    void sinFiltrosDeEstudiantesNoLosAplica() {
        listarYAplicar(FiltrosPropiedad.ninguno());

        verify(root, never()).get("tipoAlojamiento");
        verify(root, never()).get("amoblado");
        verify(root, never()).get("serviciosIncluidos");
        verify(root, never()).join(anyString());
        verify(query, never()).distinct(anyBoolean());
    }

    @Test
    void conjuntosVaciosSeIgnoran() {
        listarYAplicar(filtros(Set.of(), null, null, Set.of()));

        verify(root, never()).get("tipoAlojamiento");
        verify(root, never()).join(anyString());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void seCombinanConLosFiltrosExistentes() {
        Path<Object> tipo = mock(Path.class);
        Path<Object> amoblado = mock(Path.class);
        Path<Object> estado = mock(Path.class);
        Join garantia = mock(Join.class);
        when(root.get("tipoAlojamiento")).thenReturn(tipo);
        when(root.get("amoblado")).thenReturn(amoblado);
        when(root.get("estado")).thenReturn(estado);
        when(root.join("garantiasAceptadas")).thenReturn(garantia);

        listarYAplicar(filtros(EnumSet.of(TipoAlojamiento.DEPARTAMENTO), true, null,
                EnumSet.of(Garantia.SIN_GARANTIA)));

        // sigue dejando afuera las alquiladas y no filtra por servicios (vino null)
        verify(cb).isNull(estado);
        verify(tipo).in(EnumSet.of(TipoAlojamiento.DEPARTAMENTO));
        verify(cb).equal(amoblado, true);
        verify(garantia).in(EnumSet.of(Garantia.SIN_GARANTIA));
        verify(root, never()).get("serviciosIncluidos");
    }
}
