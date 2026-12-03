# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Build
./gradlew build

# Run locally
./gradlew bootRun

# Run all tests
./gradlew test

# Run a single test class
./gradlew test --tests "com.video.backend.video_backend.VideoBackendApplicationTests"

# Clean build
./gradlew clean build
```

## Configuration

`application.yaml` is gitignored. You must create it locally with:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/<db>
    username: <user>
    password: <pass>
  jpa:
    hibernate:
      ddl-auto: update

app:
  media:
    base-path: /path/to/media   # videos go to {base-path}/video/, thumbnails to {base-path}/thumbnails/, images to {base-path}/images/
  cors:
    allowed-origins:
      - http://localhost:3000

jwt:
  secret: <secret-key>
```

## Architecture

Standard Spring Boot layered architecture: **Controller → Service → Repository → Entity**.

- `controller/` — REST endpoints
- `service/` — business logic
- `repository/` — Spring Data JPA interfaces
- `entity/` — JPA entities (`User`, `Video`, `Image`, `Tag`, `VideoTagTemporal`, `VideoDuplicateGroup`, `VideoDuplicateMember`, `ImageAlbum`, `ImageAlbumMember`, plus the `Manga*` entities)
- `dto/` — request/response objects
- `mapper/` — MapStruct mappers (entity ↔ DTO)
- `security/` — JWT cookie-based auth (`JwtAuthenticationFilter`, `JwtService`, `SecurityConfig`)
- `excepcion/` — `GlobalExceptionHandler` + domain exceptions

## Key Domain Concepts

**Video streaming** — `VideoService.findVideoById()` supports HTTP Range requests, streaming in 1 MB chunks. FFmpeg is used to auto-generate thumbnails from the 2-second mark when none is provided.

**Tag system** — Two layers: permanent tags (`Tag`/`VideoTag` many-to-many) and `VideoTagTemporal` which holds AI-suggested tags pending user confirmation. `VideoTagTemporalController` exposes the pending queue (`GET /api/video-tag-temporal/pending`, paginated; optional `beforeId` returns only pending rows with `id < beforeId`, used by the player to continue after the last seen suggestion even when confirmed ones left the queue).

**Duplicate detection** — `VideoDuplicateGroup` and `VideoDuplicateMember` track groups of similar videos with a similarity score. Members have an `Accion` enum state: `PENDIENTE`, `ES_DUPLICADO`, `NO_ES_DUPLICADO`.

**Multi-tag search** — `GET /api/videos/tag` with multiple tag params uses AND logic (video must have all specified tags).

**Image gallery** — `Image` is a standalone entity (own table, `image_tag` join table) mirroring the `Video` pattern minus streaming/thumbnails/transcoding: `POST /api/images` uploads a single image, `GET /api/images/{id}/image` serves the file directly, `GET /api/images` and `GET /api/images/tag` list/filter with pagination, and tagging reuses the existing `Tag` entity via `ImageTagService`.

**Image albums** — `ImageAlbum` (`image_album`) groups images of one photo session; `ImageAlbumMember` (`image_album_member`, unique `album_id`+`image_id`) holds each image with its `orden` in the sequence. Both use `EstadoAlbum` (`PENDIENTE`, `CONFIRMADO`, `RECHAZADO`). Albums are **created by the clasificador** (`generar_albumes.py`, state `PENDIENTE`) and reviewed via `/api/image-albums` (`ImageAlbumController` → `ImageAlbumService`): `GET` list (`estado` required, `tagId` optional) / detail, and `PATCH` actions `/{id}/confirmar` (also confirms all pending members), `/rechazar`, `/orden` (must list exactly the active members), `/titulo`, `/portada`, `/miembros/{imageId}/aceptar|rechazar|mover` (move to any non-rejected album, of any tag; if the destination's tag differs, the image gains the destination tag and loses the origin tag in `image_tag`, keeping its other tags). Invariants shared with the clasificador: an image has at most one non-`RECHAZADO` membership; `orden` of non-rejected members is contiguous from 0; `RECHAZADO` members are kept (never returned by the API) so the clasificador does not re-propose the image to that album. Deleting an image (`ImageService.deleteImage`) cascades explicitly: `ImageAlbumService.quitarImagenDeAlbumes` runs direct JPQL `DELETE` of all its member rows (any state, sueltas album included) and `UPDATE` clearing it as cover of any album (`@Modifying` with flush/clear, so it doesn't depend on Hibernate flush order), then reloads each affected album: no rows left → album deleted; otherwise `orden` recompacted and cover = first active member if empty. The image row is deleted and flushed **before** the file is removed from disk, so a DB failure keeps the file.

## Security

JWT tokens are issued at login, stored in HTTP-only secure cookies, and validated per request. Only `/api/auth/login` is public. Sessions are stateless; CSRF is disabled.
