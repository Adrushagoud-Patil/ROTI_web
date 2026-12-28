import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// `npm run build` writes the page into the Spring Boot jar's static folder, so one server serves both.
// `npm run dev` forwards /api calls to the backend on port 8080.
export default defineConfig({
  plugins: [react()],
  build: { outDir: '../backend/src/main/resources/static', emptyOutDir: true },
  server: { proxy: { '/api': 'http://localhost:8080' } },
});
