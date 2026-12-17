import { fileURLToPath } from 'node:url'
import babel from '@rolldown/plugin-babel'
import tailwindcss from '@tailwindcss/vite'
import react, { reactCompilerPreset } from '@vitejs/plugin-react'
import { visualizer } from 'rollup-plugin-visualizer'
import { defineConfig, loadEnv, type Plugin, type PreviewServer, type ViteDevServer } from 'vite'
import { imagetools } from 'vite-imagetools'

// Muestra el nombre de la app en la consola, encima de las URLs
function printAppName(name: string): Plugin {
  const wrap = (server: ViteDevServer | PreviewServer) => {
    const printUrls = server.printUrls.bind(server)
    server.printUrls = () => {
      server.config.logger.info(`\n  ${name}`)
      printUrls()
    }
  }

  return { name: 'print-app-name', configureServer: wrap, configurePreviewServer: wrap }
}

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, fileURLToPath(new URL('.', import.meta.url)))
  const port = Number(env.VITE_PORT) || 5173

  return {
    plugins: [
      printAppName(env.VITE_APP_NAME || 'App'),
      react(),
      babel({ presets: [reactCompilerPreset()] }),
      tailwindcss(),
      imagetools(),
      // `bun run analyze` genera el reporte del bundle en dist/stats.html
      mode === 'analyze' &&
        visualizer({ filename: 'dist/stats.html', gzipSize: true }),
    ],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    // host: true publica la app también en la IP de red, no solo en localhost.
    // Si el puerto está ocupado, Vite usa el siguiente libre.
    server: { host: true, port },
    preview: { host: true, port },
  }
})
