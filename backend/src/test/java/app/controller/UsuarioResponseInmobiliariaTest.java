package app.controller;

import app.controller.dto.UsuarioResponse;
import app.model.Inmobiliaria;
import app.model.RolInmobiliaria;
import app.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** GET /usuarios/me dice si el usuario pertenece a una inmobiliaria y con qué rol. */
class UsuarioResponseInmobiliariaTest {

    @Test
    void sinInmobiliariaNoTraeNiIdNiRol() {
        UsuarioResponse response = new UsuarioResponse(new Usuario());

        assertNull(response.getInmobiliariaId());
        assertNull(response.getRolInmobiliaria());
    }

    @Test
    void conInmobiliariaTraeElIdYElRol() {
        Inmobiliaria inmobiliaria = new Inmobiliaria();
        inmobiliaria.setId(7L);
        Usuario usuario = new Usuario();
        usuario.setInmobiliaria(inmobiliaria);
        usuario.setRolInmobiliaria(RolInmobiliaria.ADMINISTRADOR);

        UsuarioResponse response = new UsuarioResponse(usuario);

        assertEquals(7L, response.getInmobiliariaId());
        assertEquals("ADMINISTRADOR", response.getRolInmobiliaria());
    }
}
