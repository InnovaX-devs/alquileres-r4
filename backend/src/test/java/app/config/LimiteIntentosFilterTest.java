package app.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LimiteIntentosFilterTest {

    private LimiteIntentosFilter filtro;

    @BeforeEach
    void setUp() {
        // login 2 por minuto, registro 1 por hora, recuperar 1, denuncias 1
        filtro = new LimiteIntentosFilter(2, 1, 1, 1, Clock.systemUTC());
    }

    private int pedir(String metodo, String ruta, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, ruta);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    @Test
    void elTercerLoginDeLaMismaIpDa429() throws Exception {
        assertEquals(200, pedir("POST", "/auth/login", "1.1.1.1"));
        assertEquals(200, pedir("POST", "/auth/login", "1.1.1.1"));
        assertEquals(429, pedir("POST", "/auth/login", "1.1.1.1"));
        // otra IP no está afectada
        assertEquals(200, pedir("POST", "/auth/login", "2.2.2.2"));
    }

    @Test
    void cadaEndpointTieneSuPropioLimite() throws Exception {
        assertEquals(200, pedir("POST", "/auth/register", "1.1.1.1"));
        assertEquals(429, pedir("POST", "/auth/register", "1.1.1.1"));
        assertEquals(200, pedir("POST", "/auth/login", "1.1.1.1"));
        assertEquals(200, pedir("POST", "/resenas/5/denuncias", "1.1.1.1"));
        assertEquals(429, pedir("POST", "/resenas/7/denuncias", "1.1.1.1"));
    }

    @Test
    void lasOtrasRutasYLosGetNoSeLimitan() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(200, pedir("GET", "/propiedades", "1.1.1.1"));
            assertEquals(200, pedir("GET", "/auth/login", "1.1.1.1"));
        }
    }

    @Test
    void usaLaIpDeXForwardedFor() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "200.1.2.3, 10.0.0.1");
        assertEquals("200.1.2.3", LimiteIntentosFilter.ipDe(request));
    }
}
