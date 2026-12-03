# Alkilea · Alquileres R4

Plataforma de alquileres para Río Cuarto: propiedades de inmobiliarias y dueños directos, con
búsqueda por filtros y mapa, favoritos, alertas, pedidos de visita, reseñas y una sección pensada
para estudiantes.

| Parte | Tecnología | Dónde corre |
|---|---|---|
| Backend | Java 21, Spring Boot 3.3, Spring Security (JWT), JPA | Render (Docker) |
| Frontend | React 19, Vite, Tailwind CSS 4, React Router | Vercel |
| Base de datos | PostgreSQL | Supabase |
| Imágenes | Cloudinary | |
| Emails | SMTP (Gmail) | |

## Levantar el proyecto en local

### Backend

Necesitás Java 21 y Maven.

```bash
cd backend
cp src/main/resources/application.properties.example src/main/resources/application.properties
# completá application.properties (ver abajo)
mvn spring-boot:run
```

Queda en `http://localhost:8080`. `application.properties` no se sube al repo: tiene contraseñas.

Lo que hay que completar:

| Propiedad | Para qué |
|---|---|
| `spring.datasource.*` | Conexión a PostgreSQL (puede ser la de Supabase o una local) |
| `jwt.secret` | Clave para firmar los tokens: un texto largo al azar (32 caracteres o más) |
| `spring.mail.username` / `spring.mail.password` | Cuenta de Gmail y su contraseña de aplicación, para los emails |
| `cloudinary.*` | Para subir fotos de propiedades |
| `app.frontend-url` | URL del front (por defecto `http://localhost:5173`): la usan los enlaces de los emails |

Opcionales:

| Propiedad | Por defecto | Para qué |
|---|---|---|
| `cors.allowed-origins` | `http://localhost:5173` | Desde qué front se puede llamar a la API |
| `limites.login.por-minuto` | 20 | Pedidos de login por IP por minuto |
| `limites.registro.por-hora` | 5 | Registros por IP por hora |
| `limites.recuperar-contrasena.por-hora` | 5 | Pedidos de "olvidé mi contraseña" por IP por hora |
| `limites.denuncias.por-hora` | 20 | Denuncias de reseñas por IP por hora |
| `tareas-programadas.habilitadas` | true | Recordatorio diario para dejar reseña (ponelo en false en local si no querés mandar emails) |

### Frontend

Necesitás Node 22.

```bash
cd frontend
cp .env.example .env   # VITE_API_URL: la URL del back, sin barra al final
npm install
npm run dev
```

Queda en `http://localhost:5173`.

## Tests y lint

```bash
cd backend && mvn test           # tests del back
cd frontend && npm test          # tests del front (Vitest)
cd frontend && npm run lint      # lint (oxlint)
cd frontend && npm run build     # que compile
```

Los cuatro corren solos en cada PR con GitHub Actions (`.github/workflows/ci.yml`).

## Seguridad

- Los tokens JWT duran 24 h, pero el usuario y su rol se buscan en la base en cada pedido: una cuenta
  borrada o a la que le sacan el rol de admin pierde el acceso enseguida.
- Login, registro, recuperar contraseña y denuncias tienen límite de pedidos por IP. Además, una cuenta
  con 5 logins fallidos en 15 minutos no acepta más intentos hasta que pase ese tiempo.
- Los enlaces que llegan por email (confirmar email, elegir contraseña nueva) son de un solo uso, vencen
  y en la base se guarda solo su hash.
- El email y el teléfono de quien publica solo los ven usuarios con el email confirmado y el perfil completo.

## Deploy

Ver [DEPLOY.md](DEPLOY.md).

## Documentación

En [`documentacion/`](documentacion): arquitectura, diagramas y notas del proyecto.
