# ContaAI - Frontend

Gestor de paquetes: [Bun](https://bun.sh). Por ahora no corre en Docker; se levanta manualmente.

## Requisitos

- Bun 1.3 o superior (usado: 1.3.14)
- Node.js 22.12 o superior (usado: 24.10.0)

## Cómo levantarlo

Desde la carpeta `frontend/`:

1. Instalar dependencias:

   ```bash
   bun install
   ```

2. Crear el archivo `.env` a partir de la plantilla y completar los valores:

   ```bash
   cp .env.template .env
   ```

3. Levantar:

   ```bash
   bun run dev
   ```

La consola muestra el nombre de la app y las URLs:

- `Local`: `http://localhost:5173`, desde este equipo.
- `Network`: `http://<IP-del-equipo>:5173`, desde otros dispositivos de la misma red.

## Variables de entorno

| Variable        | Obligatoria | Ejemplo                 | Descripción                                   |
| --------------- | ----------- | ----------------------- | --------------------------------------------- |
| `VITE_APP_NAME` | Sí          | `ContaAI`               | Nombre de la app (consola, pestaña y página)  |
| `VITE_API_URL`  | Sí          | `http://localhost:8080` | URL del backend                               |
| `VITE_PORT`     | No          | `5173`                  | Puerto de `dev` y `preview`                   |

`.env` está ignorado por git; `.env.template` se versiona sin valores. Todo lo que empiece con
`VITE_` queda visible en el navegador: no guardar secretos.

## Levantar en otro puerto

Cambiar `VITE_PORT` en `.env`, o indicarlo al levantar:

```bash
bun run dev --port 3000
```

Si el puerto está ocupado, Vite usa el siguiente libre.

## Acceso por IP

Para que la app consuma el backend desde otro dispositivo:

1. En `.env`, usar la IP del equipo: `VITE_API_URL=http://<IP-del-equipo>:8080` (`localhost`
   apuntaría al dispositivo que abre la página).
2. El backend debe permitir por CORS el origen `http://<IP-del-equipo>:5173`.
3. Si no conecta, permitir Node.js en el firewall de Windows para redes privadas.

El servidor queda visible para cualquiera en la misma red; en redes públicas usar
`bun run dev --host localhost`.

## Comandos

| Comando           | Descripción                                        |
| ----------------- | -------------------------------------------------- |
| `bun run dev`     | Servidor de desarrollo                             |
| `bun run build`   | Verifica tipos y genera el build en `dist/`        |
| `bun run preview` | Sirve el build generado                            |
| `bun run lint`    | Linter (oxlint)                                    |
| `bun run analyze` | Build con reporte del bundle en `dist/stats.html`  |

## Versiones

| Área         | Paquete                        | Versión |
| ------------ | ------------------------------ | ------- |
| Base         | React / React DOM              | 19.3.1  |
|              | TypeScript                     | 7.0.2   |
|              | Vite                           | 8.4.4   |
|              | @vitejs/plugin-react           | 6.3.1   |
|              | React Compiler (Babel)         | 1.0.0   |
| UI           | Tailwind CSS                   | 4.3.5   |
|              | shadcn (CLI)                   | 4.24.1  |
|              | radix-ui                       | 1.9.0   |
|              | lucide-react                   | 1.94.0  |
| Datos        | TanStack Query                 | 5.108.7 |
|              | TanStack Router                | 1.171.0 |
|              | TanStack Table                 | 9.3.1   |
|              | TanStack Virtual               | 3.15.3  |
| Formularios  | React Hook Form                | 7.93.0  |
|              | @hookform/resolvers            | 7.0.22  |
|              | Zod                            | 4.6.7   |
| Estado       | Zustand                        | 5.1.0   |
| Herramientas | rollup-plugin-visualizer       | 7.3.0   |
|              | vite-imagetools                | 12.0.2  |
|              | oxlint                         | 1.98.0  |

## Estructura

```
src/
  components/ui/   componentes de shadcn
  hooks/           use-debounce
  lib/             env (validado con Zod), query-client, utils
  pages/           páginas, cargadas con React.lazy
  router.tsx       rutas y Suspense
  main.tsx         proveedores de Query y Router
```

## Guía rápida

- **Componentes:** `bunx shadcn@latest add <componente>`.
- **Páginas:** crear en `src/pages/` y registrar la ruta en `src/router.tsx` con `lazy()`.
- **Imports dinámicos:** `await import('...')` para código que no se necesita al inicio.
- **Imágenes:** `import foto from './foto.jpg?w=400&format=webp&imagetools'`.
- **Debounce:** `useDebounce(valor, 300)`, por ejemplo en búsquedas.
- **Paginación en servidor:** TanStack Table con `manualPagination` y la página dentro de la `queryKey`.
- **Caché y prefetch:** `staleTime` de 60 s en `query-client.ts`; `queryClient.prefetchQuery` para adelantar datos.
