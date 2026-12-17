/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_APP_NAME: string
  readonly VITE_API_URL: string
  readonly VITE_PORT?: string
}

// Imágenes procesadas por vite-imagetools: foto.jpg?w=400&format=webp&imagetools
declare module '*&imagetools' {
  const src: string
  export default src
}
