import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Every /api call goes to the api-gateway on 8080. The browser only talks to 5173, so no CORS setup is needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
})
