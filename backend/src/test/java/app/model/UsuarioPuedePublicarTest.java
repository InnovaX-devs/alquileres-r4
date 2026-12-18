package app.model;

import app.controller.dto.UsuarioResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Quién puede publicar: cuentas para publicar, cuentas anteriores a la opción e integrantes de una inmobiliaria. */
class UsuarioPuedePublicarTest {

    @Test
    void lasCuentasAnterioresALaOpcionSiguenPudiendoPublicar() {
        assertTrue(new Usuario().puedePublicar());
    }

    @Test
    void quienEligioPublicarPuede() {
        Usuario u = new Usuario();
        u.setPublicador(true);

        assertTrue(u.puedePublicar());
    }

    @Test
    void unaCuentaParaBuscarNoPuede() {
        Usuario u = new Usuario();
        u.setPublicador(false);

        assertFalse(u.puedePublicar());
    }

    @Test
    void quienPerteneceAUnaInmobiliariaPuedeAunqueSeHayaRegistradoParaBuscar() {
        Usuario u = new Usuario();
        u.setPublicador(false);
        u.setInmobiliaria(new Inmobiliaria());

        assertTrue(u.puedePublicar());
    }

    @Test
    void usuarioMeLoInforma() {
        Usuario buscador = new Usuario();
        buscador.setPublicador(false);

        assertFalse(new UsuarioResponse(buscador).isPuedePublicar());
        assertTrue(new UsuarioResponse(new Usuario()).isPuedePublicar());
    }
}
