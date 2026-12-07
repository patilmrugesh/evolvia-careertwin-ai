import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

/**
 * Vite configuration for Evolvia frontend.
 *
 * Key decisions:
 * - @tailwindcss/vite: Tailwind CSS v4's official Vite plugin (CSS-first,
 *   no separate tailwind.config.js required).
 * - resolve.alias '@': maps to src/ so imports read as '@/lib/api' instead
 *   of '../../lib/api'. Required by shadcn/ui component imports.
 * - server.proxy: during development, Vite proxies /actuator and /api
 *   requests to the Spring Boot backend on port 8080. This avoids
 *   CORS preflight overhead in development while keeping the production
 *   setup (separate origin → CORS headers) working unchanged.
 */
const proxyTarget = process.env.VITE_API_PROXY_TARGET || 'http://localhost:8080'

const proxyConfig = {
  // Proxy health and actuator calls to Spring Boot
  '/actuator': {
    target: proxyTarget,
    changeOrigin: true,
  },
  // Proxy all versioned API calls to Spring Boot
  '/api': {
    target: proxyTarget,
    changeOrigin: true,
  },
}

export default defineConfig({
  plugins: [
    tailwindcss(),
    react(),
  ],

  resolve: {
    alias: {
      // Use import.meta.dirname (ES2025, supported by Vite 8+) instead of __dirname
      '@': `${import.meta.dirname}/src`,
    },
  },

  server: {
    port: 5173,
    proxy: proxyConfig,
  },

  preview: {
    port: 15175,
    proxy: proxyConfig,
  },
})
